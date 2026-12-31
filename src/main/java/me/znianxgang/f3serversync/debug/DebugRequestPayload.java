package me.znianxgang.f3serversync.debug;

import me.znianxgang.f3serversync.F3ServerSync;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/// Client to server: request a server-side sample at the camera position, or unsubscribe when flags is zero.
public record DebugRequestPayload(Identifier dimension, BlockPos cameraPos, long centerChunk, int flags)
		implements CustomPacketPayload {
	public static final Type<DebugRequestPayload> TYPE = new Type<>(F3ServerSync.id("debug_request"));
	public static final StreamCodec<FriendlyByteBuf, DebugRequestPayload> STREAM_CODEC =
			StreamCodec.of(DebugRequestPayload::encode, DebugRequestPayload::decode);

	private static void encode(FriendlyByteBuf buf, DebugRequestPayload payload) {
		buf.writeIdentifier(payload.dimension);
		buf.writeBlockPos(payload.cameraPos);
		buf.writeLong(payload.centerChunk);
		buf.writeVarInt(payload.flags);
	}

	private static DebugRequestPayload decode(FriendlyByteBuf buf) {
		return new DebugRequestPayload(buf.readIdentifier(), buf.readBlockPos(), buf.readLong(), buf.readVarInt());
	}

	@Override
	public Type<DebugRequestPayload> type() {
		return TYPE;
	}
}
