package me.znianxgang.integratedserverdebuginfoport.debug;

import java.util.List;
import java.util.Objects;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

/// All data needed to recreate the supported integrated-server-only F3 fields for one camera position.
public record ServerDebugSnapshot(
		Identifier dimension,
		BlockPos cameraPos,
		long centerChunk,
		int flags,
		boolean integrated,
		boolean frozen,
		boolean steppingForward,
		boolean sprinting,
		float smoothedTickMs,
		float targetTickMs,
		List<DebugTextFact> generationFacts,
		int loadStatusRadius,
		byte[] loadStatus,
		boolean spawnCountsPresent,
		int spawnableChunks,
		int[] mobCategoryCounts,
		boolean localDifficultyPresent,
		float effectiveDifficulty,
		float specialMultiplier,
		int serverChunks,
		String serverEntities,
		int forcedChunks,
		boolean serverChunkAvailable,
		int[] serverHeightmaps,
		List<String> chunkDebug
) {
	public ServerDebugSnapshot {
		Objects.requireNonNull(dimension, "dimension");
		Objects.requireNonNull(cameraPos, "cameraPos");
		Objects.requireNonNull(serverEntities, "serverEntities");
		generationFacts = List.copyOf(generationFacts);
		loadStatus = loadStatus.clone();
		mobCategoryCounts = mobCategoryCounts.clone();
		serverHeightmaps = serverHeightmaps.clone();
		chunkDebug = List.copyOf(chunkDebug);
	}

	@Override
	public byte[] loadStatus() {
		return this.loadStatus.clone();
	}

	@Override
	public int[] mobCategoryCounts() {
		return this.mobCategoryCounts.clone();
	}

	@Override
	public int[] serverHeightmaps() {
		return this.serverHeightmaps.clone();
	}
}
