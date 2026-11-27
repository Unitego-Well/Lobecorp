package org.unitego.lobecorp.client.conductor.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import org.unitego.lobecorp.client.conductor.hud.ConductorHudTheme.Palette;

/// 084 工业档案风格融合 Obsidian Blueprint / Atelier Stone Ore UI 的共享绘制原语。
public final class ConductorHudStyle {
	private static final int CORNER_LEN = 5;
	private static final int HAZARD_STEP = 6;
	private static final int SHADOW_ALPHA = 0x4A000000;
	private static final int SLOT_TOP_SHADOW = 0x52000000;
	private static final int SLOT_LEFT_SHADOW = 0x29000000;
	private static final int METER_TICK_SHADOW = 0x59000000;
	private static final int UNFOCUSED_PANEL_ALPHA = 0x9E;
	private static final int FOCUSED_PANEL_ALPHA = 0xF2;
	private static final int UNFOCUSED_BORDER_ALPHA = 0xB8;
	private static final int BUTTON_TEXT_PRESS_OFFSET = 1;

	private ConductorHudStyle() {
	}

	public static int withAlpha(int argb, int alpha) {
		return (argb & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
	}

	public static void dockPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
	                             Palette palette, boolean accentCorners) {
		dockPanel(graphics, x, y, width, height, palette, accentCorners, true);
	}

	public static void dockPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
	                             Palette palette, boolean accentCorners, boolean focused) {
		if (width <= 0 || height <= 0) {
			return;
		}

		int panelAlpha = focused ? FOCUSED_PANEL_ALPHA : UNFOCUSED_PANEL_ALPHA;
		int borderColor = focused ? palette.outerInk : withAlpha(palette.outerInk, UNFOCUSED_BORDER_ALPHA);
		graphics.fill(x + 1, y + height, x + width + 1, y + height + 2, focused ? SHADOW_ALPHA : 0x26000000);
		graphics.fill(x, y, x + width, y + height, withAlpha(palette.dockPanel, panelAlpha));
		graphics.outline(x, y, width, height, borderColor);
		if (width > 2 && height > 2 && focused) {
			graphics.fill(x + 1, y + 1, x + width - 1, y + 2, palette.rimTop);
		}

		if (accentCorners) {
			cornerBrackets(graphics, x, y, width, height, CORNER_LEN,
					focused ? palette.gold : withAlpha(palette.gold, UNFOCUSED_BORDER_ALPHA));
		}
	}

	public static void card(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
	                        Palette palette, boolean selected, boolean hovered) {
		if (width <= 0 || height <= 0) {
			return;
		}

		int fill = selected ? palette.selectedBg : hovered ? palette.cardHover : palette.cardRaised;
		int border = selected ? palette.gold : hovered ? palette.edgeInk : palette.outerInk;
		graphics.fill(x, y, x + width, y + height, fill);
		graphics.outline(x, y, width, height, border);
		if (width > 2 && height > 2 && !selected) {
			graphics.fill(x + 1, y + 1, x + width - 1, y + 2, palette.rimTop);
		}
	}

	public static void cornerBrackets(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
	                                  int length, int color) {
		int arm = Math.min(length, Math.min(width / 2, height / 2));

		if (arm <= 0) {
			return;
		}

		graphics.fill(x, y, x + arm, y + 1, color);
		graphics.fill(x, y, x + 1, y + arm, color);
		graphics.fill(x + width - arm, y + height - 1, x + width, y + height, color);
		graphics.fill(x + width - 1, y + height - arm, x + width, y + height, color);
	}

	public static void hazardHeader(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
	                                Palette palette, boolean danger) {
		hazardHeader(graphics, x, y, width, height, palette, danger, true);
	}

	public static void hazardHeader(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
	                                Palette palette, boolean danger, boolean focused) {
		if (width <= 2 || height <= 2) {
			return;
		}

		graphics.fill(x + 1, y + 1, x + width - 1, y + height,
				withAlpha(palette.cardRaised, focused ? FOCUSED_PANEL_ALPHA : UNFOCUSED_PANEL_ALPHA));
		int stripe = danger ? palette.hazardRed : palette.hazardStripe;
		int innerLeft = x + 1;
		int innerRight = x + width - 1;
		int innerTop = y + 1;
		int innerBottom = y + height;

		for (int offset = -height; offset < width; offset += HAZARD_STEP) {
			for (int row = 0; row < height - 1; row++) {
				int px = innerLeft + offset + row;
				int endX = Math.min(innerRight, px + 2);
				int startX = Math.max(innerLeft, px);

				if (startX < endX) {
					graphics.fill(startX, innerTop + row, endX, innerTop + row + 1, stripe);
				}
			}
		}

		graphics.fill(x + 1, innerBottom - 1, x + width - 1, innerBottom, palette.divider);
	}

	public static void slotCavity(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
	                              Palette palette, boolean active, boolean hovered) {
		if (width <= 0 || height <= 0) {
			return;
		}

		int fill = active ? palette.selectedBg : hovered ? palette.cardHover : palette.slotCavity;
		int border = active ? palette.gold : hovered ? palette.edgeInk : palette.outerInk;
		graphics.fill(x, y, x + width, y + height, fill);
		graphics.outline(x, y, width, height, border);
		if (width > 2 && height > 3 && !active) {
			graphics.fill(x + 1, y + 1, x + width - 1, y + 3, SLOT_TOP_SHADOW);
			graphics.fill(x + 1, y + 3, x + 2, y + height - 1, SLOT_LEFT_SHADOW);
		}
	}

	public static void inputWell(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
	                             Palette palette, boolean focused) {
		if (width <= 0 || height <= 0) {
			return;
		}

		graphics.fill(x, y, x + width, y + height, palette.inputWell);
		graphics.outline(x, y, width, height, focused ? palette.gold : palette.outerInk);
		if (width > 2 && height > 2) {
			graphics.fill(x + 1, y + 1, x + width - 1, y + 2, SLOT_TOP_SHADOW);
		}
	}

	public static void oreButton(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
	                             Palette palette, ButtonTone tone, boolean hovered, boolean pressed, boolean focused) {
		if (width <= 0 || height <= 0) {
			return;
		}

		int fill;
		int topRim;
		int bottomLip;

		switch (tone) {
			case GREEN -> {
				fill = hovered ? palette.btnGreenHover : palette.btnGreen;
				topRim = palette.btnGreenTop;
				bottomLip = palette.btnGreenBot;
			}
			case RED -> {
				fill = hovered ? palette.btnRedHover : palette.btnRed;
				topRim = palette.btnRedTop;
				bottomLip = palette.btnRedBot;
			}
			case GOLD_ACTIVE -> {
				fill = palette.selectedBg;
				topRim = palette.gold;
				bottomLip = palette.rimBottom;
			}
			default -> {
				fill = hovered ? palette.buttonHover : palette.buttonUp;
				topRim = palette.rimTop;
				bottomLip = palette.rimBottom;
			}
		}

		int drawY = pressed ? y + BUTTON_TEXT_PRESS_OFFSET : y;
		int drawH = pressed ? Math.max(1, height - BUTTON_TEXT_PRESS_OFFSET) : height;
		int border = focused || tone == ButtonTone.GOLD_ACTIVE ? palette.waitCyan
				: hovered ? palette.edgeInk : palette.outerInk;
		graphics.fill(x, drawY, x + width, drawY + drawH, fill);
		graphics.outline(x, drawY, width, drawH, border);
		if (width > 2 && drawH > 3) {
			graphics.fill(x + 1, drawY + 1, x + width - 1, drawY + 2, topRim);
			if (!pressed) {
				graphics.fill(x + 1, drawY + drawH - 3, x + width - 1, drawY + drawH - 1, bottomLip);
			}
		}
	}

	public static void notchedMeter(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
	                                float ratio, int fillColor, Palette palette) {
		if (width <= 2 || height <= 2) {
			return;
		}

		graphics.fill(x, y, x + width, y + height, palette.canvasVoid);
		graphics.outline(x, y, width, height, palette.outerInk);
		int innerW = width - 2;
		int filled = Math.round(innerW * Mth.clamp(ratio, 0.0F, 1.0F));

		if (filled > 0) {
			graphics.fill(x + 1, y + 1, x + 1 + filled, y + height - 1, fillColor);
		}

		if (innerW >= 16) {
			for (int quarter = 1; quarter <= 3; quarter++) {
				int tickX = x + 1 + innerW * quarter / 4;
				graphics.fill(tickX, y + 1, tickX + 1, y + height - 1, METER_TICK_SHADOW);
			}
		}
	}

	public static void resizeGrip(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
		int right = x + width - 2;
		int bottom = y + height - 2;

		for (int step = 0; step < 3; step++) {
			int span = 2 + step * 2;
			graphics.fill(right - span, bottom - step * 2 - 1, right - span + 2, bottom - step * 2, color);
		}
	}

	public static void diamond(GuiGraphicsExtractor graphics, int cx, int cy, int radius, int color) {
		for (int dy = -radius; dy <= radius; dy++) {
			int span = radius - Math.abs(dy);
			graphics.fill(cx - span, cy + dy, cx + span + 1, cy + dy + 1, color);
		}
	}

	public enum ButtonTone {
		NEUTRAL,
		GREEN,
		RED,
		GOLD_ACTIVE
	}
}
