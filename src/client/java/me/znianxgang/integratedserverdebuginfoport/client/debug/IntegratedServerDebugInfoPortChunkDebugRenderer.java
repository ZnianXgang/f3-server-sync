package me.znianxgang.integratedserverdebuginfoport.client.debug;

import java.util.List;

import me.znianxgang.integratedserverdebuginfoport.debug.DebugSync;
import me.znianxgang.integratedserverdebuginfoport.debug.ServerDebugSnapshot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.core.SectionPos;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/// Reimplements vanilla's visualize_chunks_on_server overlay from server-sent chunk status strings.
public final class IntegratedServerDebugInfoPortChunkDebugRenderer {
	public static boolean render(Minecraft minecraft) {
		if (minecraft.level == null || minecraft.getSingleplayerServer() != null) {
			return false;
		}

		ServerDebugSnapshot snapshot = IntegratedServerDebugInfoPortClientRuntime.snapshot(minecraft.level);
		if (snapshot == null || (snapshot.flags() & DebugSync.FLAG_CHUNK_DEBUG_RENDERER) == 0) {
			return false;
		}

		List<String> serverData = snapshot.chunkDebug();
		if (serverData.size() != DebugSync.CHUNK_DEBUG_COUNT) {
			return false;
		}

		int side = DebugSync.CHUNK_DEBUG_SIDE;
		int radius = DebugSync.CHUNK_DEBUG_RADIUS;
		int centerX = snapshot.cameraPos().getX() >> 4;
		int centerZ = snapshot.cameraPos().getZ() >> 4;
		ClientChunkCache clientChunks = minecraft.level.getChunkSource();
		double y = minecraft.gameRenderer.mainCamera().position().y * 0.85;

		for (int xIndex = 0; xIndex < side; xIndex++) {
			int chunkX = centerX - radius + xIndex;
			for (int zIndex = 0; zIndex < side; zIndex++) {
				int chunkZ = centerZ - radius + zIndex;
				ChunkPos pos = new ChunkPos(chunkX, chunkZ);
				LevelChunk clientChunk = clientChunks.getChunk(chunkX, chunkZ, false);
				String value;
				if (clientChunk == null) {
					value = "Client: 0n/a\n";
				} else if (clientChunk.isEmpty()) {
					value = "Client:  E\n";
				} else {
					value = "Client: \n";
				}

				value = value + "Server: " + serverData.get(xIndex * side + zIndex);
				int yOffset = 0;
				for (String part : value.split("\n")) {
					Gizmos.billboardText(
							part,
							new Vec3(
									SectionPos.sectionToBlockCoord(pos.x(), 8),
									y + yOffset,
									SectionPos.sectionToBlockCoord(pos.z(), 8)
							),
							TextGizmo.Style.whiteAndCentered().withScale(2.4F)
					).setAlwaysOnTop();
					yOffset -= 2;
				}
			}
		}

		return true;
	}

	private IntegratedServerDebugInfoPortChunkDebugRenderer() {
	}
}
