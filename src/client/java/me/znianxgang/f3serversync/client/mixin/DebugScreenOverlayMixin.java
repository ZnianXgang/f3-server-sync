package me.znianxgang.f3serversync.client.mixin;

import me.znianxgang.f3serversync.client.debug.F3ServerSyncDebugEntryOverrides;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(DebugScreenOverlay.class)
public abstract class DebugScreenOverlayMixin {
	@Redirect(
			method = "extractRenderState",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/core/Registry;getValue(Lnet/minecraft/resources/ResourceKey;)Ljava/lang/Object;"
			)
	)
	private Object f3ServerSync$wrapServerSyncEntry(Registry<DebugScreenEntry> registry, ResourceKey<DebugScreenEntry> id) {
		return F3ServerSyncDebugEntryOverrides.wrap(id, (DebugScreenEntry) registry.getValue(id));
	}
}
