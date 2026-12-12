package org.unitego.lobecorp.client.conductor;

import com.lowdragmc.lowdraglib2.gui.holder.ModularUIScreen;
import com.lowdragmc.lowdraglib2.gui.texture.ColorBorderTexture;
import com.lowdragmc.lowdraglib2.gui.texture.ColorRectTexture;
import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.data.ScrollDisplay;
import com.lowdragmc.lowdraglib2.gui.ui.data.ScrollerMode;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ScrollerView;
import com.lowdragmc.lowdraglib2.gui.ui.elements.TextField;
import com.lowdragmc.lowdraglib2.gui.ui.rendering.GUIContext;
import com.lowdragmc.lowdraglib2.gui.ui.rendering.IGUIContext;
import com.lowdragmc.lowdraglib2.math.Size;
import dev.vfyjxf.taffy.style.FlexDirection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.client.conductor.hud.ConductorHudLayout;
import org.unitego.lobecorp.client.conductor.hud.ConductorHudStyle;
import org.unitego.lobecorp.client.conductor.hud.ConductorHudTheme;
import org.unitego.lobecorp.client.conductor.hud.ConductorHudTooltip;
import org.unitego.lobecorp.conductor.ability.EntitySkillConductorAbility;
import org.unitego.lobecorp.conductor.ability.IConductorAbility;
import org.unitego.lobecorp.conductor.ability.IConductorTargeting;
import org.unitego.lobecorp.conductor.data.ConductorData;
import org.unitego.lobecorp.conductor.data.ConductorDirectory;
import org.unitego.lobecorp.network.ts.ConductorCommandPayload;
import org.unitego.lobecorp.registry.translation.ConductorTranslationKeys;
import org.unitego.lobecorp.util.conductor.ConductorUtil;

import java.util.*;

import static net.minecraft.SharedConstants.TICKS_PER_SECOND;
import static org.unitego.lobecorp.client.conductor.hud.ConductorHudTheme.*;

public class ConductorLdlibScreen extends ModularUIScreen {
	/// 面板宽度，单位为 GUI 像素。
	private static final int PANEL_WIDTH = 520;
	/// 面板高度，单位为 GUI 像素。
	private static final int PANEL_HEIGHT = 340;
	/// 面板与屏幕边缘的最小间距，单位为 GUI 像素。
	private static final int SCREEN_MARGIN = 24;
	/// 队伍颜色保留的 RGB 位掩码。
	private static final int COLOR_MASK = 0xFFFFFF;
	/// RGB 十六进制颜色文本的位数。
	private static final int COLOR_LENGTH = 6;
	/// 根面板内边距，单位为 GUI 像素。
	private static final int ROOT_PADDING = 12;
	/// 根面板子元素间距，单位为 GUI 像素。
	private static final int ROOT_GAP = 6;
	/// 内容面板内边距，单位为 GUI 像素。
	private static final int CONTENT_PADDING = 8;
	/// 内容面板子元素间距，单位为 GUI 像素。
	private static final int CONTENT_GAP = 6;
	/// 控件行高，单位为 GUI 像素。
	private static final int ROW_HEIGHT = 28;
	/// 控件间距，单位为 GUI 像素。
	private static final int ROW_GAP = 6;
	/// 标签高度，单位为 GUI 像素。
	private static final int LABEL_HEIGHT = 18;
	/// 输入控件高度，单位为 GUI 像素。
	private static final int CONTROL_HEIGHT = 26;
	/// 列表按钮高度，单位为 GUI 像素。
	private static final int LIST_BUTTON_HEIGHT = 26;
	private final UI ui;
	private final Map<String, List<Component>> tooltips = new HashMap<>();
	private String team = "";
	private Tab tab;
	private int revision;
	private UIElement tooltipElement;
	private long tooltipSince;

	private ConductorLdlibScreen(UI ui, Tab tab) {
		super(ModularUI.of(ui), Component.translatable(ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_TITLE));
		this.ui = ui;
		modularUI.setDrawTooltips(false);
		this.team = ConductorControls.selectedTeam();
		bind("tab-teams", () -> setTab(Tab.TEAMS));
		bind("tab-units", () -> setTab(Tab.UNITS));
		bind("tab-remote", () -> setTab(Tab.REMOTE));
		revision = ConductorClient.revision();
		bind("create", () -> {
			String name = field("team-name").getValue().trim();

			if (!name.isEmpty()) {
				team = name;
				send(ConductorCommandPayload.Action.CREATE_TEAM, "", null, 0, 0, 0,
						ConductorData.ControlMode.FULL, false, "");
			}
		});
		bind("assign", () -> send(ConductorCommandPayload.Action.ASSIGN, "", null, 0, 0, 0,
				ConductorData.ControlMode.FULL, false, ""));
		bind("release", () -> send(ConductorCommandPayload.Action.RELEASE, "", null, 0, 0, 0,
				ConductorData.ControlMode.FULL, false, ""));
		bind("move", () -> prepare(ConductorCommandPayload.Action.MOVE));
		bind("attack", () -> prepare(ConductorCommandPayload.Action.ATTACK));
		bind("full", () -> setBehavior(ConductorData.CombatBehavior.ACTIVE));
		bind("passive", () -> setBehavior(ConductorData.CombatBehavior.PASSIVE));
		bind("neutral", () -> setBehavior(ConductorData.CombatBehavior.NEUTRAL));
		for (var mode : ConductorHudLayout.ACTIVITY_OPTIONS) {
			bind(mode.name().toLowerCase(Locale.ROOT), () -> setMode(mode));
		}

		bind("attack-mode", this::toggleAttackMode);
		bind("war", () -> hostility(true));
		bind("peace", () -> hostility(false));
		bind("force-load", () -> {
			ConductorData.Team selected = ConductorClient.snapshot().team(team);
			send(ConductorCommandPayload.Action.FORCE_LOAD, "", null, 0, 0, 0,
					ConductorData.ControlMode.FULL, selected == null || !selected.forceLoad(), "");
		});
		bind("apply-color", () -> {
			try {
				int color = Integer.parseInt(field("color-hex").getValue().replace("#", ""), 16);

				if ((color & ~COLOR_MASK) == 0) {
					ConductorClient.setColor(team, color);
				}
			} catch (NumberFormatException ignored) {
			}
		});
		bind("remote-move", this::remoteMove);
		bind("remote-attack", this::remoteAttack);
		bind("remote-cast", this::remoteCast);
		bind(ConductorHudTheme.REDUCE_MOTION, () -> {
			ConductorHud.INSTANCE.toggleReducedMotion();
			updateMotionButton();
		});
		bind(ConductorHudTheme.THEME_TOGGLE, () -> {
			ConductorHud.INSTANCE.toggleLightTheme();
			ConductorControls.openPanel(tab);
		});
		bind("close", this::onClose);
		refresh();
		updateMotionButton();
		updateThemeButton();
		setTab(tab);
	}

	public static ConductorLdlibScreen create() {
		return create(Tab.TEAMS);
	}

	public static ConductorLdlibScreen create(Tab tab) {
		return new ConductorLdlibScreen(UI.of(createLayout(), size -> Size.of(
				Math.max(1, Math.min(PANEL_WIDTH, size.width - SCREEN_MARGIN)),
				Math.max(1, Math.min(PANEL_HEIGHT, size.height - SCREEN_MARGIN)))), tab);
	}

	private static final int HEADER_BAR_HEIGHT = 28;

	private static IGuiTexture surface(int background, int border) {
		return IGuiTexture.group(new ColorRectTexture(background), new ColorBorderTexture(1, border));
	}

	private static UIElement createLayout() {
		Palette palette = ConductorHud.INSTANCE.palette();
		var root = new UIElement() {
			@Override
			protected void drawBackgroundAdditional(IGUIContext context) {
				super.drawBackgroundAdditional(context);
				if (context instanceof GUIContext guiContext) {
					Palette active = ConductorHud.INSTANCE.palette();
					int x = (int) getPositionX();
					int y = (int) getPositionY();
					int w = (int) getSizeWidth();
					int h = (int) getSizeHeight();
					ConductorHudStyle.dockPanel(guiContext.graphics, x, y, w, h, active, true, true);
					ConductorHudStyle.hazardHeader(guiContext.graphics, x, y, w, HEADER_BAR_HEIGHT, active, false, true);
					ConductorHudStyle.diamond(guiContext.graphics, x + 12, y + HEADER_BAR_HEIGHT / 2, 3, active.gold);
					guiContext.graphics.fill(x + 1, y + HEADER_BAR_HEIGHT, x + w - 1, y + HEADER_BAR_HEIGHT + 1, active.gold);
				}
			}
		};
		root.layout(layout -> layout.widthPercent(100).heightPercent(100).paddingAll(ROOT_PADDING)
				.paddingTop(6).flexDirection(FlexDirection.COLUMN).gapAll(ROOT_GAP));
		root.style(style -> style.backgroundTexture(IGuiTexture.EMPTY));

		Label titleLabel = label("", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_TITLE);
		titleLabel.textStyle(style -> style.textColor(palette.gold).textShadow(false));
		Label selectedLabel = label("selected-count", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_SELECTED);
		selectedLabel.textStyle(style -> style.textColor(palette.textSecondary).textShadow(false));
		UIElement heading = row(titleLabel, selectedLabel);
		heading.layout(layout -> layout.height(HEADER_BAR_HEIGHT - 6).paddingLeft(16));
		root.addChild(heading);
		root.addChild(row(button("tab-teams", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_TEAM_MANAGEMENT),
				button("tab-units", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_CONTROLS),
				button("tab-remote", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_REMOTE_ORDERS)));

		ScrollerView teams = page("page-teams");
		teams.addScrollViewChild(sectionCard(ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_SETTINGS,
				row(button(ConductorHudTheme.REDUCE_MOTION, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_REDUCE_MOTION_OFF),
						button(ConductorHudTheme.THEME_TOGGLE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_THEME_DARK))));
		teams.addScrollViewChild(sectionCard(ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_TEAM_MANAGEMENT,
				row(newField("team-name"), button("create", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_CREATE)),
				list("team-list"),
				row(button("assign", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ASSIGN),
						button("release", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_RELEASE))));
		teams.addScrollViewChild(sectionCard(ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_COLOR,
				row(newField("color-hex"), button("apply-color", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_APPLY_COLOR)),
				label("", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ENEMY_TEAM),
				newField("enemy-team"),
				row(button("war", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_WAR),
						button("peace", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_PEACE)),
				button("force-load", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_LOAD_OFF)));

		ScrollerView units = page("page-units");
		units.addScrollViewChild(sectionCard(ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_BEHAVIOR_MODE,
				row(button("full", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_BEHAVIOR_ACTIVE),
						button("passive", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_BEHAVIOR_PASSIVE),
						button("neutral", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_BEHAVIOR_NEUTRAL)),
				label("", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ACTIVITY_MODE),
				row(ConductorHudLayout.ACTIVITY_OPTIONS.stream()
						.map(mode -> button(mode.name().toLowerCase(Locale.ROOT), ConductorHudLayout.behaviorKey(mode.behaviorState())))
						.toArray(Button[]::new)),
				button("attack-mode", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ATTACK_MODE)));
		units.addScrollViewChild(sectionCard(ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_SKILLS,
				row(button("move", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_MOVE),
						button("attack", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ATTACK)),
				list("skill-list")));

		ScrollerView remote = page("page-remote");
		remote.addScrollViewChild(sectionCard(ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_REMOTE_ORDERS,
				row(newField("x"), newField("y"), newField("z")),
				button("remote-move", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_REMOTE_MOVE)));
		remote.addScrollViewChild(sectionCard(ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_TARGET_UUID,
				newField("target-uuid"),
				button("remote-attack", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_REMOTE_ATTACK),
				label("", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_SKILL_ID),
				newField("skill-id"),
				button("remote-cast", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_REMOTE_CAST)));

		Button close = button("close", ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_CLOSE);
		close.layout(layout -> layout.height(CONTROL_HEIGHT));
		root.addChildren(teams, units, remote, close);
		return root;
	}

	private static UIElement sectionCard(String titleKey, UIElement... children) {
		Palette palette = ConductorHud.INSTANCE.palette();
		var card = new UIElement() {
			@Override
			protected void drawBackgroundAdditional(IGUIContext context) {
				super.drawBackgroundAdditional(context);
				if (context instanceof GUIContext guiContext) {
					Palette active = ConductorHud.INSTANCE.palette();
					int x = (int) getPositionX();
					int y = (int) getPositionY();
					int w = (int) getSizeWidth();
					int h = (int) getSizeHeight();
					ConductorHudStyle.card(guiContext.graphics, x, y, w, h, active, false, false);
					guiContext.graphics.fill(x + 1, y + 1, x + 3, y + h - 1, active.gold);
				}
			}
		};
		card.layout(layout -> layout.widthPercent(100).paddingAll(CONTENT_PADDING).paddingLeft(CONTENT_PADDING + 3)
				.flexDirection(FlexDirection.COLUMN).gapAll(CONTENT_GAP));
		card.style(style -> style.backgroundTexture(IGuiTexture.EMPTY));
		Label header = label("", titleKey);
		header.textStyle(style -> style.textColor(palette.gold).textShadow(false));
		card.addChild(header);
		for (UIElement child : children) {
			card.addChild(child);
		}
		return card;
	}

	private static ScrollerView page(String id) {
		Palette palette = ConductorHud.INSTANCE.palette();
		var page = new ScrollerView();
		page.setId(id);
		page.layout(layout -> layout.widthPercent(100).height(0).flexGrow(1).flexShrink(1));
		page.style(style -> style.backgroundTexture(IGuiTexture.EMPTY));
		page.getScrollerViewStyle().mode(ScrollerMode.VERTICAL)
				.adaptiveWidth(false).adaptiveHeight(false)
				.verticalScrollDisplay(ScrollDisplay.AUTO)
				.horizontalScrollDisplay(ScrollDisplay.NEVER);
		page.viewPort.layout(layout -> layout.paddingAll(CONTENT_PADDING));
		page.viewPort.style(style -> style.backgroundTexture(surface(palette.canvasVoid, palette.outerInk)));
		page.verticalScroller.headButton.setDisplay(false);
		page.verticalScroller.tailButton.setDisplay(false);
		page.verticalScroller.scrollBar.buttonStyle(style -> style
				.baseTexture(surface(palette.buttonUp, palette.outerInk))
				.hoverTexture(surface(palette.buttonHover, palette.edgeInk))
				.pressedTexture(surface(palette.selectedBg, palette.waitCyan)));
		page.viewContainer.layout(layout -> layout.flexDirection(FlexDirection.COLUMN).gapAll(CONTENT_GAP));
		return page;
	}

	private static UIElement list(String id) {
		var list = new UIElement();
		list.setId(id);
		list.layout(layout -> layout.widthPercent(100).flexDirection(FlexDirection.COLUMN).gapAll(4));
		list.style(style -> style.backgroundTexture(IGuiTexture.EMPTY));
		return list;
	}

	private static UIElement row(UIElement... children) {
		var row = new UIElement();
		row.layout(layout -> layout.widthPercent(100).height(ROW_HEIGHT)
				.flexDirection(FlexDirection.ROW).gapAll(ROW_GAP));

		for (UIElement child : children) {
			child.layout(layout -> layout.flexGrow(1));
			row.addChild(child);
		}

		return row;
	}

	private static Label label(String id, String key) {
		Palette palette = ConductorHud.INSTANCE.palette();
		var label = new Label();
		label.setId(id);
		label.setText(Component.translatable(key));
		label.textStyle(style -> style.textColor(palette.textSecondary).textShadow(false));
		label.layout(layout -> layout.height(LABEL_HEIGHT).paddingAll(2));
		return label;
	}

	private static TextField newField(String id) {
		Palette palette = ConductorHud.INSTANCE.palette();
		var field = new TextField() {
			@Override
			protected void drawBackgroundAdditional(IGUIContext context) {
				if (context instanceof GUIContext guiContext) {
					ConductorHudStyle.inputWell(guiContext.graphics, (int) getPositionX(), (int) getPositionY(),
							(int) getSizeWidth(), (int) getSizeHeight(), ConductorHud.INSTANCE.palette(), isFocused());
				}
				super.drawBackgroundAdditional(context);
			}
		};
		field.setId(id);
		field.setAnyString();
		field.layout(layout -> layout.height(CONTROL_HEIGHT).paddingAll(3));
		field.style(style -> style.backgroundTexture(IGuiTexture.EMPTY));
		field.textFieldStyle(style -> style.textColor(palette.textPrimary).cursorColor(palette.gold)
				.errorColor(palette.crimson));
		String placeholder = switch (id) {
			case "team-name" -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_TEAM;
			case "color-hex" -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_COLOR;
			case "enemy-team" -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ENEMY_TEAM;
			case "x" -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_X;
			case "y" -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_Y;
			case "z" -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_Z;
			case "target-uuid" -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_TARGET_UUID;
			case "skill-id" -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_SKILL_ID;
			default -> null;
		};

		if (placeholder != null) {
			field.textFieldStyle(style -> style.placeholder(Component.translatable(placeholder)));
		}

		return field;
	}

	private static OreButton button(String id, String key) {
		Palette palette = ConductorHud.INSTANCE.palette();
		boolean green = "create".equals(id) || "move".equals(id) || "remote-move".equals(id) || "apply-color".equals(id);
		boolean red = "release".equals(id) || "war".equals(id) || "attack".equals(id) || "remote-attack".equals(id);
		ConductorHudStyle.ButtonTone tone = green ? ConductorHudStyle.ButtonTone.GREEN
				: red ? ConductorHudStyle.ButtonTone.RED : ConductorHudStyle.ButtonTone.NEUTRAL;
		var button = new OreButton(tone);
		button.setId(id);
		button.setText(Component.translatable(key));
		button.layout(layout -> layout.height(CONTROL_HEIGHT).paddingAll(0).flexShrink(0));
		int textColor = green || red ? 0xFFF2EFE9 : palette.textPrimary;
		button.textStyle(style -> style.textColor(textColor).textShadow(false));
		return button;
	}

	private static final class OreButton extends Button {
		private ConductorHudStyle.ButtonTone tone;
		private boolean activeSelected;

		private OreButton(ConductorHudStyle.ButtonTone tone) {
			this.tone = tone;
			buttonStyle(style -> style.baseTexture(IGuiTexture.EMPTY)
					.hoverTexture(IGuiTexture.EMPTY)
					.pressedTexture(IGuiTexture.EMPTY));
		}

		private void setActiveSelected(boolean selected) {
			this.activeSelected = selected;
			this.tone = selected ? ConductorHudStyle.ButtonTone.GOLD_ACTIVE : ConductorHudStyle.ButtonTone.NEUTRAL;
			Palette palette = ConductorHud.INSTANCE.palette();
			textStyle(style -> style.textColor(selected ? palette.gold : palette.textPrimary).textShadow(false));
		}

		@Override
		protected void drawBackgroundAdditional(IGUIContext context) {
			super.drawBackgroundAdditional(context);
			if (context instanceof GUIContext guiContext) {
				boolean pressed = getState() == Button.State.PRESSED;
				boolean hovered = isHover();
				ConductorHudStyle.oreButton(guiContext.graphics, (int) getPositionX(), (int) getPositionY(),
						(int) getSizeWidth(), (int) getSizeHeight(), ConductorHud.INSTANCE.palette(),
						tone, hovered, pressed, activeSelected || isFocused());
			}
		}
	}

	private void updateMotionButton() {
		ui.selectId(ConductorHudTheme.REDUCE_MOTION, Button.class).findFirst().orElseThrow().setText(
				Component.translatable(ConductorHud.INSTANCE.reducedMotion()
						? ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_REDUCE_MOTION_ON : ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_REDUCE_MOTION_OFF));
	}

	private void updateThemeButton() {
		ui.selectId(ConductorHudTheme.THEME_TOGGLE, Button.class).findFirst().orElseThrow().setText(
				Component.translatable(ConductorHud.INSTANCE.lightTheme()
						? ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_THEME_LIGHT : ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_THEME_DARK));
	}

	private void setTab(Tab nextTab) {
		tab = nextTab;
		ui.selectId("page-teams", UIElement.class).findFirst().orElseThrow().setDisplay(nextTab == Tab.TEAMS);
		ui.selectId("page-units", UIElement.class).findFirst().orElseThrow().setDisplay(nextTab == Tab.UNITS);
		ui.selectId("page-remote", UIElement.class).findFirst().orElseThrow().setDisplay(nextTab == Tab.REMOTE);
		selectTabButton("tab-teams", nextTab == Tab.TEAMS);
		selectTabButton("tab-units", nextTab == Tab.UNITS);
		selectTabButton("tab-remote", nextTab == Tab.REMOTE);
	}

	private void selectTabButton(String id, boolean selected) {
		ui.selectId(id, OreButton.class).findFirst().ifPresent(button -> button.setActiveSelected(selected));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		UIElement hovered = modularUI.hitTestAtScreen(mouseX, mouseY);

		while (hovered != null && !tooltips.containsKey(hovered.getId())) {
			hovered = hovered.getParent();
		}

		if (hovered != tooltipElement) {
			tooltipElement = hovered;
			tooltipSince = System.currentTimeMillis();
		}

		if (hovered != null && System.currentTimeMillis() - tooltipSince >= TOOLTIP_DELAY_MS) {
			ConductorHudTooltip.drawTooltip(graphics, tooltips.get(hovered.getId()));
		}
	}

	private void bind(String id, Runnable action) {
		ui.selectId(id, Button.class).findFirst().orElseThrow().setOnClick(_ -> action.run());
	}

	private TextField field(String id) {
		return ui.selectId(id, TextField.class).findFirst().orElseThrow();
	}

	private void send(ConductorCommandPayload.Action action, String otherTeam, UUID target,
	                  double x, double y, double z, ConductorData.ControlMode mode, boolean flag, String skill) {
		ConductorClient.send(action, team, otherTeam, ConductorControls.selected(), target,
				x, y, z, mode, flag, skill);
	}

	private void prepare(ConductorCommandPayload.Action action) {
		ConductorControls.setPending(action);
		onClose();
	}

	private void setBehavior(ConductorData.CombatBehavior behavior) {
		ConductorClient.setCombatBehavior(team, ConductorControls.selected(), behavior);
	}

	private void setMode(ConductorData.ControlMode mode) {
		send(ConductorCommandPayload.Action.SET_MODE, "", null, 0, 0, 0, mode, false, "");
	}

	private void toggleAttackMode() {
		ConductorData.Unit first = firstSelectedUnit();

		if (first != null) {
			ConductorClient.send(ConductorCommandPayload.Action.SET_ATTACK_MODE, first.team(), "",
					ConductorControls.selected(), null, 0.0D, 0.0D, 0.0D,
					ConductorData.ControlMode.FULL, first.attackState() == ConductorData.AttackState.AUTO, "");
		}
	}

	private ConductorData.Unit firstSelectedUnit() {
		for (UUID uuid : ConductorControls.selected()) {
			ConductorData.Unit unit = ConductorClient.unit(uuid);

			if (unit != null) {
				return unit;
			}
		}

		return null;
	}

	private void hostility(boolean hostile) {
		send(ConductorCommandPayload.Action.HOSTILITY, field("enemy-team").getValue().trim(), null,
				0, 0, 0, ConductorData.ControlMode.FULL, hostile, "");
	}

	private void remoteMove() {
		try {
			double x = Double.parseDouble(field("x").getValue());
			double y = Double.parseDouble(field("y").getValue());
			double z = Double.parseDouble(field("z").getValue());
			send(ConductorCommandPayload.Action.MOVE, "", null, x, y, z,
					ConductorData.ControlMode.FULL, false, "");
			onClose();
		} catch (NumberFormatException ignored) {
		}
	}

	private UUID target() {
		String value = field("target-uuid").getValue().trim();
		return value.isEmpty() ? null : UUID.fromString(value);
	}

	private void remoteAttack() {
		try {
			UUID target = target();

			if (target != null) {
				send(ConductorCommandPayload.Action.ATTACK, "", target, 0, 0, 0,
						ConductorData.ControlMode.FULL, false, "");
				onClose();
			}
		} catch (IllegalArgumentException ignored) {
		}
	}

	private void remoteCast() {
		String skill = field("skill-id").getValue().trim();

		if (skill.isEmpty()) {
			return;
		}

		try {
			send(ConductorCommandPayload.Action.CAST, "", target(), 0, 0, 0,
					ConductorData.ControlMode.FULL, false, skill);
			onClose();
		} catch (IllegalArgumentException ignored) {
		}
	}

	private void refresh() {
		ConductorDirectory snapshot = ConductorClient.snapshot();

		if (team.isBlank() && !snapshot.teams().isEmpty()) {
			team = snapshot.teams().keySet().stream().sorted().findFirst().orElse("");
		}

		UIElement teams = ui.selectId("team-list", UIElement.class).findFirst().orElseThrow();
		teams.clearAllChildren();
		snapshot.teams().keySet().stream().sorted().forEach(name -> {
			ConductorData.Team data = snapshot.team(name);
			OreButton button = button("team-" + name, name);
			button.setActiveSelected(name.equals(team));
			button.setText(Component.literal(name).withColor(data.color()));
			button.layout(layout -> layout.widthPercent(100).height(LIST_BUTTON_HEIGHT));
			button.setOnClick(_ -> {
				team = name;
				ConductorControls.selectTeam(name);
				ConductorHud.INSTANCE.selectTeam(name);
				refresh();
			});
			teams.addChild(button);
		});
		refreshSkills();
		updateTeam();
	}

	private void refreshSkills() {
		UIElement skills = ui.selectId("skill-list", UIElement.class).findFirst().orElseThrow();
		skills.clearAllChildren();
		tooltips.clear();

		for (IConductorAbility skill : selectedMobSkills()) {
			UUID focus = skillFocus();
			Mob focusMob = focus == null || Minecraft.getInstance().level == null ? null
					: Minecraft.getInstance().level.getEntity(focus) instanceof Mob mob ? mob : null;
			int total = focus == null ? 0 : ConductorClient.abilityCooldownTotalTicks(focus, skill.id());

			if (focusMob != null) {
				total = Math.max(total, skill.totalCooldownTicks(focusMob));
			}

			Component title = Component.translatableWithFallback(
					skill instanceof EntitySkillConductorAbility
							? ConductorTranslationKeys.skillName(skill.id()) : ConductorTranslationKeys.abilityName(skill.id()),
					skill.id().getPath());
			Component text = total > 0 ? Component.translatable(ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_SKILL_COOLDOWN, title,
					(total + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND) : title;
			Button button = button("skill-" + skill.id(), ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_SKILLS);
			button.setText(text);
			Component description = ConductorTranslationKeys.abilityDescription(skill.id());
			tooltips.put(button.getId(), description.getString().isEmpty() ? List.of(title) : List.of(title, description));
			button.layout(layout -> layout.widthPercent(100).height(LIST_BUTTON_HEIGHT));
			button.setOnClick(_ -> {
				UUID selected = skillFocus();
				if (selected == null) {
					return;
				}

				if (skill.targetKind() != IConductorTargeting.TargetKind.SELF) {
					ConductorControls.setPendingSkill(skill.id().toString(), selected);
				} else {
					ConductorData.Unit unit = ConductorClient.unit(selected);

					if (unit != null) {
						ConductorClient.send(ConductorCommandPayload.Action.CAST, unit.team(), "",
								ConductorControls.skillUnits(selected), null, 0.0D, 0.0D, 0.0D,
								ConductorData.ControlMode.FULL, false, skill.id().toString());
					}
				}

				onClose();
			});
			skills.addChild(button);
		}
	}

	private void updateTeam() {
		ConductorData.Team selected = ConductorClient.snapshot().team(team);

		if (tab != null) {
			setTab(tab);
		}

		if (selected != null) {
			field("color-hex").setText(String.format("%0" + COLOR_LENGTH + "X", selected.color()), false);
		}

		ui.selectId("force-load", Button.class).findFirst().orElseThrow().setText(
				Component.translatable(selected != null && selected.forceLoad()
						? ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_LOAD_ON : ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_LOAD_OFF));
		ui.selectId("selected-count", Label.class).findFirst().orElseThrow().setText(
				Component.translatable(ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_SELECTED, ConductorControls.selected().size()));
		ConductorData.Unit first = firstSelectedUnit();
		ui.selectId("attack-mode", Button.class).findFirst().orElseThrow().setText(Component.translatable(
				first == null ? ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ATTACK_MODE
						: first.attackState() == ConductorData.AttackState.MANUAL
						? ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ATTACK_BASIC : ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ATTACK_AI));
	}

	public @Nullable UUID observedSkillFocus() {
		return tab == Tab.UNITS ? skillFocus() : null;
	}

	private @Nullable UUID skillFocus() {
		UUID focus = ConductorHud.INSTANCE.focusedMember();
		if (focus != null && ConductorControls.isSelected(focus)) {
			return focus;
		}

		var selected = ConductorControls.selected();
		return selected.isEmpty() ? null : selected.getFirst();
	}

	private List<IConductorAbility> selectedMobSkills() {
		Minecraft minecraft = Minecraft.getInstance();
		UUID focus = skillFocus();
		if (focus == null || minecraft.level == null) {
			return List.of();
		}

		Entity entity = minecraft.level.getEntity(focus);

		if (!(entity instanceof Mob mob)) {
			return List.of();
		}

		return ConductorUtil.abilities(mob).stream()
				.filter(ability -> ConductorClient.hasAbility(mob.getUUID(), ability.id()))
				.sorted(Comparator.comparing(skill -> skill.id().toString())).toList();
	}

	@Override
	public void tick() {
		super.tick();

		if (revision != ConductorClient.revision()) {
			revision = ConductorClient.revision();
			refresh();
		}
	}

	public enum Tab {TEAMS, UNITS, REMOTE}
}
