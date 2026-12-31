package me.znianxgang.integratedserverdebuginfoport.debug;

import java.util.UUID;

/// Plain-main checks for protocol-adjacent logic; run with `gradlew logicTest` (also part of `check`).
public final class DebugLogicTest {
	public static void main(String[] args) {
		testRateLimiterIsNotResetByUnsubscribe();
		testTruncation();
		System.out.println("DebugLogicTest passed");
	}

	private static void testRateLimiterIsNotResetByUnsubscribe() {
		DebugRequestRateLimiter limiter = new DebugRequestRateLimiter();
		UUID player = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID other = UUID.fromString("00000000-0000-0000-0000-000000000002");

		check(limiter.tryAccept(player, 1_000L), "first request");
		// Unsubscribing does not call onDisconnect, so the player's window must remain intact.
		check(!limiter.tryAccept(player, 1_020L), "unsubscribe must not reset the window");
		check(!limiter.tryAccept(player, 1_049L), "request just inside the window");
		check(limiter.tryAccept(player, 1_050L), "request at the window boundary");
		check(!limiter.tryAccept(player, 1_060L), "next window starts after the accepted request");
		check(limiter.tryAccept(other, 1_060L), "players have independent windows");

		limiter.onDisconnect(player);
		check(limiter.tryAccept(player, 1_060L), "disconnect clears the window");
	}

	private static void testTruncation() {
		check(DebugSync.truncate("short", 10).equals("short"), "no truncation needed");
		check(DebugSync.truncate("a\uD83D\uDE00b", 2).equals("a"), "surrogate pair must not be split");
		check(DebugSync.truncate(null, 10).isEmpty(), "null is encoded as empty text");
	}

	private static void check(boolean condition, String name) {
		if (!condition) {
			throw new AssertionError("Debug logic check failed: " + name);
		}
	}

	private DebugLogicTest() {
	}
}
