package com.makeforge.grapple.net;

import com.makeforge.grapple.GrapplingHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RopePayload(int entityId, boolean active, double x, double y, double z, int flightTicks, float reelSpeed)
		implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<RopePayload> TYPE =
			new CustomPacketPayload.Type<>(GrapplingHooks.id("rope"));
	public static final StreamCodec<FriendlyByteBuf, RopePayload> CODEC =
			CustomPacketPayload.codec(RopePayload::write, RopePayload::new);

	private RopePayload(FriendlyByteBuf buf) {
		this(buf.readVarInt(), buf.readBoolean(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readVarInt(), buf.readFloat());
	}

	public static RopePayload stop(int entityId) {
		return new RopePayload(entityId, false, 0, 0, 0, 0, 0);
	}

	private void write(FriendlyByteBuf buf) {
		buf.writeVarInt(entityId);
		buf.writeBoolean(active);
		buf.writeDouble(x);
		buf.writeDouble(y);
		buf.writeDouble(z);
		buf.writeVarInt(flightTicks);
		buf.writeFloat(reelSpeed);
	}

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
