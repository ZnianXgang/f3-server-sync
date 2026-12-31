package me.znianxgang.integratedserverdebuginfoport.debug;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/// Limits accepted snapshot samples per player. Unsubscribing is not a reset; only a disconnect clears a player's window.
final class DebugRequestRateLimiter {
	private final Map<UUID, Long> lastAcceptedMs = new ConcurrentHashMap<>();

	boolean tryAccept(UUID playerId, long nowMs) {
		Long previous = this.lastAcceptedMs.get(playerId);
		if (previous != null && nowMs - previous < DebugSync.SERVER_MIN_REQUEST_INTERVAL_MS) {
			return false;
		}

		this.lastAcceptedMs.put(playerId, nowMs);
		return true;
	}

	void onDisconnect(UUID playerId) {
		this.lastAcceptedMs.remove(playerId);
	}
}
