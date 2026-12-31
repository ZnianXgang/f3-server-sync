package me.znianxgang.integratedserverdebuginfoport.debug;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/// Registers the two custom play payloads. Must run on both the client and the server.
public final class DebugPayloads {
	private static boolean registered;

	public static void register() {
		if (registered) {
			return;
		}

		registered = true;
		PayloadTypeRegistry.serverboundPlay().register(DebugHandshakePayload.TYPE, DebugHandshakePayload.STREAM_CODEC);
		PayloadTypeRegistry.clientboundPlay().register(DebugHandshakeResponsePayload.TYPE, DebugHandshakeResponsePayload.STREAM_CODEC);
		PayloadTypeRegistry.serverboundPlay().register(DebugRequestPayload.TYPE, DebugRequestPayload.STREAM_CODEC);
		PayloadTypeRegistry.clientboundPlay().register(DebugSnapshotPayload.TYPE, DebugSnapshotPayload.STREAM_CODEC);
	}

	private DebugPayloads() {
	}
}
