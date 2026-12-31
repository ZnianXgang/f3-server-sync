package me.znianxgang.f3serversync;

import net.fabricmc.api.ModInitializer;

import me.znianxgang.f3serversync.debug.DebugPayloads;
import me.znianxgang.f3serversync.debug.F3ServerSyncServer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class F3ServerSync implements ModInitializer {
	public static final String MOD_ID = "f3-server-sync";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		DebugPayloads.register();
		F3ServerSyncServer.init();
		LOGGER.info("F3 Server Sync initialized");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
