package com.makeforge.grapple.client;

import com.makeforge.grapple.GrapplingHooks;
import com.makeforge.grapple.net.RopePayload;
import com.makeforge.grapple.registry.ModContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

public class GrapplingHooksClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ParticleProviderRegistry.getInstance().register(ModContent.ROPE, sprites -> new RopeParticle.Provider(sprites, 0.03F));
		ParticleProviderRegistry.getInstance().register(ModContent.HOOK_HEAD, sprites -> new RopeParticle.Provider(sprites, 0.16F));

		ClientPlayNetworking.registerGlobalReceiver(RopePayload.TYPE, (payload, context) -> ClientRopes.accept(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> ClientRopes.clear());

		ClientTickEvents.START_CLIENT_TICK.register(ClientRopes::tick);
		HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, GrapplingHooks.id("aim"), GrappleHud::draw);
	}
}
