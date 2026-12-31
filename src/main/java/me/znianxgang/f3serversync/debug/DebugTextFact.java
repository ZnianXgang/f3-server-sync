package me.znianxgang.f3serversync.debug;

/// One key/value line produced by a server-side debug provider.
public record DebugTextFact(String name, String value) {
}
