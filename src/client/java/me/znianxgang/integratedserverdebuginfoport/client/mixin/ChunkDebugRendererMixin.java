package me.znianxgang.integratedserverdebuginfoport.client.mixin;

import me.znianxgang.integratedserverdebuginfoport.client.debug.IntegratedServerDebugInfoPortChunkDebugRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.ChunkDebugRenderer;
import net.minecraft.util.debug.DebugValueAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkDebugRenderer.class)
public abstract class ChunkDebugRendererMixin {
	@Inject(method = "emitGizmos", at = @At("HEAD"), cancellable = true)
	private void integratedServerDebugInfoPort$renderChunkDebug(
			double camX,
			double camY,
			double camZ,
			DebugValueAccess debugValues,
			Frustum frustum,
			float partialTicks,
			CallbackInfo callbackInfo
	) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.getSingleplayerServer() == null && IntegratedServerDebugInfoPortChunkDebugRenderer.render(minecraft)) {
			callbackInfo.cancel();
		}
	}
}
