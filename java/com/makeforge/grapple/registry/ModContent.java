package com.makeforge.grapple.registry;

import com.makeforge.grapple.GrapplingHooks;
import com.makeforge.grapple.item.GrapplingHookItem;
import com.makeforge.grapple.item.HookTier;
import com.makeforge.grapple.item.Weapon;
import com.makeforge.grapple.item.WeaponItem;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.Arrays;
import java.util.List;

public final class ModContent {
	public static final Item IRON_HOOK = hook(HookTier.IRON, new Item.Properties().repairable(Items.IRON_INGOT).enchantable(14));
	public static final Item DIAMOND_HOOK = hook(HookTier.DIAMOND, new Item.Properties().repairable(Items.DIAMOND).enchantable(10));
	public static final Item NETHERITE_HOOK = hook(HookTier.NETHERITE,
			new Item.Properties().repairable(Items.NETHERITE_INGOT).enchantable(15).fireResistant());

	public static final List<Item> WEAPONS = Arrays.stream(Weapon.values()).map(ModContent::weapon).toList();

	public static final SimpleParticleType ROPE = particle("rope");
	public static final SimpleParticleType HOOK_HEAD = particle("hook_head");

	private ModContent() {
	}

	/** Calling this loads the class, which runs the registrations above. */
	public static void register() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, GrapplingHooks.id("main"), FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.grapplinghooks"))
				.icon(() -> new ItemStack(DIAMOND_HOOK))
				.displayItems((context, entries) -> {
					entries.accept(IRON_HOOK);
					entries.accept(DIAMOND_HOOK);
					entries.accept(NETHERITE_HOOK);
					WEAPONS.forEach(entries::accept);
				})
				.build());
	}

	private static Item hook(HookTier tier, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, GrapplingHooks.id(tier.id));
		properties.setId(key)
				.durability(tier.durability)
				.component(DataComponents.LORE, new ItemLore(List.of(
						Component.translatable("lore.grapplinghooks.range", (int) tier.range),
						Component.translatable("lore.grapplinghooks.controls"))));
		return Registry.register(BuiltInRegistries.ITEM, key, new GrapplingHookItem(tier, properties));
	}

	private static Item weapon(Weapon weapon) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, GrapplingHooks.id(weapon.id));
		Item.Properties properties = new Item.Properties().setId(key)
				.sword(weapon.material, weapon.meleeDamage, -2.6F)
				.component(DataComponents.LORE, new ItemLore(List.of(
						Component.translatable("lore.grapplinghooks." + weapon.id),
						Component.translatable("lore.grapplinghooks.cooldown", weapon.cooldownSeconds))));
		return Registry.register(BuiltInRegistries.ITEM, key, new WeaponItem(weapon, properties));
	}

	private static SimpleParticleType particle(String name) {
		return Registry.register(BuiltInRegistries.PARTICLE_TYPE, GrapplingHooks.id(name), FabricParticleTypes.simple(true));
	}
}
