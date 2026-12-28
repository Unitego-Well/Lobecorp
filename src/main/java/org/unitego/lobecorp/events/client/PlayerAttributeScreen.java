package org.unitego.lobecorp.events.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForgeMod;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.virtue.VirtueType;
import org.unitego.lobecorp.api.virtue.Virtues;
import org.unitego.lobecorp.registry.translation.AttributePanelTranslationKeys;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.util.entity.virtue.VirtueUtil;
import org.unitego.lobecorp.world.item.component.VirtueRequirements;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/// 只改变玩家背包的显示，所有点击仍由原版菜单处理。
@EventBusSubscriber(modid = Lobecorp.NAMESPACE, value = Dist.CLIENT)
public class PlayerAttributeScreen extends AbstractContainerScreen<InventoryMenu> {
	private static final Identifier TEXTURE = Lobecorp.id("textures/gui/player_attribute_v2.png");
	private static final List<VirtueType> TYPES = List.of(VirtueType.values());
	private final Player player;
	private final AttributeDetails details = new AttributeDetails();
	private boolean panelClick;

	private PlayerAttributeScreen(Player player) {
		super(player.inventoryMenu, player.getInventory(), Component.literal("LV"));
		this.player = player;
	}

	/// 给生存背包和创造个人背包添加入口。
	@SubscribeEvent
	public static void attach(ScreenEvent.Init.Post event) {
		if (event.getScreen() instanceof InventoryScreen || event.getScreen() instanceof CreativeModeInventoryScreen) {
			event.addListener(new Toggle((AbstractContainerScreen<?>) event.getScreen()));
		}
	}

	@Override
	protected void init() {
		super.init();
		leftPos = details.layout(width, topPos);
		addRenderableWidget(new Toggle(this));
	}

	@Override
	protected boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY) {
		return y >= 84 && super.isHovering(x, y, width, height, mouseX, mouseY);
	}

	@Override
	protected void extractSlot(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY) {
		if (slot.y >= 84) {
			super.extractSlot(graphics, slot, mouseX, mouseY);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractBackground(graphics, mouseX, mouseY, delta);
		graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0, 0, 176, 166, 256, 256);
		InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, leftPos + 62, topPos + 38,
				leftPos + 113, topPos + 79, 19, 0.0625F, mouseX, mouseY, player);
		details.draw(graphics, font, player);
		int level = VirtueRequirements.compositeRating(player);
		icon(graphics, 80, 19, 194, (level - 1) * 17, 16);
		int x = mouseX - leftPos;
		int y = mouseY - topPos;
		if (x >= 79 && x < 97 && y >= 4 && y < 36) {
			graphics.setTooltipForNextFrame(Component.literal("LV " + level), mouseX, mouseY);
		}
		for (int i = 0; i < TYPES.size(); i++) {
			row(graphics, i, x, y);
		}
	}

	private void row(GuiGraphicsExtractor graphics, int index, int x, int y) {
		var type = TYPES.get(index);
		var rating = Virtues.rating(player, type);
		var resistance = AttributeDetails.resistance(type);
		double factor = player.getAttributeValue(resistance);
		int top = 7 + 18 * index;
		icon(graphics, 7, top, 19 * index, 186, 18);
		icon(graphics, 27, top + 1, 177, (rating.wireId() - 1) * 17, 16);
		icon(graphics, 151, top, 19 * index, 167, 18);
		icon(graphics, 133, top + 1, 211, resistanceRow(factor) * 17, 16);
		if (y < top || y >= top + 18) return;

		if (x >= 7 && x < 44) {
			graphics.setTooltipForNextFrame(virtueDetails(type), leftPos + x, topPos + y);
		}

		if (x >= 132 && x < 169) {
			var value = Component.translatable(resistance.value().getDescriptionId()).append(" " + AttributeDetails.format(factor, true));
			graphics.setComponentTooltipForNextFrame(font, List.of(value, clickHint()), leftPos + x, topPos + y);
		}
	}

	List<Rect2i> detailAreas() {
		return details.areas();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int target = AttributeDetails.target((int) event.x() - leftPos, (int) event.y() - topPos);
		panelClick = details.contains(event.x(), event.y()) || target >= 0;
		if (!panelClick) return super.mouseClicked(event, doubleClick);

		if (event.button() != 0 || !menu.getCarried().isEmpty()) return true;
		if (target < 0) {
			details.click(event.x(), event.y());
		} else {
			details.toggle(target);
			leftPos = details.layout(width, topPos);
		}
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (!panelClick) return super.mouseReleased(event);

		panelClick = false;
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
		return details.scroll(x, y, vertical) || super.mouseScrolled(x, y, horizontal, vertical);
	}

	private static Component clickHint() {
		return Component.translatable(AttributePanelTranslationKeys.CLICK).withStyle(ChatFormatting.GRAY);
	}

	private List<FormattedCharSequence> virtueDetails(VirtueType type) {
		var lines = new ArrayList<FormattedCharSequence>();
		int limit = width - 32;
		var title = Component.translatable(type.attribute().value().getDescriptionId())
				.append(" " + Virtues.rating(player, type)).withStyle(ChatFormatting.GOLD);
		lines.addAll(font.split(title, limit));
		lines.addAll(font.split(equation(Virtues.basePoints(player, type), Virtues.points(player, type), ""), limit));
		VirtueUtil.visitBonuses(player, type, bonus -> {
			var name = Component.translatable(bonus.attribute().value().getDescriptionId()).withStyle(ChatFormatting.GRAY);
			lines.addAll(font.split(name.append(" ").append(bonusValue(bonus)), limit));
		});
		lines.addAll(font.split(clickHint(), limit));
		return lines;
	}

	private static Component bonusValue(VirtueUtil.Bonus bonus) {
		var attribute = bonus.attribute();
		if (!bonus.synced()) return rawBonus(bonus);

		double before = bonus.before();
		double current = bonus.current();
		if (attribute.equals(LcAttributes.WORK_SUCCESS_RATE) || attribute.equals(LcAttributes.WORK_SPEED)) {
			return equation(before, current, unit(attribute));
		}

		if (attribute.equals(Attributes.BLOCK_BREAK_SPEED) || attribute.equals(NeoForgeMod.SWIM_SPEED)) {
			return equation(before * 100, current * 100, "%");
		}

		// 固定量按该德性生效前的数值归一化，零基准不构造相对增幅。
		if (before > 0) return equation(100, current / before * 100, "%");
		return equation(before, current, unit(attribute));
	}

	private static Component equation(double before, double current, String unit) {
		var start = decimal(before);
		var end = decimal(current);
		var delta = end.subtract(start);
		var result = Component.literal(end.toPlainString() + unit).withStyle(ChatFormatting.WHITE);
		if (delta.signum() == 0) return result;

		return Component.literal(start.toPlainString() + unit + " ").withStyle(ChatFormatting.WHITE)
				.append(signed(delta, unit))
				.append(Component.literal(" = ").withStyle(ChatFormatting.GRAY))
				.append(result);
	}

	static Component rawBonus(VirtueUtil.Bonus bonus) {
		return signed(decimal(bonus.amount()), unit(bonus.attribute()));
	}

	private static Component signed(BigDecimal amount, String unit) {
		int sign = amount.signum();
		if (sign == 0) return Component.literal("0" + unit).withStyle(ChatFormatting.WHITE);

		var value = Component.literal(amount.abs().stripTrailingZeros().toPlainString() + unit)
				.withStyle(sign > 0 ? ChatFormatting.AQUA : ChatFormatting.RED);
		return Component.literal(sign > 0 ? "+ " : "− ").withStyle(ChatFormatting.GRAY).append(value);
	}

	/// 先统一显示精度再相减，防止等式两侧独立舍入产生差异。
	static BigDecimal decimal(double value) {
		return BigDecimal.valueOf(value).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros();
	}

	/// 倍率属性的 ADD_VALUE 增加倍率本身，工作成功率按百分点相加。
	private static String unit(Holder<Attribute> attribute) {
		if (attribute.equals(LcAttributes.WORK_SUCCESS_RATE)) return " pp";
		if (attribute.equals(Attributes.ATTACK_SPEED)) return " /s";
		if (attribute.equals(Attributes.BLOCK_BREAK_SPEED) || attribute.equals(NeoForgeMod.SWIM_SPEED)) return "×";
		return "";
	}

	private static int resistanceRow(double factor) {
		if (factor < 0.5) return 1;
		if (factor < 1) return 2;
		if (factor == 1) return 3;
		return factor < 2 ? 4 : 5;
	}

	private void icon(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int size) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos + x, topPos + y, u, v, size, size, 256, 256);
	}

	private static class Toggle extends Button {
		private final AbstractContainerScreen<?> parent;

		Toggle(AbstractContainerScreen<?> parent) {
			super(0, 0, 12, 12, Component.literal("LV"), button -> toggle(parent), DEFAULT_NARRATION);
			this.parent = parent;
		}

		private static void toggle(AbstractContainerScreen<?> parent) {
			var client = Minecraft.getInstance();
			var player = client.player;
			if (player == null || !parent.getMenu().getCarried().isEmpty()) return;
			if (parent instanceof CreativeModeInventoryScreen creative && !creative.isInventoryOpen()) return;

			if (parent instanceof PlayerAttributeScreen) {
				client.setScreen(new InventoryScreen(player));
			} else {
				client.setScreen(new PlayerAttributeScreen(player));
				if (client.screen instanceof PlayerAttributeScreen) {
					player.containerMenu = player.inventoryMenu;
				}
			}
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
			active = !(parent instanceof CreativeModeInventoryScreen creative) || creative.isInventoryOpen();
			if (!active) return;

			int offset = parent instanceof PlayerAttributeScreen ? 113 : parent.getImageWidth() - 16;
			setX(parent.getLeftPos() + offset);
			setY(parent.getTopPos() + 4);
			int u = isHoveredOrFocused() ? 190 : 177;
			graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, getX(), getY(), u, 103, 12, 12, 256, 256);
		}
	}
}
