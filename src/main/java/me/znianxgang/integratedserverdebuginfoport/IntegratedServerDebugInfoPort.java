package me.znianxgang.integratedserverdebuginfoport;

import net.fabricmc.api.ModInitializer;

import me.znianxgang.integratedserverdebuginfoport.debug.DebugPayloads;
import me.znianxgang.integratedserverdebuginfoport.debug.IntegratedServerDebugInfoPortServer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class IntegratedServerDebugInfoPort implements ModInitializer {
	public static final String MOD_ID = "integrated-server-debug-info-port";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		DebugPayloads.register();
		IntegratedServerDebugInfoPortServer.init();
		LOGGER.info("Integrated Server Debug Info Port sharing initialized");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
