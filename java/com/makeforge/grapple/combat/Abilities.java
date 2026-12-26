package com.makeforge.grapple.combat;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** One method per weapon. Returns false if nothing happened, so no cooldown is charged. */
public final class Abilities {
	private Abilities() {
	}

	public static boolean earthshaker(ServerPlayer player) {
		Vec3 center = player.position();

		for (LivingEntity target : Combat.around(player, center, 6)) {
			Combat.damage(player, target, 9);
			Vec3 away = target.position().subtract(center).normalize().scale(0.8);
			target.push(away.x, 0.7, away.z);
		}

		for (int i = 0; i < 32; i++) {
			double angle = Math.PI * 2 * i / 32;
			burst(player, ParticleTypes.CLOUD, center.add(Math.cos(angle) * 4, 0.2, Math.sin(angle) * 4), 2);
		}

		burst(player, ParticleTypes.EXPLOSION, center, 3);
		sound(player, SoundEvents.ANVIL_LAND, 0.6F);
		return true;
	}

	public static boolean stormStaff(ServerPlayer player) {
		List<LivingEntity> aimed = Combat.line(player, 40, 0.5);
		Vec3 point = aimed.isEmpty() ? Combat.lookEnd(player, 40) : aimed.getFirst().position();
		double distance = point.distanceTo(player.position());

		// Too close would fry the caster, max range means they aimed at the sky.
		if (distance < 5 || distance > 39) {
			return false;
		}

		LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(player.level(), EntitySpawnReason.TRIGGERED);

		if (bolt == null) {
			return false;
		}

		bolt.snapTo(point);
		player.level().addFreshEntity(bolt);
		Combat.around(player, point, 3).forEach(target -> Combat.damage(player, target, 8));
		return true;
	}

	public static boolean infernoLash(ServerPlayer player) {
		trail(player, ParticleTypes.FLAME, 10);

		for (LivingEntity target : Combat.line(player, 10, 0.8)) {
			Combat.damage(player, target, 6);
			target.igniteForSeconds(5);
		}

		sound(player, SoundEvents.BLAZE_SHOOT, 1.2F);
		return true;
	}

	public static boolean frostScepter(ServerPlayer player) {
		trail(player, ParticleTypes.SNOWFLAKE, 16);

		for (LivingEntity target : Combat.line(player, 16, 0.5)) {
			Combat.damage(player, target, 5);
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 3));
			target.setTicksFrozen(target.getTicksRequiredToFreeze() + 100);
		}

		sound(player, SoundEvents.GLASS_BREAK, 1.5F);
		return true;
	}

	public static boolean voidBlade(ServerPlayer player) {
		Vec3 start = player.position();
		Vec3 step = player.getViewVector(1.0F).scale(0.5);
		Vec3 end = start;

		for (int i = 1; i <= 20; i++) {
			Vec3 next = start.add(step.scale(i));

			if (!player.level().noCollision(player, player.getBoundingBox().move(next.subtract(start)))) {
				break;
			}

			end = next;
		}

		if (end.distanceTo(start) < 1) {
			return false;
		}

		for (LivingEntity target : Combat.line(player, end.distanceTo(start), 1.0)) {
			Combat.damage(player, target, 8);
		}

		burst(player, ParticleTypes.PORTAL, start.add(0, 1, 0), 40);
		player.teleportTo(end.x, end.y, end.z);
		player.resetFallDistance();
		burst(player, ParticleTypes.PORTAL, end.add(0, 1, 0), 40);
		sound(player, SoundEvents.ENDERMAN_TELEPORT, 1.2F);
		return true;
	}

	public static boolean bloodScythe(ServerPlayer player) {
		List<LivingEntity> targets = Combat.cone(player, 5, 0.2);

		for (LivingEntity target : targets) {
			Combat.damage(player, target, 7);
			burst(player, ParticleTypes.DAMAGE_INDICATOR, target.getBoundingBox().getCenter(), 6);
		}

		player.heal(Math.min(8, targets.size() * 2));
		burst(player, ParticleTypes.SWEEP_ATTACK, player.getEyePosition().add(player.getViewVector(1.0F).scale(2)), 3);
		sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F);
		return true;
	}

	public static boolean sonicCannon(ServerPlayer player) {
		Vec3 look = player.getViewVector(1.0F);
		trail(player, ParticleTypes.SONIC_BOOM, 24);

		for (LivingEntity target : Combat.line(player, 24, 0.7)) {
			Combat.damage(player, target, 12);
			target.push(look.x * 1.2, 0.3, look.z * 1.2);
		}

		sound(player, SoundEvents.WARDEN_SONIC_BOOM, 1.0F);
		return true;
	}

	public static boolean galeFan(ServerPlayer player) {
		Vec3 look = player.getViewVector(1.0F);
		trail(player, ParticleTypes.CLOUD, 9);

		for (LivingEntity target : Combat.cone(player, 9, 0.6)) {
			Combat.damage(player, target, 2);
			target.push(look.x * 1.8, 0.5, look.z * 1.8);
		}

		sound(player, SoundEvents.ENDER_DRAGON_FLAP, 1.3F);
		return true;
	}

	public static boolean gravityOrb(ServerPlayer player) {
		Vec3 center = Combat.lookEnd(player, 20);

		for (LivingEntity target : Combat.around(player, center, 7)) {
			Combat.damage(player, target, 4);
			target.setDeltaMovement(center.subtract(target.position()).scale(0.25).add(0, 0.3, 0));
		}

		burst(player, ParticleTypes.END_ROD, center, 60);
		sound(player, SoundEvents.EVOKER_CAST_SPELL, 0.8F);
		return true;
	}

	public static boolean venomFang(ServerPlayer player) {
		trail(player, ParticleTypes.ITEM_SLIME, 6);

		for (LivingEntity target : Combat.cone(player, 6, 0.5)) {
			Combat.damage(player, target, 4);
			target.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 1));
			target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
		}

		sound(player, SoundEvents.SPIDER_AMBIENT, 1.4F);
		return true;
	}

	public static boolean skyfallHammer(ServerPlayer player) {
		List<LivingEntity> targets = Combat.line(player, 32, 0.6);

		if (targets.isEmpty() || Momentum.isSlamming(player)) {
			return false;
		}

		Momentum.slam(player, targets.getFirst(), 16, 1.25, 11);
		sound(player, SoundEvents.ENDER_DRAGON_FLAP, 0.7F);
		return true;
	}

	public static boolean flashKatana(ServerPlayer player) {
		Vec3 look = player.getViewVector(1.0F);

		for (LivingEntity target : Combat.line(player, 9, 1.0)) {
			Combat.damage(player, target, 8);
		}

		Momentum.launch(player, new Vec3(look.x * 2.4, 0.25, look.z * 2.4));
		trail(player, ParticleTypes.SWEEP_ATTACK, 9);
		sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F);
		return true;
	}

	public static boolean rocketGauntlet(ServerPlayer player) {
		Momentum.launch(player, player.getViewVector(1.0F).scale(2.2));
		burst(player, ParticleTypes.FLAME, player.position(), 30);
		sound(player, SoundEvents.BLAZE_SHOOT, 0.8F);
		return true;
	}

	public static boolean springMaul(ServerPlayer player) {
		for (LivingEntity target : Combat.around(player, player.position(), 4)) {
			Combat.damage(player, target, 5);
		}

		Vec3 look = player.getViewVector(1.0F);
		Momentum.launch(player, new Vec3(look.x * 0.5, 1.6, look.z * 0.5));
		burst(player, ParticleTypes.ITEM_SLIME, player.position(), 30);
		sound(player, SoundEvents.ANVIL_LAND, 1.6F);
		return true;
	}

	/** Only works in the air. */
	public static boolean cometAnvil(ServerPlayer player) {
		if (player.onGround() || Momentum.isSlamming(player)) {
			return false;
		}

		Momentum.pound(player, 14);
		sound(player, SoundEvents.ENDER_DRAGON_FLAP, 0.5F);
		return true;
	}

	public static boolean recoilBlaster(ServerPlayer player) {
		Vec3 look = player.getViewVector(1.0F);

		for (LivingEntity target : Combat.cone(player, 7, 0.7)) {
			Combat.damage(player, target, 10);
			target.push(look.x, 0.4, look.z);
		}

		trail(player, ParticleTypes.CLOUD, 6);
		Momentum.launch(player, look.scale(-1.6));
		sound(player, SoundEvents.BLAZE_SHOOT, 0.5F);
		return true;
	}

	public static boolean shadowDagger(ServerPlayer player) {
		List<LivingEntity> targets = Combat.line(player, 20, 0.6);

		if (targets.isEmpty()) {
			return false;
		}

		LivingEntity target = targets.getFirst();
		Vec3 look = player.getViewVector(1.0F);
		Vec3 behind = target.position().add(new Vec3(look.x, 0, look.z).normalize().scale(1.5));

		if (!player.level().noCollision(player, player.getBoundingBox().move(behind.subtract(player.position())))) {
			behind = target.position();
		}

		burst(player, ParticleTypes.PORTAL, player.position().add(0, 1, 0), 30);
		player.teleportTo(behind.x, behind.y, behind.z);
		player.resetFallDistance();
		Combat.damage(player, target, 11);
		sound(player, SoundEvents.ENDERMAN_TELEPORT, 1.6F);
		return true;
	}

	public static boolean warpSpear(ServerPlayer player) {
		List<LivingEntity> targets = Combat.line(player, 32, 0.6);

		if (targets.isEmpty()) {
			return false;
		}

		LivingEntity target = targets.getFirst();
		Vec3 mine = player.position();
		Vec3 theirs = target.position();
		Combat.damage(player, target, 6);
		player.teleportTo(theirs.x, theirs.y, theirs.z);
		target.teleportTo(mine.x, mine.y, mine.z);
		player.resetFallDistance();
		burst(player, ParticleTypes.PORTAL, mine.add(0, 1, 0), 30);
		sound(player, SoundEvents.ENDERMAN_TELEPORT, 0.8F);
		return true;
	}

	/** Takes you and nearby mobs into the air for combos. */
	public static boolean updraftStaff(ServerPlayer player) {
		for (LivingEntity target : Combat.around(player, player.position(), 6)) {
			Combat.damage(player, target, 3);
			target.setDeltaMovement(0, 1.15, 0);
		}

		Momentum.launch(player, new Vec3(0, 1.2, 0));
		burst(player, ParticleTypes.CLOUD, player.position(), 40);
		sound(player, SoundEvents.ENDER_DRAGON_FLAP, 1.6F);
		return true;
	}

	public static boolean featherBlade(ServerPlayer player) {
		Vec3 look = player.getViewVector(1.0F);
		player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0));
		Momentum.launch(player, new Vec3(look.x * 1.2, 0.7, look.z * 1.2));
		burst(player, ParticleTypes.END_ROD, player.position(), 20);
		sound(player, SoundEvents.ENDER_DRAGON_FLAP, 1.9F);
		return true;
	}

	/** You and the target get dragged together. */
	public static boolean tetherChain(ServerPlayer player) {
		List<LivingEntity> targets = Combat.line(player, 24, 0.6);

		if (targets.isEmpty()) {
			return false;
		}

		LivingEntity target = targets.getFirst();
		Vec3 half = target.position().subtract(player.position()).scale(0.12);
		trail(player, ParticleTypes.CRIT, 24);
		Combat.damage(player, target, 6);
		target.push(-half.x, -half.y + 0.35, -half.z);
		Momentum.launch(player, half.add(0, 0.35, 0));
		sound(player, SoundEvents.FISHING_BOBBER_RETRIEVE, 0.6F);
		return true;
	}

	private static void trail(ServerPlayer player, ParticleOptions particle, double range) {
		Vec3 eye = player.getEyePosition().add(0, -0.3, 0);
		Vec3 path = Combat.lookEnd(player, range).subtract(eye);
		int steps = (int) (path.length() / 0.8);

		for (int i = 2; i <= steps; i++) {
			burst(player, particle, eye.add(path.scale((double) i / steps)), 1);
		}
	}

	private static void burst(ServerPlayer player, ParticleOptions particle, Vec3 at, int count) {
		double spread = count > 1 ? 0.4 : 0;
		player.level().sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, 0.02);
	}

	private static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F, pitch);
	}
}
