package com.makeforge.grapple.hook;

import com.makeforge.grapple.item.GrapplingHookItem;
import com.makeforge.grapple.item.HookTier;
import com.makeforge.grapple.net.RopePayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Server-side authority over who is hooked to what. Movement itself runs on the client. */
public final class HookManager {
	private static final Map<UUID, Hook> HOOKS = new HashMap<>();
	private static final int RESYNC_TICKS = 10;
	private static final int COOLDOWN_TICKS = 8;
	private static final int MIN_HOOK_TICKS = 5;

	private HookManager() {
	}

	private static final class Hook {
		final Level level;
		final BlockPos block;
		final Vec3 anchor;
		final HookTier tier;
		final int flightTicks;
		int age;

		Hook(Level level, BlockPos block, Vec3 anchor, HookTier tier, int flightTicks) {
			this.level = level;
			this.block = block;
			this.anchor = anchor;
			this.tier = tier;
			this.flightTicks = flightTicks;
		}
	}

	/** Right-click: fire if idle, let go if already hooked. */
	public static void use(ServerPlayer player, InteractionHand hand, HookTier tier) {
		Hook current = HOOKS.get(player.getUUID());

		if (current != null) {
			// Holding the button repeats "use", so a brand new hook ignores it.
			if (current.age >= MIN_HOOK_TICKS) {
				release(player);
			}

			return;
		}

		BlockHitResult hit = GrapplingHookItem.aim(player, tier.range);

		if (hit.getType() != HitResult.Type.BLOCK) {
			player.sendOverlayMessage(Component.translatable("message.grapplinghooks.out_of_range"));
			return;
		}

		Vec3 anchor = hit.getLocation();
		int flight = (int) Math.ceil(player.getEyePosition().distanceTo(anchor) / tier.flightSpeed);
		Hook hook = new Hook(player.level(), hit.getBlockPos(), anchor, tier, flight);
		HOOKS.put(player.getUUID(), hook);

		player.getItemInHand(hand).hurtAndBreak(1, player, hand);
		sound(player, player.position(), SoundEvents.FISHING_BOBBER_THROW, 0.7F);
		sync(player, hook);
	}

	public static void release(ServerPlayer player) {
		Hook hook = HOOKS.remove(player.getUUID());

		if (hook == null) {
			return;
		}

		player.resetFallDistance();
		sound(player, player.position(), SoundEvents.FISHING_BOBBER_RETRIEVE, 1.1F);

		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack stack = player.getItemInHand(hand);

			if (stack.getItem() instanceof GrapplingHookItem) {
				player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
			}
		}

		broadcast(player, RopePayload.stop(player.getId()));
	}

	public static void tick(MinecraftServer server) {
		Iterator<Map.Entry<UUID, Hook>> iterator = HOOKS.entrySet().iterator();

		while (iterator.hasNext()) {
			Map.Entry<UUID, Hook> entry = iterator.next();
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());

			if (player == null) {
				iterator.remove();
				continue;
			}

			Hook hook = entry.getValue();

			if (!isValid(player, hook)) {
				iterator.remove();
				broadcast(player, RopePayload.stop(player.getId()));
				continue;
			}

			hook.age++;

			if (hook.age == hook.flightTicks) {
				sound(player, hook.anchor, SoundEvents.ARROW_HIT, 1.4F);
			}

			if (hook.age >= hook.flightTicks) {
				player.resetFallDistance();
			}

			if (hook.age % RESYNC_TICKS == 0) {
				sync(player, hook);
			}
		}
	}

	public static void clear() {
		HOOKS.clear();
	}

	private static boolean isValid(ServerPlayer player, Hook hook) {
		double maxDistance = hook.tier.range + 8;

		return player.isAlive()
				&& !player.isSpectator()
				&& !player.isPassenger()
				&& !player.isFallFlying()
				&& player.level() == hook.level
				&& !hook.level.getBlockState(hook.block).isAir()
				&& player.position().distanceToSqr(hook.anchor) <= maxDistance * maxDistance
				&& (holds(player, InteractionHand.MAIN_HAND, hook.tier) || holds(player, InteractionHand.OFF_HAND, hook.tier));
	}

	private static boolean holds(ServerPlayer player, InteractionHand hand, HookTier tier) {
		return player.getItemInHand(hand).getItem() instanceof GrapplingHookItem item && item.tier == tier;
	}

	private static void sync(ServerPlayer player, Hook hook) {
		int remaining = Math.max(0, hook.flightTicks - hook.age);
		broadcast(player, new RopePayload(player.getId(), true, hook.anchor.x, hook.anchor.y, hook.anchor.z, remaining));
	}

	private static void broadcast(ServerPlayer player, RopePayload payload) {
		ServerPlayNetworking.send(player, payload);

		for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
			if (watcher != player) {
				ServerPlayNetworking.send(watcher, payload);
			}
		}
	}

	private static void sound(ServerPlayer player, Vec3 at, SoundEvent sound, float pitch) {
		player.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, 0.8F, pitch);
	}
}
