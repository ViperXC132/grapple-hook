package com.makeforge.grapple.item;

import com.makeforge.grapple.combat.Abilities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ToolMaterial;

import java.util.function.Predicate;

/** The arsenal. Melee bonus damage and ability cooldown (seconds) are tuned here. */
public enum Weapon {
	EARTHSHAKER("earthshaker", ToolMaterial.IRON, 6, 6, Abilities::earthshaker),
	STORM_STAFF("storm_staff", ToolMaterial.IRON, 1, 6, Abilities::stormStaff),
	INFERNO_LASH("inferno_lash", ToolMaterial.DIAMOND, 2, 3, Abilities::infernoLash),
	FROST_SCEPTER("frost_scepter", ToolMaterial.DIAMOND, 1, 4, Abilities::frostScepter),
	VOID_BLADE("void_blade", ToolMaterial.DIAMOND, 4, 3, Abilities::voidBlade),
	BLOOD_SCYTHE("blood_scythe", ToolMaterial.NETHERITE, 4, 4, Abilities::bloodScythe),
	SONIC_CANNON("sonic_cannon", ToolMaterial.NETHERITE, 1, 8, Abilities::sonicCannon),
	GALE_FAN("gale_fan", ToolMaterial.IRON, 1, 3, Abilities::galeFan),
	GRAVITY_ORB("gravity_orb", ToolMaterial.DIAMOND, 1, 7, Abilities::gravityOrb),
	VENOM_FANG("venom_fang", ToolMaterial.IRON, 3, 3, Abilities::venomFang),
	SKYFALL_HAMMER("skyfall_hammer", ToolMaterial.NETHERITE, 5, 6, Abilities::skyfallHammer),
	FLASH_KATANA("flash_katana", ToolMaterial.DIAMOND, 4, 3, Abilities::flashKatana),
	ROCKET_GAUNTLET("rocket_gauntlet", ToolMaterial.IRON, 2, 4, Abilities::rocketGauntlet),
	SPRING_MAUL("spring_maul", ToolMaterial.IRON, 4, 3, Abilities::springMaul),
	COMET_ANVIL("comet_anvil", ToolMaterial.NETHERITE, 6, 5, Abilities::cometAnvil),
	RECOIL_BLASTER("recoil_blaster", ToolMaterial.IRON, 1, 4, Abilities::recoilBlaster),
	SHADOW_DAGGER("shadow_dagger", ToolMaterial.DIAMOND, 3, 5, Abilities::shadowDagger),
	WARP_SPEAR("warp_spear", ToolMaterial.DIAMOND, 3, 5, Abilities::warpSpear),
	UPDRAFT_STAFF("updraft_staff", ToolMaterial.IRON, 1, 7, Abilities::updraftStaff),
	FEATHER_BLADE("feather_blade", ToolMaterial.IRON, 3, 4, Abilities::featherBlade),
	TETHER_CHAIN("tether_chain", ToolMaterial.IRON, 2, 4, Abilities::tetherChain);

	public final String id;
	public final ToolMaterial material;
	public final float meleeDamage;
	public final int cooldownSeconds;
	public final Predicate<ServerPlayer> ability;

	Weapon(String id, ToolMaterial material, float meleeDamage, int cooldownSeconds, Predicate<ServerPlayer> ability) {
		this.id = id;
		this.material = material;
		this.meleeDamage = meleeDamage;
		this.cooldownSeconds = cooldownSeconds;
		this.ability = ability;
	}
}
