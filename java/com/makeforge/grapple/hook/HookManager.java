package com.makeforge.grapple.hook;

import com.makeforge.grapple.combat.Combat;
import com.makeforge.grapple.combat.Momentum;
import com.makeforge.grapple.item.GrapplingHookItem;
import com.makeforge.grapple.item.HookTier;
import com.makeforge.grapple.net.RopePayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server-side authority over who is hooked to what. Movement itself runs on the client. */
public final class HookManager {
	private static final Map<UUID, Hook> HOOKS = new HashMap<>();
	private static final int RESYNC_TICKS = 10;
	private static final int COOLDOWN_TICKS = 8;
	private static final int MIN_HOOK_TICKS = 5;
	private static final int HARPOON_COOLDOWN_TICKS = 20;
	private static final int SLAM_COOLDOWN_TICKS = 40;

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
		if (Momentum.isSlamming(player)) {
			return;
		}

		Hook current = HOOKS.get(player.getUUID());

		if (current != null) {
			// Holding the button repeats "use", so a brand new hook ignores it.
			if (current.age >= MIN_HOOK_TICKS) {
				release(player);
			}

			return;
		}

		List<LivingEntity> targets = Combat.line(player, tier.range, 0.3);

		if (!targets.isEmpty()) {
			LivingEntity target = targets.getFirst();

			// From 5+ blocks you slam them; sneak (or be close) to yank them instead.
			if (player.distanceTo(target) >= 5 && !player.isShiftKeyDown()) {
				slam(player, hand, tier, target);
			} else {
				harpoon(player, hand, tier, target);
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

	private static void slam(ServerPlayer player, InteractionHand hand, HookTier tier, LivingEntity target) {
		Momentum.slam(player, target, tier.damage * 2, 0.8, 7);
		ItemStack stack = player.getItemInHand(hand);
		player.getCooldowns().addCooldown(stack, SLAM_COOLDOWN_TICKS);
		stack.hurtAndBreak(1, player, hand);
		sound(player, player.position(), SoundEvents.FISHING_BOBBER_THROW, 0.5F);
	}

	/** Hooking a mob hurts it and yanks it toward you. */
	private static void harpoon(ServerPlayer player, InteractionHand hand, HookTier tier, LivingEntity target) {
		Vec3 pull = player.position().subtract(target.position());
		double distance = pull.length();
		Vec3 yank = pull.normalize().scale(Math.min(distance * 0.18, 1.6));

		for (int i = 1; i < distance * 2; i++) {
			Vec3 at = player.getEyePosition().lerp(target.getBoundingBox().getCenter(), i / (distance * 2));
			player.level().sendParticles(ParticleTypes.CRIT, at.x, at.y - 0.2, at.z, 1, 0, 0, 0, 0);
		}

		Combat.damage(player, target, tier.damage);
		target.push(yank.x, yank.y + 0.35, yank.z);

		ItemStack stack = player.getItemInHand(hand);
		player.getCooldowns().addCooldown(stack, HARPOON_COOLDOWN_TICKS);
		stack.hurtAndBreak(1, player, hand);
		sound(player, target.position(), SoundEvents.ARROW_HIT, 0.9F);
	}

	public static void release(ServerPlayer player) {
		Hook hook = HOOKS.remove(player.getUUID());

		if (hook == null) {
			return;
		}

		Momentum.cushion(player);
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
				Momentum.cushion(player);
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
				&& carries(player, hook.tier);
	}

	/** Anywhere on the hotbar counts, so you can swap to a mace or spear mid-flight. */
	private static boolean carries(ServerPlayer player, HookTier tier) {
		for (int slot = 0; slot < 9; slot++) {
			if (isHook(player.getInventory().getItem(slot), tier)) {
				return true;
			}
		}

		return isHook(player.getOffhandItem(), tier);
	}

	private static boolean isHook(ItemStack stack, HookTier tier) {
		return stack.getItem() instanceof GrapplingHookItem item && item.tier == tier;
	}

	private static void sync(ServerPlayer player, Hook hook) {
		int remaining = Math.max(0, hook.flightTicks - hook.age);
		broadcast(player, new RopePayload(player.getId(), true, hook.anchor.x, hook.anchor.y, hook.anchor.z, remaining,
				(float) hook.tier.reelSpeed));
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
