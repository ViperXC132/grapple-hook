package com.makeforge.grapple.item;

/** All balance numbers live here. Speeds are in blocks per tick. */
public enum HookTier {
	IRON("iron_grappling_hook", 24, 0.9, 3.0, 250, 4),
	DIAMOND("diamond_grappling_hook", 40, 1.25, 4.0, 900, 6),
	NETHERITE("netherite_grappling_hook", 56, 1.6, 5.0, 1600, 9);

	public final String id;
	public final double range;
	public final double reelSpeed;
	public final double flightSpeed;
	public final int durability;
	public final float damage;

	HookTier(String id, double range, double reelSpeed, double flightSpeed, int durability, float damage) {
		this.id = id;
		this.range = range;
		this.reelSpeed = reelSpeed;
		this.flightSpeed = flightSpeed;
		this.durability = durability;
		this.damage = damage;
	}
}
