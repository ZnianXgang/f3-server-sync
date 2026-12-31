package me.znianxgang.integratedserverdebuginfoport.client.debug;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.debug.DebugColumn;
import net.minecraft.client.gui.components.debug.DebugCustomRenderer;
import net.minecraft.client.gui.screens.LevelLoadingScreen;

/// Uses the vanilla chunk-load map renderer with a network-reconstructed view.
public record IntegratedServerDebugInfoPortChunkLoadStatusRenderer(IntegratedServerDebugInfoPortChunkLoadStatusView view) implements DebugCustomRenderer {
	@Override
	public void extract(GuiGraphicsExtractor graphics, int left, int top, DebugColumn.Side side) {
		int size = this.height();
		LevelLoadingScreen.extractChunksForRendering(graphics, left + size / 2, top + size / 2, 3, 2, this.view, true);
	}

	@Override
	public int height() {
		int diameter = this.view.radius() * 2 + 1;
		return diameter * 5 - 1;
	}

	@Override
	public int width(int groupWidth) {
		return this.height();
	}
}
