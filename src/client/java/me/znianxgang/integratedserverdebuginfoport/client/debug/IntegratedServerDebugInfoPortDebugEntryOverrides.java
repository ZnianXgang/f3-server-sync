package me.znianxgang.integratedserverdebuginfoport.client.debug;

import java.util.Map;

import me.znianxgang.integratedserverdebuginfoport.debug.DebugSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.resources.ResourceKey;

/// Chooses the snapshot-aware replacement for the vanilla entries that have integrated-server-only fields.
public final class IntegratedServerDebugInfoPortDebugEntryOverrides {
	private static final Map<ResourceKey<DebugScreenEntry>, Kind> OVERRIDES = Map.of(
			DebugScreenEntries.CHUNK_GENERATION_STATS, Kind.GENERATION,
			DebugScreenEntries.CHUNK_LOAD_STATUS, Kind.LOAD_STATUS,
			DebugScreenEntries.ENTITY_SPAWN_COUNTS, Kind.SPAWN_COUNTS,
			DebugScreenEntries.LOCAL_DIFFICULTY, Kind.LOCAL_DIFFICULTY,
			DebugScreenEntries.CHUNK_SOURCE_STATS, Kind.CHUNK_SOURCE_STATS,
			DebugScreenEntries.TPS, Kind.TPS,
			DebugScreenEntries.PLAYER_POSITION, Kind.POSITION,
			DebugScreenEntries.HEIGHTMAP, Kind.HEIGHTMAP
	);

	public static DebugScreenEntry wrap(ResourceKey<DebugScreenEntry> id, DebugScreenEntry original) {
		Kind kind = OVERRIDES.get(id);
		Minecraft minecraft = Minecraft.getInstance();
		if (kind == null || original == null || minecraft == null || minecraft.getSingleplayerServer() != null) {
			return original;
		}

		return new IntegratedServerDebugInfoPortDebugEntry(original, kind, kind.flag);
	}

	enum Kind {
		GENERATION(DebugSync.FLAG_GENERATION),
		LOAD_STATUS(DebugSync.FLAG_LOAD_STATUS),
		SPAWN_COUNTS(DebugSync.FLAG_SPAWN_COUNTS),
		LOCAL_DIFFICULTY(DebugSync.FLAG_LOCAL_DIFFICULTY),
		CHUNK_SOURCE_STATS(DebugSync.FLAG_CHUNK_SOURCE),
		TPS(DebugSync.FLAG_TPS),
		POSITION(DebugSync.FLAG_POSITION),
		HEIGHTMAP(DebugSync.FLAG_HEIGHTMAP);

		final int flag;

		Kind(int flag) {
			this.flag = flag;
		}
	}

	private IntegratedServerDebugInfoPortDebugEntryOverrides() {
	}
}
