package me.znianxgang.integratedserverdebuginfoport.debug;

/// One key/value line produced by a server-side debug provider.
public record DebugTextFact(String name, String value) {
}
