package com.makeforge.grapple.combat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/** Target selection and damage, shared by the hooks and the weapons. */
public final class Combat {
	private Combat() {
	}

	public static boolean canHit(Player player, LivingEntity target) {
		return target != player && target.isAlive() && !target.isSpectator()
				&& !(target instanceof ArmorStand) && !player.isAlliedTo(target)
				&& !(target instanceof Player other && !player.canHarmPlayer(other));
	}

	/** Where the crosshair ray ends: the first block, or max range. */
	public static Vec3 lookEnd(Player player, double range) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getViewVector(1.0F).scale(range));
		return player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, player)).getLocation();
	}

	/** Targets along the crosshair ray, nearest first. Walls block it. */
	public static List<LivingEntity> line(Player player, double range, double width) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = lookEnd(player, range);

		return player.level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(width + 1),
						target -> canHit(player, target) && target.getBoundingBox().inflate(width).clip(eye, end).isPresent())
				.stream()
				.sorted(Comparator.comparingDouble((LivingEntity target) -> target.distanceToSqr(eye)))
				.toList();
	}

	public static List<LivingEntity> around(Player player, Vec3 center, double radius) {
		return player.level().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius),
				target -> canHit(player, target) && target.distanceToSqr(center) <= radius * radius
						&& player.hasLineOfSight(target));
	}

	/** Targets in front of the player. A higher minDot means a narrower cone. */
	public static List<LivingEntity> cone(Player player, double range, double minDot) {
		Vec3 look = player.getViewVector(1.0F);
		return around(player, player.getEyePosition(), range).stream()
				.filter(target -> target.getBoundingBox().getCenter()
						.subtract(player.getEyePosition()).normalize().dot(look) >= minDot)
				.toList();
	}

	public static void damage(ServerPlayer player, LivingEntity target, float amount) {
		target.hurtServer(player.level(), player.level().damageSources().playerAttack(player), amount);
	}
}
