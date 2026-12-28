package org.unitego.lobecorp.client.hud.widget;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.hud.BasicHudRenderer;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;

/// 皮肤脸部与外层独立居中
@NullMarked
public class PlayerAvatar extends BasicHudRenderer {
	private static final RenderPipeline GRAYSCALE = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
			.withLocation(Lobecorp.id("pipeline/avatar_grayscale"))
			.withFragmentShader(Identifier.fromNamespaceAndPath("seed_of_light", "core/avatar_grayscale")).build();
	private final float hatScale;
	private @Nullable LocalPlayer player;

	public PlayerAvatar(int headSize, float hatScale) {
		setSize(headSize * hatScale, headSize * hatScale);
		this.hatScale = hatScale;
	}

	/// 先画框，再画基础脸与外层；皮肤为动态原始纹理，按 64×64 皮肤 UV 采样。
	public void render(GuiGraphicsExtractor graphics, float x, float y, @Nullable LocalPlayer player) {
		setPlayer(player);
		super.render(graphics, x, y);
	}

	public void setPlayer(@Nullable LocalPlayer player) {
		this.player = player;
	}

	@Override
	protected void renderContent(GuiGraphicsExtractor graphics, float x, float y, float width, float height) {
		if (player == null) {
			return;
		}

		var skin = player.getSkin().body().texturePath();
		float hatSize = getWidth();
		float faceSize = hatSize / hatScale;
		float faceInset = (hatSize - faceSize) / 2F;
		float maximum = LcDamageUtil.getMaxTheSoul(player);
		float ratio = maximum > 0 ? Math.clamp(LcDamageUtil.getTheSoul(player) / maximum, 0, 1) : 0;
		float cutoff = y + hatSize * (1 - ratio);
		drawLayer(graphics, skin, x + faceInset, y + faceInset, faceSize, 8, cutoff);
		drawLayer(graphics, skin, x, y, hatSize, 40, cutoff);
	}

	/// 两层皮肤使用同一空间边界，帽层透明像素保持原透明度。
	private static void drawLayer(GuiGraphicsExtractor graphics, Identifier skin, float x, float y,
	                              float size, int u, float cutoff) {
		float gray = Math.clamp(cutoff - y, 0, size);
		int boundary = Math.round(y + gray);
		if (gray > 0) {
			graphics.enableScissor((int) Math.floor(x), (int) Math.floor(y), (int) Math.ceil(x + size), boundary);
			graphics.lobecorp$blit(GRAYSCALE, skin, x, y, u, 8, size, size, 8, 8, 64, 64);
			graphics.disableScissor();
		}

		if (gray < size) {
			graphics.enableScissor((int) Math.floor(x), boundary, (int) Math.ceil(x + size), (int) Math.ceil(y + size));
			graphics.lobecorp$blit(RenderPipelines.GUI_TEXTURED, skin, x, y, u, 8, size, size, 8, 8, 64, 64);
			graphics.disableScissor();
		}
	}
}
