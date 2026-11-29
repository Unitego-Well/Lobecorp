package org.unitego.lobecorp.client.gui.style;

import com.lowdragmc.lowdraglib2.gui.texture.SpriteTexture;
import com.lowdragmc.lowdraglib2.gui.ui.style.PropertyRegistry;
import com.lowdragmc.lowdraglib2.gui.ui.style.Stylesheet;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SlateTechStyleTest {
	private static final String LSS_RESOURCE = "/assets/lobecorp/lss/slate_tech.lss";
	private static final String ATLAS_RESOURCE = "/assets/lobecorp/textures/gui/slate_tech.png";

	@BeforeAll
	public static void initPropertyRegistry() {
		PropertyRegistry.init();
	}

	@Test
	public void parsesStylesheetWithoutUnknownPropertiesOrBrokenValues() throws IOException {
		var rawLss = readLss();
		var stripped = rawLss.replaceAll("//.*", "")
				.replaceAll("/\\*[^*]*\\*+(?:[^/*][^*]*\\*+)*/", "");

		var ruleMatcher = Stylesheet.RULE.matcher(stripped);
		int blockCount = 0;
		while (ruleMatcher.find()) {
			blockCount++;
			var declMatcher = Stylesheet.DECL.matcher(ruleMatcher.group(2));
			int declCount = 0;
			while (declMatcher.find()) {
				declCount++;
				var name = declMatcher.group(1).trim();
				var rawValue = declMatcher.group(2).trim();
				var property = PropertyRegistry.byName(name);
				assertNotNull(property, "未知的 LSS 属性: " + name);
				var value = property.valueParser.parse(rawValue);
				assertNotNull(value.compute(), "LSS 属性值解析失败: " + name + " = " + rawValue);
			}

			assertTrue(declCount > 0, "空规则块: " + ruleMatcher.group(1).trim());
		}

		assertTrue(blockCount > 0);
		var sheet = Stylesheet.parse(rawLss);
		assertFalse(sheet.rules.isEmpty());
	}

	@Test
	public void spriteRegionsStayWithinAtlasBounds() throws IOException {
		var atlas = readAtlas();
		assertEquals(128, atlas.getWidth());
		assertEquals(128, atlas.getHeight());

		var sheet = Stylesheet.parse(readLss());
		int checkedSprites = 0;
		for (var rule : sheet.rules) {
			for (var styleValue : rule.properties.values()) {
				var computed = styleValue.compute();
				if (!(computed instanceof SpriteTexture sprite)) {
					continue;
				}

				if (!SlateTechStyle.TEXTURE.equals(sprite.getImageLocation())) {
					continue;
				}

				checkedSprites++;
				int x = sprite.spritePosition.getX();
				int y = sprite.spritePosition.getY();
				int w = sprite.spriteSize.getWidth();
				int h = sprite.spriteSize.getHeight();
				assertTrue(x >= 0 && y >= 0 && w > 0 && h > 0, "非法精灵区域: " + sprite.getImageLocation());
				assertTrue(x + w <= atlas.getWidth(), "精灵超宽: x=" + x + ", w=" + w);
				assertTrue(y + h <= atlas.getHeight(), "精灵超高: y=" + y + ", h=" + h);
				assertTrue(sprite.borderLT.getX() + sprite.borderRB.getX() < w, "横向九宫格边框超出切片宽度");
				assertTrue(sprite.borderLT.getY() + sprite.borderRB.getY() < h, "纵向九宫格边框超出切片高度");
			}
		}

		assertTrue(checkedSprites > 0);
	}

	@Test
	public void declaresAllStyleClassConstants() throws IOException {
		var rawLss = readLss();
		var classes = List.of(
				SlateTechStyle.SHELL,
				SlateTechStyle.CANVAS,
				SlateTechStyle.TOPBAR,
				SlateTechStyle.SIDEBAR,
				SlateTechStyle.SECTION,
				SlateTechStyle.CARD,
				SlateTechStyle.CARD_SELECTED,
				SlateTechStyle.WELL,
				SlateTechStyle.TOOLTIP,
				SlateTechStyle.DIVIDER,
				SlateTechStyle.NAV_ITEM,
				SlateTechStyle.NAV_ITEM_ACTIVE,
				SlateTechStyle.CHIP,
				SlateTechStyle.CHIP_ACTIVE,
				SlateTechStyle.TREE_ROW,
				SlateTechStyle.TREE_ROW_SELECTED,
				SlateTechStyle.ICON_BUTTON,
				SlateTechStyle.CONFIRM_BUTTON,
				SlateTechStyle.REJECT_BUTTON,
				SlateTechStyle.PROGRESS_WARN,
				SlateTechStyle.BADGE_INFO,
				SlateTechStyle.BADGE_SUCCESS,
				SlateTechStyle.BADGE_WARN,
				SlateTechStyle.BADGE_CYAN,
				SlateTechStyle.BADGE_PURPLE,
				SlateTechStyle.BADGE_DANGER,
				SlateTechStyle.CALLOUT_INFO,
				SlateTechStyle.CALLOUT_SUCCESS,
				SlateTechStyle.CALLOUT_WARN,
				SlateTechStyle.CALLOUT_CYAN,
				SlateTechStyle.CALLOUT_PURPLE,
				SlateTechStyle.CALLOUT_DANGER,
				SlateTechStyle.TEXT_PRIMARY,
				SlateTechStyle.TEXT_SECONDARY,
				SlateTechStyle.TEXT_MUTED,
				SlateTechStyle.TEXT_ACCENT,
				SlateTechStyle.TEXT_SUCCESS,
				SlateTechStyle.TEXT_WARN,
				SlateTechStyle.TEXT_CYAN,
				SlateTechStyle.TEXT_PURPLE,
				SlateTechStyle.TEXT_DANGER);

		for (var className : classes) {
			assertTrue(rawLss.contains("." + className), "样式表缺少类定义: ." + className);
		}
	}

	private static String readLss() throws IOException {
		try (var stream = SlateTechStyleTest.class.getResourceAsStream(LSS_RESOURCE)) {
			assertNotNull(stream, "缺少资源文件: " + LSS_RESOURCE);
			return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	private static BufferedImage readAtlas() throws IOException {
		try (var stream = SlateTechStyleTest.class.getResourceAsStream(ATLAS_RESOURCE)) {
			assertNotNull(stream, "缺少图集文件: " + ATLAS_RESOURCE);
			var image = ImageIO.read(stream);
			assertNotNull(image, "无法解析 PNG 图集: " + ATLAS_RESOURCE);
			return image;
		}
	}
}
