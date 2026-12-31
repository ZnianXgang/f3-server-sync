package me.znianxgang.integratedserverdebuginfoport.debug;

import me.znianxgang.integratedserverdebuginfoport.IntegratedServerDebugInfoPort;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/// Server to client: returns whether the client's protocol version was accepted. The version is always the server's.
public record DebugHandshakeResponsePayload(int protocolVersion, boolean accepted) implements CustomPacketPayload {
	public static final Type<DebugHandshakeResponsePayload> TYPE =
			new Type<>(IntegratedServerDebugInfoPort.id("debug_handshake_response"));
	public static final StreamCodec<FriendlyByteBuf, DebugHandshakeResponsePayload> STREAM_CODEC =
			StreamCodec.of(DebugHandshakeResponsePayload::encode, DebugHandshakeResponsePayload::decode);

	private static void encode(FriendlyByteBuf buf, DebugHandshakeResponsePayload payload) {
		buf.writeVarInt(payload.protocolVersion);
		buf.writeBoolean(payload.accepted());
	}

	private static DebugHandshakeResponsePayload decode(FriendlyByteBuf buf) {
		return new DebugHandshakeResponsePayload(buf.readVarInt(), buf.readBoolean());
	}

	@Override
	public Type<DebugHandshakeResponsePayload> type() {
		return TYPE;
	}
}
