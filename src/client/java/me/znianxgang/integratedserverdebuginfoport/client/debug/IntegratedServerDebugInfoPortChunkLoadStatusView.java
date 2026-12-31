package me.znianxgang.integratedserverdebuginfoport.client.debug;

import java.util.List;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.progress.ChunkLoadStatusView;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/// Client-side view reconstructed from the server's ChunkStatus indices, so vanilla's renderer can draw it unchanged.
public record IntegratedServerDebugInfoPortChunkLoadStatusView(int radius, byte[] grid) implements ChunkLoadStatusView {
	@Override
	public void moveTo(ResourceKey<Level> dimension, ChunkPos center) {
		// The server already sampled around the requested center chunk.
	}

	@Override
	public ChunkStatus get(int x, int z) {
		int diameter = this.radius * 2 + 1;
		if (x < 0 || z < 0 || x >= diameter || z >= diameter) {
			return null;
		}

		int index = this.grid[x * diameter + z];
		if (index < 0) {
			return null;
		}

		List<ChunkStatus> statuses = ChunkStatus.getStatusList();
		return index < statuses.size() ? statuses.get(index) : null;
	}

	@Override
	public int radius() {
		return this.radius;
	}
}
