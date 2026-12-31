package me.znianxgang.integratedserverdebuginfoport.debug;

import me.znianxgang.integratedserverdebuginfoport.IntegratedServerDebugInfoPort;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/// Client to server: announces the protocol version before the client subscribes or requests snapshots.
public record DebugHandshakePayload(int protocolVersion) implements CustomPacketPayload {
	public static final Type<DebugHandshakePayload> TYPE = new Type<>(IntegratedServerDebugInfoPort.id("debug_handshake"));
	public static final StreamCodec<FriendlyByteBuf, DebugHandshakePayload> STREAM_CODEC =
			StreamCodec.of(DebugHandshakePayload::encode, DebugHandshakePayload::decode);

	private static void encode(FriendlyByteBuf buf, DebugHandshakePayload payload) {
		buf.writeVarInt(payload.protocolVersion);
	}

	private static DebugHandshakePayload decode(FriendlyByteBuf buf) {
		return new DebugHandshakePayload(buf.readVarInt());
	}

	@Override
	public Type<DebugHandshakePayload> type() {
		return TYPE;
	}
}
