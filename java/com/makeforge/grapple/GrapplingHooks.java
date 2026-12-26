package com.makeforge.grapple;

import com.makeforge.grapple.combat.Momentum;
import com.makeforge.grapple.net.MotionPayload;
import com.makeforge.grapple.hook.HookManager;
import com.makeforge.grapple.net.ReleasePayload;
import com.makeforge.grapple.net.RopePayload;
import com.makeforge.grapple.registry.ModContent;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;

public class GrapplingHooks implements ModInitializer {
	public static final String MOD_ID = "grapplinghooks";

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModContent.register();

		PayloadTypeRegistry.clientboundPlay().register(RopePayload.TYPE, RopePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(MotionPayload.TYPE, MotionPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ReleasePayload.TYPE, ReleasePayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(ReleasePayload.TYPE,
				(payload, context) -> HookManager.release(context.player()));
		ServerTickEvents.END_SERVER_TICK.register(HookManager::tick);
		ServerTickEvents.END_SERVER_TICK.register(Momentum::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			HookManager.clear();
			Momentum.clear();
		});
	}
}
