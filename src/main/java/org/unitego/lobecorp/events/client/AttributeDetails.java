package org.unitego.lobecorp.events.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.api.virtue.VirtueType;
import org.unitego.lobecorp.registry.translation.AttributePanelTranslationKeys;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.util.entity.virtue.VirtueUtil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/// 选中项和两区滚动位置只属于当前屏幕，数值随玩家属性同步实时更新。
class AttributeDetails {
	private static final int INK = 0xFF373737;
	private static final int PAPER = 0xFFC6C6C6;
	private static final int LINE = 10;
	private final Section entries = new Section(AttributePanelTranslationKeys.ENTRIES);
	private final Section bonuses = new Section(AttributePanelTranslationKeys.BONUSES);
	private Section active = entries;
	private int tabsY;
	private int selected = -1;
	private int left;
	private int top;
	private int width;

	static Holder<Attribute> resistance(VirtueType type) {
		return switch (type) {
			case FORTITUDE -> LcAttributes.PHYSICS_VULNERABLE;
			case PRUDENCE -> LcAttributes.SPIRIT_VULNERABLE;
			case TEMPERANCE -> LcAttributes.EROSION_VULNERABLE;
			case JUSTICE -> LcAttributes.THE_SOUL_VULNERABLE;
		};
	}

	static int target(int x, int y) {
		if (y < 7 || y >= 79) return -1;

		int row = (y - 7) / 18;
		if (x >= 7 && x < 44) return row;
		if (x >= 132 && x < 169) return row + 4;
		return -1;
	}

	void toggle(int target) {
		selected = selected == target ? -1 : target;
		active = entries;
		entries.offset = 0;
		bonuses.offset = 0;
	}

	int layout(int screenWidth, int topPos) {
		int center = (screenWidth - 176) / 2;
		if (selected < 0) return center;

		width = Math.min(168, screenWidth - 182);
		int origin = Math.min(center, screenWidth - width - 181);
		left = origin + 179;
		top = topPos;
		return origin;
	}

	List<Rect2i> areas() {
		return selected < 0 ? List.of() : List.of(new Rect2i(left, top, width, 166));
	}

	boolean contains(double x, double y) {
		return selected >= 0 && x >= left && x < left + width && y >= top && y < top + 166;
	}

	void click(double x, double y) {
		if (!contains(x, y) || y < tabsY || y >= tabsY + 13 || x < left + 6 || x >= left + width - 6) return;

		active = x < left + width / 2 ? entries : bonuses;
	}

	boolean scroll(double x, double y, double delta) {
		if (!contains(x, y)) return false;

		active.scroll(y, delta);
		return true;
	}

	void draw(GuiGraphicsExtractor graphics, Font font, Player player) {
		if (selected < 0) return;

		var type = VirtueType.values()[selected % 4];
		boolean factor = selected >= 4;
		var attribute = factor ? resistance(type) : type.attribute();
		var instance = player.getAttribute(attribute);
		if (instance == null) return;

		frame(graphics);
		var name = Component.translatable(nameKey(type, factor));
		var title = name.copy().append(" " + format(instance.getValue(), factor));
		int y = top + 7;
		for (var line : font.split(title, width - 14)) {
			graphics.text(font, line, left + (width - font.width(line)) / 2, y, INK, false);
			y += LINE;
		}

		var description = factor ? Component.translatable(AttributePanelTranslationKeys.DAMAGE)
				: Component.translatable(AttributePanelTranslationKeys.DESCRIPTION, name);
		for (var line : font.split(description, width - 14)) {
			graphics.text(font, line, left + 7, y + 3, INK, false);
			y += LINE;
		}

		entries.lines.clear();
		bonuses.lines.clear();
		// 原版客户端收到的修饰均为临时实例，不能从包中推断服务端的持久化方式。
		var permanent = instance.getPermanentModifiers();
		instance.getModifiers().stream().filter(modifier -> !permanent.contains(modifier))
				.sorted(Comparator.comparing(AttributeModifier::id))
				.forEach(modifier -> entries.add(font, modifierLine(modifier, factor)));
		if (!factor) {
			VirtueUtil.visitBonuses(player, type, bonus -> {
				var label = Component.translatable(bonus.attribute().value().getDescriptionId());
				bonuses.add(font, label.append(" ").append(PlayerAttributeScreen.rawBonus(bonus)));
			});
		}

		tabsY = y + 5;
		int middle = left + width / 2;
		entries.tab(graphics, font, left + 6, middle);
		bonuses.tab(graphics, font, middle, left + width - 6);
		active.draw(graphics, font, tabsY + 13, top + 147 - tabsY);
	}

	private void frame(GuiGraphicsExtractor graphics) {
		int right = left + width;
		int bottom = top + 166;
		graphics.fill(left, top, right, bottom, 0xFF101010);
		graphics.fill(left + 1, top + 1, right - 1, bottom - 1, 0xFFFFFFFF);
		graphics.fill(left + 3, top + 3, right - 1, bottom - 1, 0xFF555555);
		graphics.fill(left + 3, top + 3, right - 3, bottom - 3, PAPER);
	}

	private static String nameKey(VirtueType type, boolean factor) {
		return switch (type) {
			case FORTITUDE -> factor ? AttributePanelTranslationKeys.PHYSICAL : AttributePanelTranslationKeys.FORTITUDE;
			case PRUDENCE -> factor ? AttributePanelTranslationKeys.SPIRIT : AttributePanelTranslationKeys.PRUDENCE;
			case TEMPERANCE -> factor ? AttributePanelTranslationKeys.EROSION : AttributePanelTranslationKeys.TEMPERANCE;
			case JUSTICE -> factor ? AttributePanelTranslationKeys.SOUL : AttributePanelTranslationKeys.JUSTICE;
		};
	}

	static String format(double amount, boolean factor) {
		return PlayerAttributeScreen.decimal(factor ? amount * 100 : amount).toPlainString() + (factor ? "%" : "");
	}

	private static Component modifierLine(AttributeModifier modifier, boolean factor) {
		var id = modifier.id();
		var key = id.toLanguageKey("attribute.modifier");
		var source = Component.translatableWithFallback(key, id.toString());
		if (id.getNamespace().equals("ego_curios") && id.getPath().startsWith("slot/")) {
			var parts = id.getPath().split("/");
			if (parts.length == 3) {
				source = Component.translatableWithFallback("tag.item.curios." + parts[1], parts[1]);
			}
		}
		double amount = modifier.amount();
		String sign = amount < 0 ? "−" : "+";
		var operation = switch (modifier.operation()) {
			case ADD_VALUE -> Component.literal(sign + format(Math.abs(amount), factor));
			case ADD_MULTIPLIED_BASE -> Component.translatable(AttributePanelTranslationKeys.BASE, sign + format(Math.abs(amount), true));
			case ADD_MULTIPLIED_TOTAL -> Component.translatable(AttributePanelTranslationKeys.TOTAL, format(1 + amount, false));
		};
		return source.append(" ").append(operation.withStyle(ChatFormatting.YELLOW));
	}

	private class Section {
		private final String label;
		private final List<FormattedCharSequence> lines = new ArrayList<>();
		private int offset;
		private int start;
		private int height;
		private int maximum;

		Section(String label) {
			this.label = label;
		}

		void add(Font font, Component line) {
			lines.addAll(font.split(line, width - 25));
		}

		void scroll(double y, double delta) {
			if (y >= start && y < start + height) {
				offset = Math.clamp(offset - (int) Math.signum(delta), 0, maximum);
			}
		}

		void tab(GuiGraphicsExtractor graphics, Font font, int x, int end) {
			var title = Component.translatable(label);
			graphics.fill(x, tabsY, end, tabsY + 13, active == this ? 0xFF424242 : 0xFFAAAAAA);
			graphics.text(font, title, (x + end - font.width(title)) / 2, tabsY + 2,
					active == this ? 0xFFFFFFFF : INK, false);
		}

		void draw(GuiGraphicsExtractor graphics, Font font, int y, int size) {
			start = y;
			height = size;
			if (lines.isEmpty()) {
				add(font, Component.translatable(AttributePanelTranslationKeys.EMPTY));
			}

			int rows = Math.max(1, (size - 7) / LINE);
			maximum = Math.max(0, lines.size() - rows);
			offset = Math.min(offset, maximum);
			int right = left + width - 6;
			int body = y;
			int bottom = y + size - 3;
			graphics.fill(left + 6, body, right, bottom, 0xFFFFFFFF);
			graphics.fill(left + 6, body, right - 1, bottom - 1, 0xFF424242);
			for (int row = 0; row < rows && row + offset < lines.size(); row++) {
				graphics.text(font, lines.get(row + offset), left + 9, body + 3 + row * LINE, 0xFFFFFFFF, false);
			}
			if (maximum > 0) {
				int track = bottom - body - 3;
				int thumb = Math.max(4, track * rows / lines.size());
				int pos = body + 1 + (track - thumb) * offset / maximum;
				graphics.fill(right - 6, body + 1, right - 2, bottom - 2, INK);
				graphics.fill(right - 6, pos, right - 2, pos + thumb, PAPER);
			}
		}
	}
}
