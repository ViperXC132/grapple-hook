package com.makeforge.grapple.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class WeaponItem extends Item {
	private final Weapon weapon;

	public WeaponItem(Weapon weapon, Properties properties) {
		super(properties);
		this.weapon = weapon;
	}

	@Override
	public InteractionResult use(Level level, Player user, InteractionHand hand) {
		if (!level.isClientSide() && user instanceof ServerPlayer player && weapon.ability.test(player)) {
			ItemStack stack = player.getItemInHand(hand);
			player.getCooldowns().addCooldown(stack, weapon.cooldownSeconds * 20);
			stack.hurtAndBreak(1, player, hand);
		}

		return InteractionResult.SUCCESS;
	}
}
