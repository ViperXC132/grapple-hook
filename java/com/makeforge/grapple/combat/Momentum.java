package com.makeforge.grapple.combat;

import com.makeforge.grapple.hook.HookManager;
import com.makeforge.grapple.item.GrapplingHookItem;
import com.makeforge.grapple.net.MotionPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Launches, slams, ground pounds and the fall protection that goes with them. */
public final class Momentum {
	private static final Map<UUID, Move> MOVES = new HashMap<>();

	private Momentum() {
	}

	private static final class Move {
		final Level level;
		final LivingEntity target; // slam target, or null
		final boolean pound;
		final float damage;
		final int riseTicks;
		double peakY;
		int age;

		Move(ServerPlayer player, LivingEntity target, boolean pound, float damage, int riseTicks) {
			this.level = player.level();
			this.target = target;
			this.pound = pound;
			this.damage = damage;
			this.riseTicks = riseTicks;
			this.peakY = player.getY();
		}
	}

	/** Client owns player movement, so velocity is sent to it. */
	public static void push(ServerPlayer player, Vec3 velocity) {
		ServerPlayNetworking.send(player, new MotionPayload(velocity.x, velocity.y, velocity.z));
	}

	/** Push the player and protect them until they land. */
	public static void launch(ServerPlayer player, Vec3 velocity) {
		HookManager.release(player); // a live rope would override the move
		push(player, velocity);
		MOVES.put(player.getUUID(), new Move(player, null, false, 0, 0));
	}

	/** Hop up, dive at the target, hit it hard. */
	public static void slam(ServerPlayer player, LivingEntity target, float damage, double hop, int riseTicks) {
		HookManager.release(player); // a live rope would override the move
		push(player, new Vec3(0, hop, 0));
		MOVES.put(player.getUUID(), new Move(player, target, false, damage, riseTicks));
	}

	/** Dive straight down and shockwave on landing. */
	public static void pound(ServerPlayer player, float damage) {
		HookManager.release(player); // a live rope would override the move
		push(player, new Vec3(0, -2.2, 0));
		MOVES.put(player.getUUID(), new Move(player, null, true, damage, 0));
	}

	public static boolean isSlamming(ServerPlayer player) {
		Move move = MOVES.get(player.getUUID());
		return move != null && (move.target != null || move.pound);
	}

	/** A held mace keeps its fall distance so smash attacks still work. */
	public static void cushion(ServerPlayer player) {
		if (!player.getMainHandItem().is(Items.MACE)) {
			player.resetFallDistance();
		}
	}

	public static void clear() {
		MOVES.clear();
	}

	public static void tick(MinecraftServer server) {
		// Iterate over a copy: an impact can replace this player's move.
		for (Map.Entry<UUID, Move> entry : Map.copyOf(MOVES).entrySet()) {
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			Move move = entry.getValue();

			if (player == null || !player.isAlive() || player.level() != move.level) {
				MOVES.remove(entry.getKey());
				continue;
			}

			move.age++;
			move.peakY = Math.max(move.peakY, player.getY());

			if (move.target != null) {
				tickSlam(player, move);
			} else if (move.pound) {
				player.resetFallDistance();

				if (player.onGround() || move.age > 60) {
					shockwave(player, null, move.damage);
					MOVES.remove(entry.getKey());
				} else {
					push(player, new Vec3(0, -2.2, 0));
				}
			} else {
				cushion(player);

				if ((move.age > 8 && (player.onGround() || player.isInWater())) || move.age > 200) {
					MOVES.remove(entry.getKey());
				}
			}
		}
	}

	private static void tickSlam(ServerPlayer player, Move move) {
		player.resetFallDistance();

		if (!move.target.isAlive() || move.target.level() != move.level || move.age > 60) {
			launch(player, Vec3.ZERO);
			return;
		}

		Vec3 from = player.position().add(0, 1, 0);
		Vec3 path = move.target.getBoundingBox().getCenter().subtract(from);

		for (int i = 1; i < 12; i++) {
			Vec3 at = from.add(path.scale(i / 12.0));
			player.level().sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 1, 0, 0, 0, 0);
		}

		if (move.age < move.riseTicks) {
			return;
		}

		if (path.length() > 3) {
			push(player, path.normalize().scale(2));
			return;
		}

		impact(player, move);
	}

	private static void impact(ServerPlayer player, Move move) {
		// A held weapon lands a real hit first, so mace smash and enchantments apply.
		if (!(player.getMainHandItem().getItem() instanceof GrapplingHookItem)) {
			player.fallDistance = Math.max(0, move.peakY - player.getY());
			player.attack(move.target);
		}

		// Vanilla invulnerability frames keep whichever hit is stronger.
		Combat.damage(player, move.target, move.damage);
		move.target.push(0, 0.5, 0);
		shockwave(player, move.target, move.damage / 2);
		launch(player, new Vec3(0, 0.5, 0));
	}

	private static void shockwave(ServerPlayer player, LivingEntity skip, float damage) {
		Vec3 center = player.position();

		for (LivingEntity near : Combat.around(player, center, 5)) {
			if (near != skip) {
				Combat.damage(player, near, damage);
				near.push(0, 0.7, 0);
			}
		}

		player.level().sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.3, center.z, 4, 1, 0.2, 1, 0);
		player.level().sendParticles(ParticleTypes.CLOUD, center.x, center.y + 0.2, center.z, 40, 2, 0.1, 2, 0.05);
		player.level().playSound(null, center.x, center.y, center.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.0F, 0.6F);
	}
}
