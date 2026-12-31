package me.znianxgang.integratedserverdebuginfoport.debug;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import me.znianxgang.integratedserverdebuginfoport.IntegratedServerDebugInfoPort;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

/// Receives debug-view subscriptions and answers with a freshly sampled snapshot.
public final class IntegratedServerDebugInfoPortServer {
	private static final Set<UUID> HANDSHAKEN_PLAYERS = ConcurrentHashMap.newKeySet();
	private static final DebugRequestRateLimiter REQUEST_RATE_LIMITER = new DebugRequestRateLimiter();
	private static boolean initialized;

	public static void init() {
		if (initialized) {
			return;
		}

		initialized = true;
		ServerPlayNetworking.registerGlobalReceiver(DebugHandshakePayload.TYPE, (payload, context) -> {
			onHandshake(context.player(), payload);
		});
		ServerPlayNetworking.registerGlobalReceiver(DebugRequestPayload.TYPE, (payload, context) -> {
			onRequest(context.server(), context.player(), payload);
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			UUID playerId = handler.player.getUUID();
			HANDSHAKEN_PLAYERS.remove(playerId);
			REQUEST_RATE_LIMITER.onDisconnect(playerId);
		});
	}

	private static void onHandshake(ServerPlayer player, DebugHandshakePayload handshake) {
		UUID playerId = player.getUUID();
		boolean accepted = handshake.protocolVersion() == DebugSync.PROTOCOL_VERSION;
		if (accepted) {
			HANDSHAKEN_PLAYERS.add(playerId);
		} else {
			HANDSHAKEN_PLAYERS.remove(playerId);
		}

		if (ServerPlayNetworking.canSend(player, DebugHandshakeResponsePayload.TYPE)) {
			ServerPlayNetworking.send(
					player,
					new DebugHandshakeResponsePayload(DebugSync.PROTOCOL_VERSION, accepted)
			);
		}
	}

	private static void onRequest(MinecraftServer server, ServerPlayer player, DebugRequestPayload request) {
		UUID playerId = player.getUUID();
		if (!HANDSHAKEN_PLAYERS.contains(playerId)) {
			return;
		}

		if (request.flags() == 0) {
			return;
		}

		int flags = request.flags() & DebugSync.ALL_FLAGS;
		if (flags == 0 || !isWithinWorld(request.cameraPos(), request.centerChunk())) {
			return;
		}

		ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, request.dimension());
		ServerLevel level = server.getLevel(dimension);
		if (level == null || !ServerPlayNetworking.canSend(player, DebugSnapshotPayload.TYPE)) {
			return;
		}

		long now = Util.getMillis();
		if (!REQUEST_RATE_LIMITER.tryAccept(playerId, now)) {
			return;
		}

		try {
			ServerDebugSnapshot snapshot = ServerDebugSampler.sample(
					server,
					level,
					request.cameraPos(),
					request.centerChunk(),
					flags
			);
			ServerPlayNetworking.send(player, new DebugSnapshotPayload(snapshot));
		} catch (RuntimeException e) {
			IntegratedServerDebugInfoPort.LOGGER.warn("Failed to sample debug info port data for {}", player.getScoreboardName(), e);
		}
	}

	private static boolean isWithinWorld(BlockPos cameraPos, long packedCenterChunk) {
		ChunkPos centerChunk = ChunkPos.unpack(packedCenterChunk);
		int maxChunkCoordinate = DebugSync.MAX_WORLD_COORDINATE >> 4;
		return Math.abs((long) cameraPos.getX()) <= DebugSync.MAX_WORLD_COORDINATE
				&& Math.abs((long) cameraPos.getZ()) <= DebugSync.MAX_WORLD_COORDINATE
				&& Math.abs((long) cameraPos.getY()) <= 100_000L
				&& Math.abs((long) centerChunk.x()) <= maxChunkCoordinate
				&& Math.abs((long) centerChunk.z()) <= maxChunkCoordinate;
	}

	private IntegratedServerDebugInfoPortServer() {
	}
}
