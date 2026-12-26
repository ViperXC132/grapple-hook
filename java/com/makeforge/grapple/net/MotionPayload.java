package com.makeforge.grapple.net;

import com.makeforge.grapple.GrapplingHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> client: set the local player's velocity. */
public record MotionPayload(double x, double y, double z) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<MotionPayload> TYPE =
			new CustomPacketPayload.Type<>(GrapplingHooks.id("motion"));
	public static final StreamCodec<FriendlyByteBuf, MotionPayload> CODEC =
			CustomPacketPayload.codec(MotionPayload::write, MotionPayload::new);

	private MotionPayload(FriendlyByteBuf buf) {
		this(buf.readDouble(), buf.readDouble(), buf.readDouble());
	}

	private void write(FriendlyByteBuf buf) {
		buf.writeDouble(x);
		buf.writeDouble(y);
		buf.writeDouble(z);
	}

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
