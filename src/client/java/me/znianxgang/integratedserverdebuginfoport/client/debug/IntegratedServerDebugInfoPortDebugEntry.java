package me.znianxgang.integratedserverdebuginfoport.client.debug;

import java.util.Locale;
import java.util.Map;

import me.znianxgang.integratedserverdebuginfoport.debug.DebugTextFact;
import me.znianxgang.integratedserverdebuginfoport.debug.ServerDebugSnapshot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugEntryCategory;
import net.minecraft.client.gui.components.debug.DebugFact;
import net.minecraft.client.gui.components.debug.DebugGroups;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/// Replacement for the client-side vanilla entry on remote connections. It delegates to vanilla when no fresh snapshot is available.
public final class IntegratedServerDebugInfoPortDebugEntry implements DebugScreenEntry {
	private static final Map<Heightmap.Types, String> HEIGHTMAP_NAMES = Map.of(
			Heightmap.Types.WORLD_SURFACE_WG, "(WG) Surface",
			Heightmap.Types.WORLD_SURFACE, "Surface",
			Heightmap.Types.OCEAN_FLOOR_WG, "(WG) Ocean Floor",
			Heightmap.Types.OCEAN_FLOOR, "Ocean Floor",
			Heightmap.Types.MOTION_BLOCKING, "Motion",
			Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, "Motion (w/o Leaves)"
	);

	private final DebugScreenEntry original;
	private final IntegratedServerDebugInfoPortDebugEntryOverrides.Kind kind;
	private final int flag;

	IntegratedServerDebugInfoPortDebugEntry(DebugScreenEntry original, IntegratedServerDebugInfoPortDebugEntryOverrides.Kind kind, int flag) {
		this.original = original;
		this.kind = kind;
		this.flag = flag;
	}

	@Override
	public void display(
			DebugScreenDisplayer displayer,
			@Nullable Level serverOrClientLevel,
			@Nullable LevelChunk clientChunk,
			@Nullable LevelChunk serverChunk
	) {
		Minecraft minecraft = Minecraft.getInstance();
		ServerDebugSnapshot snapshot = IntegratedServerDebugInfoPortClientRuntime.snapshot(serverOrClientLevel);
		boolean hasSnapshot = snapshot != null && (snapshot.flags() & this.flag) != 0;

		switch (this.kind) {
			case CHUNK_SOURCE_STATS -> {
				this.original.display(displayer, serverOrClientLevel, clientChunk, serverChunk);
				if (hasSnapshot) {
					addServerChunkSource(displayer, snapshot);
				}
			}
			case POSITION -> {
				this.original.display(displayer, serverOrClientLevel, clientChunk, serverChunk);
				if (hasSnapshot && snapshot.forcedChunks() > 0) {
					displayer.addFactToGroup(DebugGroups.POSITION, "Forced Chunks", fact -> fact.value(snapshot.forcedChunks()));
				}
			}
			case TPS -> {
				if (hasSnapshot) {
					displayTps(displayer, minecraft, snapshot);
				} else if (canDisplayOriginalTps(minecraft, serverOrClientLevel)) {
					this.original.display(displayer, serverOrClientLevel, clientChunk, serverChunk);
				}
			}
			default -> {
				if (!hasSnapshot) {
					this.original.display(displayer, serverOrClientLevel, clientChunk, serverChunk);
					return;
				}

				displayWithSnapshot(displayer, minecraft, snapshot, clientChunk);
			}
		}
	}

	private void displayWithSnapshot(
			DebugScreenDisplayer displayer,
			Minecraft minecraft,
			ServerDebugSnapshot snapshot,
			@Nullable LevelChunk clientChunk
	) {
		switch (this.kind) {
			case GENERATION -> {
				for (DebugTextFact fact : snapshot.generationFacts()) {
					displayer.addFactToGroup(
							DebugGroups.CHUNK_GENERATION,
							fact.name(),
							value -> value.value(fact.value())
					);
				}
			}
			case LOAD_STATUS -> {
				int radius = snapshot.loadStatusRadius();
				byte[] grid = snapshot.loadStatus();
				int diameter = radius * 2 + 1;
				if (radius <= 0 || radius > 256 || grid.length != diameter * diameter) {
					this.original.display(displayer, minecraft.level, clientChunk, null);
					return;
				}

				displayer.addToGroup(
						DebugGroups.CHUNK_GENERATION,
						new IntegratedServerDebugInfoPortChunkLoadStatusRenderer(new IntegratedServerDebugInfoPortChunkLoadStatusView(radius, grid))
				);
			}
			case SPAWN_COUNTS -> {
				if (!snapshot.spawnCountsPresent()) {
					return;
				}

				MobCategory[] categories = MobCategory.values();
				int[] counts = snapshot.mobCategoryCounts();
				if (counts.length != categories.length) {
					this.original.display(displayer, minecraft.level, clientChunk, null);
					return;
				}

				displayer.addFactToGroup(DebugGroups.SPAWN_COUNTS, "Chunks", fact -> fact.value(snapshot.spawnableChunks()));
				for (int i = 0; i < categories.length; i++) {
					int count = counts[i];
					displayer.addFactToGroup(
							DebugGroups.SPAWN_COUNTS,
							categories[i].getDebugName(),
							fact -> fact.value(count)
					);
				}
			}
			case LOCAL_DIFFICULTY -> {
				if (!snapshot.localDifficultyPresent()) {
					return;
				}

				displayer.addFactToGroup(
						DebugGroups.MISC,
						"Local Difficulty",
						fact -> fact.formattedValue("%.2f", snapshot.effectiveDifficulty())
								.text(" // ")
								.formattedValue("%.2f", snapshot.specialMultiplier())
				);
			}
			case HEIGHTMAP -> displayHeightmap(displayer, minecraft, snapshot, clientChunk);
			default -> throw new IllegalStateException("Unexpected debug info port entry kind: " + this.kind);
		}
	}

	private void displayHeightmap(
			DebugScreenDisplayer displayer,
			Minecraft minecraft,
			ServerDebugSnapshot snapshot,
			@Nullable LevelChunk clientChunk
	) {
		int[] serverHeights = snapshot.serverHeightmaps();
		BlockPos samplePos = snapshot.cameraPos();
		LevelChunk sampledClientChunk = clientChunkAt(minecraft, samplePos);
		if (!snapshot.serverChunkAvailable()
				|| sampledClientChunk == null
				|| serverHeights.length != Heightmap.Types.values().length) {
			this.original.display(displayer, minecraft.level, clientChunk, null);
			return;
		}

		for (Heightmap.Types type : Heightmap.Types.values()) {
			int clientHeight = sampledClientChunk.getHeight(type, samplePos.getX(), samplePos.getZ());
			int serverHeight = serverHeights[type.ordinal()];
			boolean verbose = type.sendToClient() && clientHeight != serverHeight;
			displayer.addFactToGroup(DebugGroups.HEIGHTMAP, HEIGHTMAP_NAMES.get(type), fact -> {
				if (verbose) {
					fact.value(clientHeight).text(" (client), ").value(serverHeight).text(" (server)");
				} else if (type.sendToClient()) {
					fact.value(clientHeight);
				} else {
					fact.value(serverHeight);
				}
			});
		}
	}

	private static @Nullable LevelChunk clientChunkAt(Minecraft minecraft, BlockPos pos) {
		if (minecraft.level == null) {
			return null;
		}

		return minecraft.level.getChunkSource().getChunk(pos.getX() >> 4, pos.getZ() >> 4, false);
	}

	private static void addServerChunkSource(DebugScreenDisplayer displayer, ServerDebugSnapshot snapshot) {
		displayer.addFactToGroup(
				DebugGroups.PERFORMANCE_IMPACTORS,
				"Server Chunks",
				fact -> fact.value(snapshot.serverChunks()).value(" loaded")
		);
		displayer.addFactToGroup(
				DebugGroups.PERFORMANCE_IMPACTORS,
				"Server Entities",
				fact -> fact.value(snapshot.serverEntities())
		);
	}

	/// Vanilla's multiplayer TPS entry dereferences serverBrand. During login, the new level can exist before the brand packet
	/// arrives, so keep the fallback hidden until the brand is available.
	private static boolean canDisplayOriginalTps(Minecraft minecraft, @Nullable Level level) {
		if (level == null) {
			return false;
		}

		ClientPacketListener listener = minecraft.getConnection();
		if (listener == null) {
			return false;
		}

		return minecraft.getSingleplayerServer() != null || listener.serverBrand() != null;
	}

	private static void displayTps(DebugScreenDisplayer displayer, Minecraft minecraft, ServerDebugSnapshot snapshot) {
		ClientPacketListener listener = minecraft.getConnection();
		if (listener == null) {
			return;
		}

		String serverBrand = listener.serverBrand();
		if (!snapshot.integrated() && serverBrand == null) {
			return;
		}

		Connection connection = listener.getConnection();
		float averageSentPackets = connection.getAverageSentPackets();
		float averageReceivedPackets = connection.getAverageReceivedPackets();
		displayer.addFactToGroup(DebugGroups.MISC, "Server", fact -> {
			String runStatus = "";
			if (snapshot.steppingForward()) {
				runStatus = "frozen - stepping";
			} else if (snapshot.frozen()) {
				runStatus = "frozen";
			}

			if (snapshot.sprinting()) {
				runStatus = "sprinting";
			}

			String target = snapshot.sprinting() ? "-" : String.format(Locale.ROOT, "%.1f", snapshot.targetTickMs());
			if (snapshot.integrated()) {
				fact.value("Integrated");
			} else {
				fact.text("\"").value(serverBrand).text("\"");
			}
			fact.text(" @ ")
					.formattedValue("%.1f", snapshot.smoothedTickMs())
					.text("/")
					.value(target)
					.text(" ms");
			if (!runStatus.isEmpty()) {
				fact.text(" (").value(runStatus).text(")");
			}
		});
		displayer.addFactToGroup(
				DebugGroups.MISC,
				"Packets",
				fact -> fact.formattedValue("%.0f", averageSentPackets)
						.text(" tx, ")
						.formattedValue("%.0f", averageReceivedPackets)
						.text(" rx")
		);
	}

	@Override
	public boolean isAllowed(boolean reducedDebugInfo) {
		return this.original.isAllowed(reducedDebugInfo);
	}

	@Override
	public DebugEntryCategory category() {
		return this.original.category();
	}
}
