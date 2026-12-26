package com.makeforge.grapple.client;

import com.makeforge.grapple.combat.Combat;
import com.makeforge.grapple.item.GrapplingHookItem;
import com.makeforge.grapple.net.ReleasePayload;
import com.makeforge.grapple.net.RopePayload;
import com.makeforge.grapple.registry.ModContent;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Draws every visible rope and drives the local player's movement on theirs. */
public final class ClientRopes {
	public enum Aim { NONE, IN_RANGE, OUT_OF_RANGE, ATTACHED }

	private static final Map<Integer, Rope> ROPES = new HashMap<>();
	private static final int TIMEOUT_TICKS = 40;
	private static final double SEGMENT = 0.15;

	private static Aim aim = Aim.NONE;
	private static boolean jumpWasDown;

	private ClientRopes() {
	}

	private static final class Rope {
		final Vec3 anchor;
		final int flightTicks;
		final double reelSpeed;
		int age;
		int ttl = TIMEOUT_TICKS;
		boolean released;
		double swingLength = -1;

		Rope(Vec3 anchor, int flightTicks, double reelSpeed) {
			this.reelSpeed = reelSpeed;
			this.anchor = anchor;
			this.flightTicks = flightTicks;
		}
	}

	public static Aim aim() {
		return aim;
	}

	public static void clear() {
		ROPES.clear();
		aim = Aim.NONE;
	}

	public static void accept(RopePayload payload) {
		if (!payload.active()) {
			ROPES.remove(payload.entityId());
			return;
		}

		Vec3 anchor = new Vec3(payload.x(), payload.y(), payload.z());
		Rope rope = ROPES.get(payload.entityId());

		if (rope != null && rope.anchor.distanceToSqr(anchor) < 0.01) {
			rope.ttl = TIMEOUT_TICKS;
		} else {
			ROPES.put(payload.entityId(), new Rope(anchor, payload.flightTicks(), payload.reelSpeed()));
		}
	}

	public static void tick(Minecraft client) {
		ClientLevel level = client.level;
		LocalPlayer player = client.player;

		if (level == null || player == null) {
			clear();
			return;
		}

		if (client.isPaused()) {
			return;
		}

		boolean jumpDown = client.options.keyJump.isDown();
		boolean jumpPressed = jumpDown && !jumpWasDown;
		jumpWasDown = jumpDown;

		Iterator<Map.Entry<Integer, Rope>> iterator = ROPES.entrySet().iterator();

		while (iterator.hasNext()) {
			Map.Entry<Integer, Rope> entry = iterator.next();
			Entity entity = level.getEntity(entry.getKey());
			Rope rope = entry.getValue();

			if (--rope.ttl < 0 || !(entity instanceof Player owner)) {
				iterator.remove();
				continue;
			}

			if (rope.released) {
				continue;
			}

			rope.age++;
			double progress = rope.flightTicks <= 0 ? 1 : Math.min(1, (double) rope.age / rope.flightTicks);

			if (owner == player) {
				if (jumpPressed) {
					launch(player, rope, progress >= 1);
					continue;
				}

				if (progress >= 1) {
					pull(client, player, rope);
				}
			}

			draw(level, owner, rope.anchor, progress);
		}

		updateAim(player);
	}

	private static void launch(LocalPlayer player, Rope rope, boolean attached) {
		rope.released = true;

		if (attached) {
			Vec3 velocity = player.getDeltaMovement();
			player.setDeltaMovement(velocity.x, Math.max(velocity.y, 0) + 0.55, velocity.z);
		}

		ClientPlayNetworking.send(ReleasePayload.INSTANCE);
	}

	/** Reel toward the anchor, or swing on a fixed-length rope while sneaking. */
	private static void pull(Minecraft client, LocalPlayer player, Rope rope) {
		Vec3 toAnchor = rope.anchor.subtract(player.position().add(0, player.getBbHeight() * 0.5, 0));
		double distance = toAnchor.length();

		if (distance < 0.05) {
			return;
		}

		Vec3 direction = toAnchor.scale(1 / distance);
		Vec3 velocity = player.getDeltaMovement();

		if (client.options.keyShift.isDown()) {
			if (rope.swingLength < 0) {
				rope.swingLength = distance;
			}

			if (distance > rope.swingLength) {
				double radial = velocity.dot(direction);

				if (radial < 0) {
					velocity = velocity.subtract(direction.scale(radial));
				}

				velocity = velocity.add(direction.scale(Math.min((distance - rope.swingLength) * 0.25, 0.6)));
			}
		} else {
			rope.swingLength = -1;

			if (distance < 1.5) {
				velocity = toAnchor.scale(0.2);
			} else {
				double speed = rope.reelSpeed * Math.min(1, distance / 4);
				velocity = velocity.add(direction.scale(speed).subtract(velocity).scale(0.2)).add(0, 0.08, 0);

				if (player.onGround() && direction.y > 0.1) {
					velocity = new Vec3(velocity.x, Math.max(velocity.y, 0.42), velocity.z);
				}
			}
		}

		player.setDeltaMovement(velocity);
	}

	private static void draw(ClientLevel level, Player owner, Vec3 anchor, double progress) {
		Vec3 forward = owner.getViewVector(1.0F);
		double yaw = Math.toRadians(owner.getYRot());
		double side = owner.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;

		if (!(owner.getMainHandItem().getItem() instanceof GrapplingHookItem)) {
			side = -side;
		}

		Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
		Vec3 hand = owner.getEyePosition()
				.add(forward.scale(0.6))
				.add(right.scale(0.35 * side))
				.add(0, -0.3, 0);

		Vec3 rope = anchor.subtract(hand).scale(progress);
		int segments = (int) Math.min(500, Math.ceil(rope.length() / SEGMENT));

		for (int i = 1; i < segments; i++) {
			double t = (double) i / segments;
			// A little whip wave while the hook is still flying.
			double wave = progress < 1 ? Math.sin(t * Math.PI * 6) * 0.2 * (1 - progress) : 0;
			level.addParticle(ModContent.ROPE,
					hand.x + rope.x * t, hand.y + rope.y * t + wave, hand.z + rope.z * t, 0, 0, 0);
		}

		level.addParticle(ModContent.HOOK_HEAD, hand.x + rope.x, hand.y + rope.y, hand.z + rope.z, 0, 0, 0);
	}

	private static void updateAim(LocalPlayer player) {
		if (ROPES.containsKey(player.getId()) && !ROPES.get(player.getId()).released) {
			aim = Aim.ATTACHED;
			return;
		}

		GrapplingHookItem item = heldHook(player);

		if (item == null) {
			aim = Aim.NONE;
		} else {
			boolean canHook = !Combat.line(player, item.tier.range, 0.3).isEmpty()
					|| GrapplingHookItem.aim(player, item.tier.range).getType() == HitResult.Type.BLOCK;
			aim = canHook
					? Aim.IN_RANGE : Aim.OUT_OF_RANGE;
		}
	}

	private static GrapplingHookItem heldHook(Player player) {
		if (player.getMainHandItem().getItem() instanceof GrapplingHookItem main) {
			return main;
		}

		return player.getOffhandItem().getItem() instanceof GrapplingHookItem off ? off : null;
	}
}
