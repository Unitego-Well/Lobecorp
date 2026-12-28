package org.unitego.lobecorp.events.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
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
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.util.entity.virtue.VirtueUtil;
import org.unitego.lobecorp.world.item.component.VirtueRequirements;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

/// 只改变玩家背包的显示，所有点击仍由原版菜单处理。
@EventBusSubscriber(modid = Lobecorp.NAMESPACE, value = Dist.CLIENT)
public class PlayerAttributeScreen extends AbstractContainerScreen<InventoryMenu> {
	private static final Identifier TEXTURE = Lobecorp.id("textures/gui/player_attribute_v2.png");
	private static final List<VirtueType> TYPES = List.of(VirtueType.values());
	private final Player player;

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
		var resistance = switch (type) {
			case FORTITUDE -> LcAttributes.PHYSICS_VULNERABLE;
			case PRUDENCE -> LcAttributes.SPIRIT_VULNERABLE;
			case TEMPERANCE -> LcAttributes.EROSION_VULNERABLE;
			case JUSTICE -> LcAttributes.THE_SOUL_VULNERABLE;
		};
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
			var details = Component.translatable(resistance.value().getDescriptionId()).append(" ×" + factor);
			graphics.setTooltipForNextFrame(details, leftPos + x, topPos + y);
		}
	}

	private List<FormattedCharSequence> virtueDetails(VirtueType type) {
		var lines = new ArrayList<FormattedCharSequence>();
		var number = new DecimalFormat("0.######");
		var signed = new DecimalFormat("+0.######;-0.######");
		double base = Virtues.basePoints(player, type);
		double points = Virtues.points(player, type);
		int limit = width - 32;
		var title = Component.translatable(type.attribute().value().getDescriptionId())
				.append(" " + Virtues.rating(player, type)).withStyle(ChatFormatting.GOLD);
		lines.addAll(font.split(title, limit));
		var summary = Component.literal(number.format(base) + " " + signed.format(points - base) + " = " + number.format(points));
		lines.addAll(font.split(summary, limit));
		VirtueUtil.visitBonuses(player, type, (attribute, amount) -> {
			var name = Component.translatable(attribute.value().getDescriptionId()).withStyle(ChatFormatting.GRAY);
			var value = Component.literal(" " + signed.format(amount) + unit(attribute)).withStyle(bonusColor(amount));
			lines.addAll(font.split(name.append(value), limit));
		});
		return lines;
	}

	private static ChatFormatting bonusColor(double amount) {
		if (amount == 0) return ChatFormatting.WHITE;
		return amount > 0 ? ChatFormatting.AQUA : ChatFormatting.RED;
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
