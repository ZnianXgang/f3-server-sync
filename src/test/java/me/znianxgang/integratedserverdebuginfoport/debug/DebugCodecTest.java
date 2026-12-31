package me.znianxgang.integratedserverdebuginfoport.debug;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import io.netty.handler.codec.EncoderException;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;

/// Plain-main round-trip test; run with `gradlew codecTest` (also part of `check`).
public final class DebugCodecTest {
	public static void main(String[] args) {
		testAllFlags();
		testSparseFlags();
		testOversizedSnapshotIsBounded();
		testInvalidFixedSectionsAreRejected();
		testHandshakePayloads();
		System.out.println("DebugCodecTest passed");
	}

	private static void testAllFlags() {
		byte[] grid = new byte[25];
		for (int i = 0; i < grid.length; i++) {
			grid[i] = (byte) (i == 0 || i == 7 ? -1 : i % 11);
		}

		List<String> chunkDebug = new ArrayList<>(DebugSync.CHUNK_DEBUG_COUNT);
		for (int i = 0; i < DebugSync.CHUNK_DEBUG_COUNT; i++) {
			chunkDebug.add(i % 13 == 0 ? "null" : i + "\nSt: §2full§r\nCh: §2full§r\n§4full§r");
		}

		ServerDebugSnapshot expected = new ServerDebugSnapshot(
				Identifier.withDefaultNamespace("the_nether"),
				new BlockPos(12, 70, -34),
				ChunkPos.pack(1, -2),
				DebugSync.ALL_FLAGS,
				false,
				true,
				true,
				true,
				12.5F,
				50.0F,
				List.of(new DebugTextFact("Final Density", "0.500"), new DebugTextFact("(BB) Humidity", "Wet")),
				2,
				grid,
				true,
				42,
				new int[]{1, 2, 3, 4, 5, 6, 7, 8},
				true,
				1.5F,
				0.75F,
				123,
				"1,2,3,4,5,6,7",
				3,
				true,
				new int[]{-64, 10, -20, 40, 60, 63},
				chunkDebug
		);

		ServerDebugSnapshot actual = roundTrip(expected);
		check(actual.dimension().equals(expected.dimension()), "dimension");
		check(actual.cameraPos().equals(expected.cameraPos()), "camera position");
		check(actual.centerChunk() == expected.centerChunk(), "center chunk");
		check(actual.flags() == expected.flags(), "flags");
		check(actual.integrated() == expected.integrated(), "integrated flag");
		check(actual.frozen() == expected.frozen(), "frozen flag");
		check(actual.steppingForward() == expected.steppingForward(), "stepping flag");
		check(actual.sprinting() == expected.sprinting(), "sprinting flag");
		check(actual.smoothedTickMs() == expected.smoothedTickMs(), "smoothed tick time");
		check(actual.targetTickMs() == expected.targetTickMs(), "target tick time");
		check(actual.generationFacts().equals(expected.generationFacts()), "generation facts");
		check(actual.loadStatusRadius() == expected.loadStatusRadius(), "load status radius");
		check(Arrays.equals(actual.loadStatus(), expected.loadStatus()), "load status grid");
		check(actual.spawnCountsPresent() == expected.spawnCountsPresent(), "spawn counts presence");
		check(actual.spawnableChunks() == expected.spawnableChunks(), "spawnable chunks");
		check(Arrays.equals(actual.mobCategoryCounts(), expected.mobCategoryCounts()), "mob category counts");
		check(actual.localDifficultyPresent() == expected.localDifficultyPresent(), "local difficulty presence");
		check(actual.effectiveDifficulty() == expected.effectiveDifficulty(), "effective difficulty");
		check(actual.specialMultiplier() == expected.specialMultiplier(), "special multiplier");
		check(actual.serverChunks() == expected.serverChunks(), "server chunks");
		check(actual.serverEntities().equals(expected.serverEntities()), "server entity stats");
		check(actual.forcedChunks() == expected.forcedChunks(), "forced chunks");
		check(actual.serverChunkAvailable() == expected.serverChunkAvailable(), "server chunk availability");
		check(Arrays.equals(actual.serverHeightmaps(), expected.serverHeightmaps()), "heightmaps");
		check(actual.chunkDebug().equals(expected.chunkDebug()), "chunk debug strings");
	}

	private static void testSparseFlags() {
		ServerDebugSnapshot expected = new ServerDebugSnapshot(
				Identifier.withDefaultNamespace("overworld"),
				new BlockPos(0, 64, 0),
				ChunkPos.pack(0, 0),
				DebugSync.FLAG_TPS | DebugSync.FLAG_CHUNK_SOURCE | DebugSync.FLAG_POSITION,
				true,
				false,
				false,
				true,
				4.25F,
				20.0F,
				List.of(),
				0,
				new byte[0],
				false,
				0,
				new int[0],
				false,
				0.0F,
				0.0F,
				75,
				"10,20,30,40,50,60,70",
				0,
				false,
				new int[0],
				List.of()
		);

		ServerDebugSnapshot actual = roundTrip(expected);
		check(actual.flags() == expected.flags(), "sparse flags");
		check(actual.integrated() == expected.integrated(), "sparse integrated");
		check(actual.sprinting() == expected.sprinting(), "sparse sprinting");
		check(actual.targetTickMs() == expected.targetTickMs(), "sparse target tick time");
		check(actual.serverChunks() == expected.serverChunks(), "sparse server chunks");
		check(actual.forcedChunks() == expected.forcedChunks(), "sparse forced chunks");
		check(actual.generationFacts().isEmpty(), "sparse generation facts");
		check(actual.loadStatus().length == 0, "sparse load status");
		check(actual.mobCategoryCounts().length == 0, "sparse mob categories");
		check(actual.serverHeightmaps().length == 0, "sparse heightmaps");
		check(actual.chunkDebug().isEmpty(), "sparse chunk debug");
	}

	private static void testOversizedSnapshotIsBounded() {
		List<DebugTextFact> facts = new ArrayList<>();
		for (int i = 0; i < DebugSync.MAX_DEBUG_FACTS + 5; i++) {
			facts.add(new DebugTextFact("Fact " + i, "v".repeat(DebugSync.MAX_DEBUG_FACT_VALUE_CHARS + 25)));
		}
		facts.set(0, new DebugTextFact("n".repeat(DebugSync.MAX_DEBUG_FACT_NAME_CHARS + 10), facts.get(0).value()));

		List<String> chunkDebug = new ArrayList<>(DebugSync.CHUNK_DEBUG_COUNT);
		for (int i = 0; i < DebugSync.CHUNK_DEBUG_COUNT; i++) {
			chunkDebug.add("c".repeat(DebugSync.MAX_CHUNK_DEBUG_CHARS + 50));
		}

		ServerDebugSnapshot expected = new ServerDebugSnapshot(
				Identifier.withDefaultNamespace("overworld"),
				new BlockPos(1, 64, 1),
				ChunkPos.pack(0, 0),
				DebugSync.FLAG_GENERATION | DebugSync.FLAG_CHUNK_SOURCE | DebugSync.FLAG_CHUNK_DEBUG_RENDERER,
				false,
				false,
				false,
				false,
				0.0F,
				0.0F,
				facts,
				0,
				new byte[0],
				false,
				0,
				new int[0],
				false,
				0.0F,
				0.0F,
				7,
				"e".repeat(DebugSync.MAX_SERVER_ENTITIES_CHARS + 50),
				0,
				false,
				new int[0],
				chunkDebug
		);

		ServerDebugSnapshot actual = roundTrip(expected);
		check(actual.generationFacts().size() == DebugSync.MAX_DEBUG_FACTS, "capped generation fact count");
		check(
				actual.generationFacts().get(0).name().length() == DebugSync.MAX_DEBUG_FACT_NAME_CHARS,
				"truncated generation fact name"
		);
		check(
				actual.generationFacts().get(0).value().length() == DebugSync.MAX_DEBUG_FACT_VALUE_CHARS,
				"truncated generation fact value"
		);
		check(
				actual.serverEntities().length() == DebugSync.MAX_SERVER_ENTITIES_CHARS,
				"truncated server entity statistics"
		);
		check(
				actual.chunkDebug().get(0).length() == DebugSync.MAX_CHUNK_DEBUG_CHARS,
				"truncated chunk debug string"
		);
	}

	private static void testInvalidFixedSectionsAreRejected() {
		ServerDebugSnapshot invalidChunkDebug = new ServerDebugSnapshot(
				Identifier.withDefaultNamespace("overworld"),
				new BlockPos(0, 64, 0),
				ChunkPos.pack(0, 0),
				DebugSync.FLAG_CHUNK_DEBUG_RENDERER,
				false,
				false,
				false,
				false,
				0.0F,
				0.0F,
				List.of(),
				0,
				new byte[0],
				false,
				0,
				new int[0],
				false,
				0.0F,
				0.0F,
				0,
				"",
				0,
				false,
				new int[0],
				List.of("only one")
		);
		expectEncoderFailure(invalidChunkDebug, "chunk-debug entry count");

		ServerDebugSnapshot invalidHeightmaps = new ServerDebugSnapshot(
				Identifier.withDefaultNamespace("overworld"),
				new BlockPos(0, 64, 0),
				ChunkPos.pack(0, 0),
				DebugSync.FLAG_HEIGHTMAP,
				false,
				false,
				false,
				false,
				0.0F,
				0.0F,
				List.of(),
				0,
				new byte[0],
				false,
				0,
				new int[0],
				false,
				0.0F,
				0.0F,
				0,
				"",
				0,
				true,
				new int[DebugSync.MAX_HEIGHTMAP_COUNTS + 1],
				List.of()
		);
		expectEncoderFailure(invalidHeightmaps, "heightmap count");
	}

	private static void testHandshakePayloads() {
		DebugHandshakePayload handshake = roundTripPayload(
				DebugHandshakePayload.STREAM_CODEC,
				new DebugHandshakePayload(DebugSync.PROTOCOL_VERSION)
		);
		check(handshake.protocolVersion() == DebugSync.PROTOCOL_VERSION, "handshake protocol version");

		DebugHandshakeResponsePayload response = roundTripPayload(
				DebugHandshakeResponsePayload.STREAM_CODEC,
				new DebugHandshakeResponsePayload(DebugSync.PROTOCOL_VERSION, false)
		);
		check(response.protocolVersion() == DebugSync.PROTOCOL_VERSION, "handshake response protocol version");
		check(!response.accepted(), "handshake response rejection");
	}

	private static ServerDebugSnapshot roundTrip(ServerDebugSnapshot expected) {
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());

		try {
			DebugSnapshotPayload.STREAM_CODEC.encode(buf, new DebugSnapshotPayload(expected));
			ServerDebugSnapshot actual = DebugSnapshotPayload.STREAM_CODEC.decode(buf).snapshot();
			check(buf.readableBytes() == 0, "all bytes consumed");
			return actual;
		} finally {
			buf.release();
		}
	}

	private static <T> T roundTripPayload(
			net.minecraft.network.codec.StreamCodec<FriendlyByteBuf, T> codec,
			T expected
	) {
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());

		try {
			codec.encode(buf, expected);
			T actual = codec.decode(buf);
			check(buf.readableBytes() == 0, "all handshake bytes consumed");
			return actual;
		} finally {
			buf.release();
		}
	}

	private static void expectEncoderFailure(ServerDebugSnapshot snapshot, String name) {
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());

		try {
			try {
				DebugSnapshotPayload.STREAM_CODEC.encode(buf, new DebugSnapshotPayload(snapshot));
			} catch (EncoderException expected) {
				return;
			}
			throw new AssertionError("Expected encoder failure: " + name);
		} finally {
			buf.release();
		}
	}

	private static void check(boolean condition, String name) {
		if (!condition) {
			throw new AssertionError("Codec round-trip failed: " + name);
		}
	}

	private DebugCodecTest() {
	}
}
