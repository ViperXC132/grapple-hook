package com.makeforge.grapple.item;

import com.makeforge.grapple.hook.HookManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class GrapplingHookItem extends Item {
	public final HookTier tier;

	public GrapplingHookItem(HookTier tier, Properties properties) {
		super(properties);
		this.tier = tier;
	}

	/** Shared by the server (firing) and the client (aim indicator). */
	public static BlockHitResult aim(Player player, double range) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getViewVector(1.0F).scale(range));
		return player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
	}

	@Override
	public InteractionResult use(Level level, Player user, InteractionHand hand) {
		if (!level.isClientSide() && user instanceof ServerPlayer player) {
			HookManager.use(player, hand, tier);
		}

		return InteractionResult.SUCCESS;
	}
}
