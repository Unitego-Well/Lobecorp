package org.unitego.lobecorp.client.particle.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.unitego.seedoflight.client.visual.text.GlyphFrame;

/// 内容以自身中心为原点，尺寸使用 GUI 像素；位置、动画与生命周期由屏幕粒子管理。
public interface IScreenParticleContent {

	float width();

	float height();

	void extract(GuiGraphicsExtractor graphics, float opacity);

	default void extract(GuiGraphicsExtractor graphics, float opacity, float highlight) {
		extract(graphics, opacity);
	}

	default void extract(GuiGraphicsExtractor graphics, GlyphFrame frame) { extract(graphics, frame.opacity(), frame.highlight()); }
}
