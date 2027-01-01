package me.znianxgang.f3serversync.debug;

/// Shared constants for the debug snapshot protocol.
public final class DebugSync {
	public static final int PROTOCOL_VERSION = 2;

	public static final int FLAG_GENERATION = 1;
	public static final int FLAG_LOAD_STATUS = 1 << 1;
	public static final int FLAG_SPAWN_COUNTS = 1 << 2;
	public static final int FLAG_LOCAL_DIFFICULTY = 1 << 3;
	public static final int FLAG_CHUNK_SOURCE = 1 << 4;
	public static final int FLAG_TPS = 1 << 5;
	public static final int FLAG_POSITION = 1 << 6;
	public static final int FLAG_HEIGHTMAP = 1 << 7;
	public static final int FLAG_CHUNK_DEBUG_RENDERER = 1 << 8;
	public static final int ALL_FLAGS = FLAG_GENERATION
			| FLAG_LOAD_STATUS
			| FLAG_SPAWN_COUNTS
			| FLAG_LOCAL_DIFFICULTY
			| FLAG_CHUNK_SOURCE
			| FLAG_TPS
			| FLAG_POSITION
			| FLAG_HEIGHTMAP
			| FLAG_CHUNK_DEBUG_RENDERER;

	/// Unchanged F3 views refresh every 4 ticks; changed views request immediately, subject to the server limit.
	public static final int REQUEST_INTERVAL_TICKS = 4;
	/// While F3 is closed, keep overlay entries subscribed at a lower rate so opening F3 starts with a fresh snapshot.
	public static final int PREFETCH_INTERVAL_TICKS = 20;
	public static final long SNAPSHOT_MAX_AGE_MS = 5_000L;
	public static final long SERVER_MIN_REQUEST_INTERVAL_MS = 50L;
	public static final long HANDSHAKE_TIMEOUT_MS = 5_000L;

	public static final int LOAD_STATUS_EXTRA_RADIUS = 16;
	public static final int CHUNK_DEBUG_RADIUS = 12;
	public static final int CHUNK_DEBUG_SIDE = CHUNK_DEBUG_RADIUS * 2 + 1;
	public static final int CHUNK_DEBUG_COUNT = CHUNK_DEBUG_SIDE * CHUNK_DEBUG_SIDE;
	public static final int MAX_DEBUG_FACTS = 64;
	public static final int MAX_DEBUG_FACT_NAME_CHARS = 256;
	public static final int MAX_DEBUG_FACT_VALUE_CHARS = 4096;
	public static final int MAX_SERVER_ENTITIES_CHARS = 1024;
	public static final int MAX_CHUNK_DEBUG_CHARS = 1024;
	public static final int MAX_LOAD_STATUS_RADIUS = 256;
	public static final int MAX_MOB_CATEGORY_COUNTS = 32;
	public static final int MAX_HEIGHTMAP_COUNTS = 16;
	public static final int MAX_WORLD_COORDINATE = 30_000_000;

	/// Truncates to the UTF-16 length counted by FriendlyByteBuf.writeUtf. If the cut lands inside a surrogate pair,
	/// the pair is dropped instead of leaving an unpaired surrogate.
	public static String truncate(String value, int maxChars) {
		if (value == null || value.length() <= maxChars) {
			return value == null ? "" : value;
		}

		int end = maxChars;
		if (end > 0 && Character.isHighSurrogate(value.charAt(end - 1))) {
			end--;
		}
		return value.substring(0, end);
	}

	private DebugSync() {
	}
}
