package com.makeforge.grapple.net;

import com.makeforge.grapple.GrapplingHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: the player jumped off the rope. */
public record ReleasePayload() implements CustomPacketPayload {
	public static final ReleasePayload INSTANCE = new ReleasePayload();
	public static final CustomPacketPayload.Type<ReleasePayload> TYPE =
			new CustomPacketPayload.Type<>(GrapplingHooks.id("release"));
	public static final StreamCodec<FriendlyByteBuf, ReleasePayload> CODEC = StreamCodec.unit(INSTANCE);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
