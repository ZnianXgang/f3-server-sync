package me.znianxgang.integratedserverdebuginfoport.client;

import me.znianxgang.integratedserverdebuginfoport.client.debug.IntegratedServerDebugInfoPortClientRuntime;
import net.fabricmc.api.ClientModInitializer;

public class IntegratedServerDebugInfoPortClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		IntegratedServerDebugInfoPortClientRuntime.init();
	}
}
