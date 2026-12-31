package me.znianxgang.integratedserverdebuginfoport.client.debug;

import me.znianxgang.integratedserverdebuginfoport.debug.DebugHandshakePayload;
import me.znianxgang.integratedserverdebuginfoport.debug.DebugHandshakeResponsePayload;
import me.znianxgang.integratedserverdebuginfoport.debug.DebugRequestPayload;
import me.znianxgang.integratedserverdebuginfoport.debug.DebugSnapshotPayload;
import me.znianxgang.integratedserverdebuginfoport.debug.DebugSync;
import me.znianxgang.integratedserverdebuginfoport.debug.ServerDebugSnapshot;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;

/// Client-side subscription loop and latest snapshot cache. No packet is sent when the integrated server is present.
public final class IntegratedServerDebugInfoPortClientRuntime {
	private static volatile ServerDebugSnapshot latest;
	private static volatile long latestReceivedAt;
	private static int lastFlags;
	private static int ticksSinceRequest;
	private static Identifier lastDimension;
	private static BlockPos lastCameraPos;
	private static long lastCenterChunk = Long.MIN_VALUE;
	private static boolean handshakeAccepted;
	private static boolean handshakeRejected;
	private static long handshakeStartedAt;
	private static boolean initialized;

	public static void init() {
		if (initialized) {
			return;
		}

		initialized = true;
		ClientPlayNetworking.registerGlobalReceiver(DebugHandshakeResponsePayload.TYPE, (payload, context) -> acceptHandshake(payload));
		ClientPlayNetworking.registerGlobalReceiver(DebugSnapshotPayload.TYPE, (payload, context) -> accept(payload.snapshot()));
		ClientTickEvents.END_CLIENT_TICK.register(IntegratedServerDebugInfoPortClientRuntime::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> reset());
	}

	private static void acceptHandshake(DebugHandshakeResponsePayload response) {
		if (response.accepted() && response.protocolVersion() == DebugSync.PROTOCOL_VERSION) {
			handshakeAccepted = true;
			handshakeRejected = false;
			handshakeStartedAt = 0L;
			return;
		}

		handshakeAccepted = false;
		handshakeRejected = true;
		handshakeStartedAt = 0L;
		clearState();
	}

	private static void accept(ServerDebugSnapshot snapshot) {
		latest = snapshot;
		latestReceivedAt = Util.getMillis();
	}

	public static ServerDebugSnapshot snapshot(Level level) {
		ServerDebugSnapshot snapshot = latest;
		if (snapshot == null || level == null) {
			return null;
		}

		if (!snapshot.dimension().equals(level.dimension().identifier())) {
			return null;
		}

		if (Util.getMillis() - latestReceivedAt > DebugSync.SNAPSHOT_MAX_AGE_MS) {
			return null;
		}

		return snapshot;
	}

	private static void tick(Minecraft client) {
		if (client.getSingleplayerServer() != null
				|| client.player == null
				|| client.level == null
				|| client.getConnection() == null
				|| client.getCameraEntity() == null) {
			clearState();
			return;
		}

		Identifier dimension = client.level.dimension().identifier();
		BlockPos cameraPos = client.getCameraEntity().blockPosition();
		long centerChunk = client.player.chunkPosition().pack();
		int flags = enabledFlags(client);
		if (flags == 0) {
			if (lastFlags != 0 && ClientPlayNetworking.canSend(DebugRequestPayload.TYPE)) {
				ClientPlayNetworking.send(new DebugRequestPayload(dimension, cameraPos, centerChunk, 0));
			}

			clearState();
			return;
		}

		if (!ClientPlayNetworking.canSend(DebugHandshakePayload.TYPE)
				|| !ClientPlayNetworking.canSend(DebugRequestPayload.TYPE)) {
			clearState();
			return;
		}

		if (handshakeRejected) {
			clearState();
			return;
		}

		long now = Util.getMillis();
		if (!handshakeAccepted) {
			if (handshakeStartedAt == 0L) {
				handshakeStartedAt = now;
				ClientPlayNetworking.send(new DebugHandshakePayload(DebugSync.PROTOCOL_VERSION));
			} else if (now - handshakeStartedAt >= DebugSync.HANDSHAKE_TIMEOUT_MS) {
				handshakeRejected = true;
				handshakeStartedAt = 0L;
				clearState();
			}
			return;
		}

		boolean changed = flags != lastFlags
				|| !dimension.equals(lastDimension)
				|| !cameraPos.equals(lastCameraPos)
				|| centerChunk != lastCenterChunk;
			++ticksSinceRequest;

		if (changed || ticksSinceRequest >= DebugSync.REQUEST_INTERVAL_TICKS) {
			ClientPlayNetworking.send(new DebugRequestPayload(dimension, cameraPos, centerChunk, flags));
			lastFlags = flags;
			lastDimension = dimension;
			lastCameraPos = cameraPos;
			lastCenterChunk = centerChunk;
			ticksSinceRequest = 0;
		}
	}

	private static int enabledFlags(Minecraft client) {
		int flags = 0;
		flags |= flag(client, DebugScreenEntries.CHUNK_GENERATION_STATS, DebugSync.FLAG_GENERATION);
		flags |= flag(client, DebugScreenEntries.CHUNK_LOAD_STATUS, DebugSync.FLAG_LOAD_STATUS);
		flags |= flag(client, DebugScreenEntries.ENTITY_SPAWN_COUNTS, DebugSync.FLAG_SPAWN_COUNTS);
		flags |= flag(client, DebugScreenEntries.LOCAL_DIFFICULTY, DebugSync.FLAG_LOCAL_DIFFICULTY);
		flags |= flag(client, DebugScreenEntries.CHUNK_SOURCE_STATS, DebugSync.FLAG_CHUNK_SOURCE);
		flags |= flag(client, DebugScreenEntries.TPS, DebugSync.FLAG_TPS);
		flags |= flag(client, DebugScreenEntries.PLAYER_POSITION, DebugSync.FLAG_POSITION);
		flags |= flag(client, DebugScreenEntries.HEIGHTMAP, DebugSync.FLAG_HEIGHTMAP);
		flags |= flag(client, DebugScreenEntries.VISUALIZE_CHUNKS_ON_SERVER, DebugSync.FLAG_CHUNK_DEBUG_RENDERER);
		return flags;
	}

	private static int flag(Minecraft client, ResourceKey<DebugScreenEntry> entry, int flag) {
		return client.debugEntries.isCurrentlyEnabled(entry) ? flag : 0;
	}

	private static void clearState() {
		latest = null;
		lastFlags = 0;
		lastDimension = null;
		lastCameraPos = null;
		lastCenterChunk = Long.MIN_VALUE;
		ticksSinceRequest = 0;
	}

	private static void reset() {
		clearState();
		latestReceivedAt = 0L;
		handshakeAccepted = false;
		handshakeRejected = false;
		handshakeStartedAt = 0L;
	}

	private IntegratedServerDebugInfoPortClientRuntime() {
	}
}
