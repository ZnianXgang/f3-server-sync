package me.znianxgang.integratedserverdebuginfoport.debug;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerTickRateManager;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.ChunkLoadStatusView;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/// Runs on the logical server thread. It mirrors the calculations used by the integrated-server branches of the vanilla F3 entries.
public final class ServerDebugSampler {
	public static ServerDebugSnapshot sample(
			MinecraftServer server,
			ServerLevel level,
			BlockPos cameraPos,
			long centerChunk,
			int flags
	) {
		ServerChunkCache chunkSource = level.getChunkSource();
		LevelChunk serverChunk = chunkSource.getChunkNow(cameraPos.getX() >> 4, cameraPos.getZ() >> 4);

		boolean integrated = !server.isDedicatedServer();
		boolean frozen = false;
		boolean steppingForward = false;
		boolean sprinting = false;
		float smoothedTickMs = 0.0F;
		float targetTickMs = 0.0F;

		if ((flags & DebugSync.FLAG_TPS) != 0) {
			ServerTickRateManager tickRate = server.tickRateManager();
			frozen = tickRate.isFrozen();
			steppingForward = tickRate.isSteppingForward();
			sprinting = tickRate.isSprinting();
			smoothedTickMs = server.getCurrentSmoothedTickTime();
			targetTickMs = tickRate.millisecondsPerTick();
		}

		List<DebugTextFact> generationFacts = new ArrayList<>();
		if ((flags & DebugSync.FLAG_GENERATION) != 0) {
			BiConsumer<String, String> collector = (name, value) -> {
				if (generationFacts.size() < DebugSync.MAX_DEBUG_FACTS) {
					generationFacts.add(new DebugTextFact(
							DebugSync.truncate(name, DebugSync.MAX_DEBUG_FACT_NAME_CHARS),
							DebugSync.truncate(value, DebugSync.MAX_DEBUG_FACT_VALUE_CHARS)
					));
				}
			};
			SamplerContext samplerContext = SamplerContext.builder().enableCaches().build();
			RandomState randomState = chunkSource.randomState();
			chunkSource.getGenerator().addDebugScreenInfo(collector, randomState, cameraPos, samplerContext);
			Climate.Sampler climateSampler = randomState.createClimateSampler(samplerContext);
			chunkSource.getGenerator().getBiomeSource().addDebugInfo(collector, cameraPos, climateSampler);
			if (serverChunk != null && serverChunk.isOldNoiseGeneration()) {
				collector.accept("Blending", "Old");
			}
		}

		int loadStatusRadius = 0;
		byte[] loadStatus = new byte[0];
		if ((flags & DebugSync.FLAG_LOAD_STATUS) != 0) {
			ChunkLoadStatusView view = server.createChunkLoadStatusView(
					DebugSync.LOAD_STATUS_EXTRA_RADIUS + ChunkLevel.RADIUS_AROUND_FULL_CHUNK
			);
			view.moveTo(level.dimension(), ChunkPos.unpack(centerChunk));
			loadStatusRadius = view.radius();
			int diameter = loadStatusRadius * 2 + 1;
			loadStatus = new byte[diameter * diameter];
			for (int x = 0; x < diameter; x++) {
				for (int z = 0; z < diameter; z++) {
					ChunkStatus status = view.get(x, z);
					loadStatus[x * diameter + z] = (byte) (status == null ? -1 : status.getIndex());
				}
			}
		}

		boolean spawnCountsPresent = false;
		int spawnableChunks = 0;
		int[] mobCategoryCounts = new int[0];
		if ((flags & DebugSync.FLAG_SPAWN_COUNTS) != 0) {
			NaturalSpawner.SpawnState spawnState = chunkSource.getLastSpawnState();
			if (spawnState != null) {
				spawnCountsPresent = true;
				spawnableChunks = spawnState.getSpawnableChunkCount();
				MobCategory[] categories = MobCategory.values();
				Object2IntMap<MobCategory> counts = spawnState.getMobCategoryCounts();
				mobCategoryCounts = new int[categories.length];
				for (int i = 0; i < categories.length; i++) {
					mobCategoryCounts[i] = counts.getInt(categories[i]);
				}
			}
		}

		boolean localDifficultyPresent = false;
		float effectiveDifficulty = 0.0F;
		float specialMultiplier = 0.0F;
		if ((flags & DebugSync.FLAG_LOCAL_DIFFICULTY) != 0
				&& serverChunk != null
				&& level.isInsideBuildHeight(cameraPos.getY())) {
			DifficultyInstance difficulty = new DifficultyInstance(
					level.getDifficulty(),
					level.getOverworldClockTime(),
					serverChunk.getInhabitedTime(),
					level.getMoonBrightness(cameraPos)
			);
			localDifficultyPresent = true;
			effectiveDifficulty = difficulty.getEffectiveDifficulty();
			specialMultiplier = difficulty.getSpecialMultiplier();
		}

		int serverChunks = 0;
		String serverEntities = "";
		if ((flags & DebugSync.FLAG_CHUNK_SOURCE) != 0) {
			serverChunks = chunkSource.getLoadedChunksCount();
			serverEntities = DebugSync.truncate(
					level.getEntityManager().gatherStats(),
					DebugSync.MAX_SERVER_ENTITIES_CHARS
			);
		}

		int forcedChunks = 0;
		if ((flags & DebugSync.FLAG_POSITION) != 0) {
			forcedChunks = level.getForceLoadedChunks().size();
		}

		boolean serverChunkAvailable = false;
		int[] serverHeightmaps = new int[0];
		if ((flags & DebugSync.FLAG_HEIGHTMAP) != 0 && serverChunk != null) {
			serverChunkAvailable = true;
			Heightmap.Types[] types = Heightmap.Types.values();
			serverHeightmaps = new int[types.length];
			for (Heightmap.Types type : types) {
				serverHeightmaps[type.ordinal()] = serverChunk.getHeight(type, cameraPos.getX(), cameraPos.getZ());
			}
		}

		List<String> chunkDebug = new ArrayList<>();
		if ((flags & DebugSync.FLAG_CHUNK_DEBUG_RENDERER) != 0) {
			int centerX = cameraPos.getX() >> 4;
			int centerZ = cameraPos.getZ() >> 4;
			for (int x = -DebugSync.CHUNK_DEBUG_RADIUS; x <= DebugSync.CHUNK_DEBUG_RADIUS; x++) {
				for (int z = -DebugSync.CHUNK_DEBUG_RADIUS; z <= DebugSync.CHUNK_DEBUG_RADIUS; z++) {
					chunkDebug.add(DebugSync.truncate(
							chunkSource.getChunkDebugData(new ChunkPos(centerX + x, centerZ + z)),
							DebugSync.MAX_CHUNK_DEBUG_CHARS
					));
				}
			}
		}

		return new ServerDebugSnapshot(
				level.dimension().identifier(),
				cameraPos.immutable(),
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
		);
	}

	private ServerDebugSampler() {
	}
}
