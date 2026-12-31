package me.znianxgang.integratedserverdebuginfoport.debug;

import java.util.ArrayList;
import java.util.List;

import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import me.znianxgang.integratedserverdebuginfoport.IntegratedServerDebugInfoPort;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/// Server to client: one sample of the integrated-server-only debug data.
public record DebugSnapshotPayload(ServerDebugSnapshot snapshot) implements CustomPacketPayload {
	public static final Type<DebugSnapshotPayload> TYPE = new Type<>(IntegratedServerDebugInfoPort.id("debug_snapshot"));
	public static final StreamCodec<FriendlyByteBuf, DebugSnapshotPayload> STREAM_CODEC =
			StreamCodec.of(DebugSnapshotPayload::encode, DebugSnapshotPayload::decode);

	private static void encode(FriendlyByteBuf buf, DebugSnapshotPayload payload) {
		ServerDebugSnapshot snapshot = payload.snapshot;
		int flags = snapshot.flags();
		if ((flags & ~DebugSync.ALL_FLAGS) != 0) {
			throw new EncoderException("Unknown debug info port flags: " + flags);
		}
		buf.writeInt(DebugSync.PROTOCOL_VERSION);
		buf.writeIdentifier(snapshot.dimension());
		buf.writeBlockPos(snapshot.cameraPos());
		buf.writeLong(snapshot.centerChunk());
		buf.writeVarInt(flags);

		if ((flags & DebugSync.FLAG_TPS) != 0) {
			buf.writeBoolean(snapshot.integrated());
			buf.writeBoolean(snapshot.frozen());
			buf.writeBoolean(snapshot.steppingForward());
			buf.writeBoolean(snapshot.sprinting());
			buf.writeFloat(snapshot.smoothedTickMs());
			buf.writeFloat(snapshot.targetTickMs());
		}

		if ((flags & DebugSync.FLAG_GENERATION) != 0) {
			List<DebugTextFact> facts = snapshot.generationFacts();
			int count = Math.min(facts.size(), DebugSync.MAX_DEBUG_FACTS);
			buf.writeVarInt(count);
			for (int i = 0; i < count; i++) {
				DebugTextFact fact = facts.get(i);
				buf.writeUtf(
						DebugSync.truncate(fact.name(), DebugSync.MAX_DEBUG_FACT_NAME_CHARS),
						DebugSync.MAX_DEBUG_FACT_NAME_CHARS
				);
				buf.writeUtf(
						DebugSync.truncate(fact.value(), DebugSync.MAX_DEBUG_FACT_VALUE_CHARS),
						DebugSync.MAX_DEBUG_FACT_VALUE_CHARS
				);
			}
		}

		if ((flags & DebugSync.FLAG_LOAD_STATUS) != 0) {
			int radius = snapshot.loadStatusRadius();
			if (radius < 0 || radius > DebugSync.MAX_LOAD_STATUS_RADIUS) {
				throw new EncoderException("Invalid chunk-load radius: " + radius);
			}
			int diameter = radius * 2 + 1;
			int expected = diameter * diameter;
			byte[] loadStatus = snapshot.loadStatus();
			if (loadStatus.length != expected) {
				throw new EncoderException("Invalid chunk-load grid length: " + loadStatus.length);
			}
			buf.writeVarInt(radius);
			buf.writeByteArray(loadStatus);
		}

		if ((flags & DebugSync.FLAG_SPAWN_COUNTS) != 0) {
			buf.writeBoolean(snapshot.spawnCountsPresent());
			if (snapshot.spawnCountsPresent()) {
				buf.writeVarInt(snapshot.spawnableChunks());
				int[] counts = snapshot.mobCategoryCounts();
				if (counts.length > DebugSync.MAX_MOB_CATEGORY_COUNTS) {
					throw new EncoderException("Invalid mob category count: " + counts.length);
				}
				buf.writeVarInt(counts.length);
				for (int count : counts) {
					buf.writeVarInt(count);
				}
			}
		}

		if ((flags & DebugSync.FLAG_LOCAL_DIFFICULTY) != 0) {
			buf.writeBoolean(snapshot.localDifficultyPresent());
			if (snapshot.localDifficultyPresent()) {
				buf.writeFloat(snapshot.effectiveDifficulty());
				buf.writeFloat(snapshot.specialMultiplier());
			}
		}

		if ((flags & DebugSync.FLAG_CHUNK_SOURCE) != 0) {
			buf.writeVarInt(snapshot.serverChunks());
			buf.writeUtf(
					DebugSync.truncate(snapshot.serverEntities(), DebugSync.MAX_SERVER_ENTITIES_CHARS),
					DebugSync.MAX_SERVER_ENTITIES_CHARS
			);
		}

		if ((flags & DebugSync.FLAG_POSITION) != 0) {
			buf.writeVarInt(snapshot.forcedChunks());
		}

		if ((flags & DebugSync.FLAG_HEIGHTMAP) != 0) {
			buf.writeBoolean(snapshot.serverChunkAvailable());
			if (snapshot.serverChunkAvailable()) {
				int[] heights = snapshot.serverHeightmaps();
				if (heights.length > DebugSync.MAX_HEIGHTMAP_COUNTS) {
					throw new EncoderException("Invalid heightmap count: " + heights.length);
				}
				buf.writeVarInt(heights.length);
				for (int height : heights) {
					buf.writeInt(height);
				}
			}
		}

		if ((flags & DebugSync.FLAG_CHUNK_DEBUG_RENDERER) != 0) {
			List<String> chunkDebug = snapshot.chunkDebug();
			if (chunkDebug.size() != DebugSync.CHUNK_DEBUG_COUNT) {
				throw new EncoderException("Invalid chunk-debug entry count: " + chunkDebug.size());
			}
			buf.writeVarInt(chunkDebug.size());
			for (String value : chunkDebug) {
				buf.writeUtf(
						DebugSync.truncate(value, DebugSync.MAX_CHUNK_DEBUG_CHARS),
						DebugSync.MAX_CHUNK_DEBUG_CHARS
				);
			}
		}
	}

	private static DebugSnapshotPayload decode(FriendlyByteBuf buf) {
		int protocolVersion = buf.readInt();
		if (protocolVersion != DebugSync.PROTOCOL_VERSION) {
			throw new DecoderException("Unsupported debug info port protocol version: " + protocolVersion);
		}

		Identifier dimension = buf.readIdentifier();
		BlockPos cameraPos = buf.readBlockPos();
		long centerChunk = buf.readLong();
		int flags = buf.readVarInt();
		if ((flags & ~DebugSync.ALL_FLAGS) != 0) {
			throw new DecoderException("Unknown debug info port flags: " + flags);
		}

		boolean integrated = false;
		boolean frozen = false;
		boolean steppingForward = false;
		boolean sprinting = false;
		float smoothedTickMs = 0.0F;
		float targetTickMs = 0.0F;
		List<DebugTextFact> generationFacts = List.of();
		int loadStatusRadius = 0;
		byte[] loadStatus = new byte[0];
		boolean spawnCountsPresent = false;
		int spawnableChunks = 0;
		int[] mobCategoryCounts = new int[0];
		boolean localDifficultyPresent = false;
		float effectiveDifficulty = 0.0F;
		float specialMultiplier = 0.0F;
		int serverChunks = 0;
		String serverEntities = "";
		int forcedChunks = 0;
		boolean serverChunkAvailable = false;
		int[] serverHeightmaps = new int[0];
		List<String> chunkDebug = List.of();

		if ((flags & DebugSync.FLAG_TPS) != 0) {
			integrated = buf.readBoolean();
			frozen = buf.readBoolean();
			steppingForward = buf.readBoolean();
			sprinting = buf.readBoolean();
			smoothedTickMs = buf.readFloat();
			targetTickMs = buf.readFloat();
		}

		if ((flags & DebugSync.FLAG_GENERATION) != 0) {
			int count = buf.readVarInt();
			if (count < 0 || count > DebugSync.MAX_DEBUG_FACTS) {
				throw new DecoderException("Invalid debug fact count: " + count);
			}
			generationFacts = new ArrayList<>(count);
			for (int i = 0; i < count; i++) {
				generationFacts.add(new DebugTextFact(
						buf.readUtf(DebugSync.MAX_DEBUG_FACT_NAME_CHARS),
						buf.readUtf(DebugSync.MAX_DEBUG_FACT_VALUE_CHARS)
				));
			}
		}

		if ((flags & DebugSync.FLAG_LOAD_STATUS) != 0) {
			loadStatusRadius = buf.readVarInt();
			if (loadStatusRadius < 0 || loadStatusRadius > DebugSync.MAX_LOAD_STATUS_RADIUS) {
				throw new DecoderException("Invalid chunk-load radius: " + loadStatusRadius);
			}
			int diameter = loadStatusRadius * 2 + 1;
			int expected = diameter * diameter;
			loadStatus = buf.readByteArray(expected);
			if (loadStatus == null || loadStatus.length != expected) {
				throw new DecoderException("Invalid chunk-load grid length: " + (loadStatus == null ? -1 : loadStatus.length));
			}
		}

		if ((flags & DebugSync.FLAG_SPAWN_COUNTS) != 0) {
			spawnCountsPresent = buf.readBoolean();
			if (spawnCountsPresent) {
				spawnableChunks = buf.readVarInt();
				int count = buf.readVarInt();
				if (count < 0 || count > DebugSync.MAX_MOB_CATEGORY_COUNTS) {
					throw new DecoderException("Invalid mob category count: " + count);
				}
				mobCategoryCounts = new int[count];
				for (int i = 0; i < count; i++) {
					mobCategoryCounts[i] = buf.readVarInt();
				}
			}
		}

		if ((flags & DebugSync.FLAG_LOCAL_DIFFICULTY) != 0) {
			localDifficultyPresent = buf.readBoolean();
			if (localDifficultyPresent) {
				effectiveDifficulty = buf.readFloat();
				specialMultiplier = buf.readFloat();
			}
		}

		if ((flags & DebugSync.FLAG_CHUNK_SOURCE) != 0) {
			serverChunks = buf.readVarInt();
			serverEntities = buf.readUtf(DebugSync.MAX_SERVER_ENTITIES_CHARS);
		}

		if ((flags & DebugSync.FLAG_POSITION) != 0) {
			forcedChunks = buf.readVarInt();
		}

		if ((flags & DebugSync.FLAG_HEIGHTMAP) != 0) {
			serverChunkAvailable = buf.readBoolean();
			if (serverChunkAvailable) {
				int count = buf.readVarInt();
				if (count < 0 || count > DebugSync.MAX_HEIGHTMAP_COUNTS) {
					throw new DecoderException("Invalid heightmap count: " + count);
				}
				serverHeightmaps = new int[count];
				for (int i = 0; i < count; i++) {
					serverHeightmaps[i] = buf.readInt();
				}
			}
		}

		if ((flags & DebugSync.FLAG_CHUNK_DEBUG_RENDERER) != 0) {
			int count = buf.readVarInt();
			if (count != DebugSync.CHUNK_DEBUG_COUNT) {
				throw new DecoderException("Invalid chunk-debug entry count: " + count);
			}
			chunkDebug = new ArrayList<>(count);
			for (int i = 0; i < count; i++) {
				chunkDebug.add(buf.readUtf(DebugSync.MAX_CHUNK_DEBUG_CHARS));
			}
		}

		return new DebugSnapshotPayload(new ServerDebugSnapshot(
				dimension,
				cameraPos,
				centerChunk,
				flags,
				integrated,
				frozen,
				steppingForward,
				sprinting,
				smoothedTickMs,
				targetTickMs,
				generationFacts,
				loadStatusRadius,
				loadStatus,
				spawnCountsPresent,
				spawnableChunks,
				mobCategoryCounts,
				localDifficultyPresent,
				effectiveDifficulty,
				specialMultiplier,
				serverChunks,
				serverEntities,
				forcedChunks,
				serverChunkAvailable,
				serverHeightmaps,
				chunkDebug
		));
	}

	@Override
	public Type<DebugSnapshotPayload> type() {
		return TYPE;
	}
}
