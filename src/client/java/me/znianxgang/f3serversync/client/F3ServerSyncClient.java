package me.znianxgang.f3serversync.client;

import me.znianxgang.f3serversync.client.debug.F3ServerSyncClientRuntime;
import net.fabricmc.api.ClientModInitializer;

public class F3ServerSyncClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		F3ServerSyncClientRuntime.init();
	}
}
