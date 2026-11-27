package org.unitego.lobecorp.client.conductor.hud;

import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.data.ScrollDisplay;
import com.lowdragmc.lowdraglib2.gui.ui.data.ScrollerMode;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ScrollerView;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.TaffyPosition;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.unitego.lobecorp.conductor.ability.EntitySkillConductorAbility;
import org.unitego.lobecorp.conductor.ability.IConductorAbility;
import org.unitego.lobecorp.conductor.data.ConductorData;
import org.unitego.lobecorp.registry.translation.ConductorTranslationKeys;

import java.util.List;

import static org.unitego.lobecorp.client.conductor.hud.ConductorHudTheme.*;

/// 指挥家 HUD 的 UI 树与布局；自身即根节点，不创建 ModularUI。
public class ConductorHudLayout extends UIElement {
	public static final String MANAGE = "manage";
	public static final String BOTTOM = "bottom";
	public static final String MOVE = "move";
	public static final String ATTACK = "attack";
	public static final String STOP = "stop";
	public static final String ATTACK_MODE = "attack-mode";
	public static final String BEHAVIOR_MODE = "behavior-mode";
	public static final String ACTIVITY_MODE = "activity-mode";
	public static final String TEAM_SELECT = "team-select";
	public static final String ASSIGN = "assign";
	public static final String RELEASE = "release";
	public static final String ROSTER_SEARCH = "roster-search";
	public static final String ROSTER_CLEAR = "roster-clear";
	public static final String ROSTER_QUERY = "roster-query";
	public static final String SKILL_PREFIX = "skill-";
	public static final String SELECTED_COUNT = "selected-count";
	public static final String SKILL_LIST = "skill-list";
	public static final String SKILL_RAIL = "skill-rail";
	public static final String SKILL_SEARCH = "skill-search";
	public static final String SKILL_CLEAR = "skill-clear";
	public static final String SKILL_QUERY = "skill-query";
	public static final String SKILL_TITLE = "skill-title";
	public static final String ROSTER_LIST = "roster-list";
	public static final String ROSTER_PANEL = "roster-panel";
	public static final String ROSTER_TOGGLE = "roster-toggle";
	public static final String SELECTED_LIST = "selected-list";
	public static final String SELECTED_PREFIX = "selected-unit-";
	public static final String SKILL_TOGGLE = "skill-toggle";
	public static final String FOCUS_PORTRAIT = "focus-portrait";
	public static final String FOCUS_DETAILS = "focus-details";
	public static final String FOCUS_EFFECTS = "focus-effects";
	public static final String UNIT_PREFIX = "unit-";
	public static final List<ConductorData.CombatBehavior> BEHAVIOR_OPTIONS = List.of(
			ConductorData.CombatBehavior.ACTIVE, ConductorData.CombatBehavior.PASSIVE, ConductorData.CombatBehavior.NEUTRAL);
	public static final List<ConductorData.ControlMode> ACTIVITY_OPTIONS = List.of(
			ConductorData.ControlMode.COMMAND, ConductorData.ControlMode.SOFT, ConductorData.ControlMode.STANDBY);
	public static final List<ConductorData.AttackState> ATTACK_OPTIONS = List.of(
			ConductorData.AttackState.AUTO, ConductorData.AttackState.MANUAL);

	private final ConductorHudModel model;
	private boolean panelLayoutInitialized;
	private int previousScreenWidth = -1;
	private int previousScreenHeight = -1;
	private boolean rosterHidden;
	private boolean skillsHidden;
	private int focusSize = FOCUS_SIZE;
	private int infoWidth = INFO_WIDTH;

	public ConductorHudLayout(ConductorHudModel model) {
		this.model = model;
		layout(layout -> layout.widthPercent(100).heightPercent(100));
		buildLayout();
		configureIcons();
	}

	public static ConductorData.FormationMode formationMode(String id) {
		return switch (id) {
			case FORMATION_SCATTERED -> ConductorData.FormationMode.SCATTERED;
			case FORMATION_UNIFORM -> ConductorData.FormationMode.UNIFORM;
			default -> ConductorData.FormationMode.FORMATION;
		};
	}

	public static String formationKey(String id) {
		return switch (id) {
			case FORMATION_SCATTERED -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_FORMATION_SCATTERED;
			case FORMATION_UNIFORM -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_FORMATION_UNIFORM;
			default -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_FORMATION_REGULAR;
		};
	}

	private static ScrollerView flatScroller(String id) {
		var scroller = new ScrollerView();
		scroller.setId(id);
		scroller.layout(layout -> layout.widthPercent(100).heightPercent(100));
		scroller.viewPort.layout(layout -> layout.paddingAll(0).minHeight(0).minWidth(0));
		scroller.viewPort.style(style -> style.backgroundTexture(IGuiTexture.EMPTY));
		scroller.getScrollerViewStyle().adaptiveWidth(false).adaptiveHeight(false)
				.verticalScrollDisplay(ScrollDisplay.AUTO)
				.horizontalScrollDisplay(ScrollDisplay.AUTO);
		scroller.verticalScroller.headButton.setDisplay(false);
		scroller.verticalScroller.tailButton.setDisplay(false);
		scroller.horizontalScroller.headButton.setDisplay(false);
		scroller.horizontalScroller.tailButton.setDisplay(false);
		scroller.viewContainer.layout(layout -> layout.gapAll(0));
		scroller.verticalScroller.layout(layout -> layout.width(SCROLLBAR_WIDTH));
		scroller.horizontalScroller.layout(layout -> layout.height(BORDER));
		return scroller;
	}

	private static UIElement panel(String id) {
		var element = new UIElement();
		element.setId(id);
		element.style(style -> style.backgroundTexture(IGuiTexture.EMPTY));
		return element;
	}

	private static Label label(String id) {
		var label = new Label();
		label.setId(id);
		label.layout(layout -> layout.height(TEXT_LINE_HEIGHT).paddingAll(0).flexShrink(0));
		return label;
	}

	public static Button portraitButton(String id, int width, int height) {
		var button = new Button();
		button.setId(id);
		button.noText();
		button.layout(layout -> {
			layout.height(height).paddingAll(0).flexShrink(0);

			if (width > 0) {
				layout.width(width);
			}
		});
		button.buttonStyle(style -> style.baseTexture(IGuiTexture.EMPTY)
				.hoverTexture(IGuiTexture.EMPTY)
				.pressedTexture(IGuiTexture.EMPTY));
		return button;
	}

	public static Component abilityName(IConductorAbility ability) {
		return Component.translatableWithFallback(ability instanceof EntitySkillConductorAbility
				? ConductorTranslationKeys.skillName(ability.id()) : ConductorTranslationKeys.abilityName(ability.id()), ability.id().getPath());
	}

	public static String combatBehaviorKey(ConductorData.CombatBehavior behavior) {
		return switch (behavior) {
			case ACTIVE -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_BEHAVIOR_ACTIVE;
			case PASSIVE -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_BEHAVIOR_PASSIVE;
			case NEUTRAL -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_BEHAVIOR_NEUTRAL;
		};
	}

	public static String behaviorKey(ConductorData.BehaviorState state) {
		return switch (state) {
			case PATROL -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_BEHAVIOR_PATROL;
			case IDLE -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_BEHAVIOR_IDLE;
			case GUARD -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_BEHAVIOR_GUARD;
			case STANDBY -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_BEHAVIOR_STANDBY;
		};
	}

	public static String orderKey(ConductorData.OrderType order) {
		return switch (order) {
			case NONE -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ORDER_NONE;
			case MOVE -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ORDER_MOVE;
			case ATTACK -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ORDER_ATTACK;
			case ATTACK_POINT -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ORDER_ATTACK_POINT;
			case RETURN -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ORDER_RETURN;
			case CLEANUP -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ORDER_CLEANUP;
			case REASSEMBLE -> ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ORDER_REASSEMBLE;
		};
	}

	public boolean rosterHidden() {
		return rosterHidden;
	}

	public boolean skillsHidden() {
		return skillsHidden;
	}

	public int focusSize() {
		return focusSize;
	}

	public int infoWidth() {
		return infoWidth;
	}

	public UIElement element(String id) {
		return selectId(id, UIElement.class).findFirst().orElseThrow();
	}

	public Button button(String id) {
		return selectId(id, Button.class).findFirst().orElseThrow();
	}

	public ScrollerView scroller(String id) {
		return selectId(id, ScrollerView.class).findFirst().orElseThrow();
	}

	private void configureIcons() {
		configureIcon(MOVE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_MOVE);
		configureIcon(ATTACK, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ATTACK);
		configureIcon(STOP, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_STOP);
		configureIcon(MANAGE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_SETTINGS);
		configureIcon(ASSIGN, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ASSIGN);
		configureIcon(RELEASE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_RELEASE);
		configureIcon(ATTACK_MODE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ATTACK_MODE);
		configureIcon(BEHAVIOR_MODE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_BEHAVIOR_MODE);
		configureIcon(ACTIVITY_MODE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ACTIVITY_MODE);
		configureIcon(FORMATION_SCATTERED, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_FORMATION_SCATTERED_DESCRIPTION);
		configureIcon(FORMATION_REGULAR, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_FORMATION_REGULAR_DESCRIPTION);
		configureIcon(FORMATION_UNIFORM, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_FORMATION_UNIFORM_DESCRIPTION);
		configureIcon(ROSTER_CLEAR, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_CLEAR_SEARCH);
		configureIcon(SKILL_CLEAR, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_CLEAR_SEARCH);
		configureIcon(ROSTER_TOGGLE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_TEAM);
		configureIcon(SKILL_TOGGLE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_SKILLS);
		configureIcon(EXIT_CONDUCTOR, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_EXIT);
		configureIcon(CANCEL_MODE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_CANCEL);
		configureIcon(TACTICAL_TOGGLE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_TACTICAL_CONFIG);
		configureIcon(SKILL_PIN, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_PIN);
		configureIcon(SKILL_RESET, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_RESET_PANEL);
		configureIcon(ROSTER_RESET, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_RESET_PANEL);
		configureIcon(SKILL_PREV_PAGE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_PREVIOUS);
		configureIcon(SKILL_NEXT_PAGE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_NEXT);
		configureIcon(SKILL_CAT_ALL, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ALL_SKILLS);
		configureIcon(SKILL_CAT_BASIC, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_TYPE_BASIC);
		configureIcon(SKILL_CAT_ATTACK, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_TYPE_ATTACK);
		configureIcon(SKILL_CAT_SUPPORT, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_TYPE_SUPPORT);
	}

	private void configureIcon(String id, String key) {
		Button button = button(id);
		button.noText();
		model.hints().put(id, Component.translatable(key));
	}

	private void buildLayout() {
		UIElement topBar = buildTopBar();
		UIElement roster = buildRosterPanel();
		UIElement skillPanel = buildSkillPanel();
		UIElement squadPanel = buildSquadPanel();
		UIElement tacticalPanel = buildTacticalPanel();
		UIElement bottom = buildBottomDock();
		addChildren(topBar, bottom, squadPanel, tacticalPanel, roster, skillPanel);
	}

	private UIElement buildTopBar() {
		UIElement topBar = panel(TOP_BAR);
		topBar.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
				.left(EDGE_MARGIN).right(EDGE_MARGIN).top(EDGE_MARGIN).height(TOP_BAR_HEIGHT)
				.flexDirection(FlexDirection.ROW).gapAll(SECTION_GAP));
		Button rosterChip = button(ROSTER_TOGGLE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_TEAM, 114, TOP_BAR_HEIGHT);
		UIElement modeSpacer = new UIElement();
		modeSpacer.setAllowHitTest(false);
		modeSpacer.layout(layout -> layout.width(0).minWidth(0).flexGrow(1).heightPercent(100));
		Button cancel = button(CANCEL_MODE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_CANCEL, 34, TOP_BAR_HEIGHT);
		Button manage = button(MANAGE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_SETTINGS, 34, TOP_BAR_HEIGHT);
		Button exit = button(EXIT_CONDUCTOR, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_EXIT, 42, TOP_BAR_HEIGHT);
		topBar.addChildren(rosterChip, modeSpacer, cancel, manage, exit);
		return topBar;
	}

	private UIElement buildRosterPanel() {
		UIElement roster = panel(ROSTER_PANEL);
		roster.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
				.left(EDGE_MARGIN).top(TOP_BAR_HEIGHT + EDGE_MARGIN * 2)
				.width(DEFAULT_ROSTER_PANEL_WIDTH).height(DEFAULT_ROSTER_PANEL_HEIGHT)
				.paddingAll(SECTION_PADDING).flexDirection(FlexDirection.COLUMN).gapAll(SECTION_GAP));
		var heading = new UIElement();
		heading.layout(layout -> layout.widthPercent(100).height(PANEL_HEADER_HEIGHT)
				.flexDirection(FlexDirection.ROW).gapAll(BUTTON_GAP));
		Button team = button(TEAM_SELECT, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_TEAM, 0, PANEL_HEADER_HEIGHT);
		team.layout(layout -> layout.flexGrow(1).minWidth(0));
		Button reset = button(ROSTER_RESET, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_RESET_PANEL, 28, PANEL_HEADER_HEIGHT);
		heading.addChildren(team, reset);
		var teamActions = new UIElement();
		teamActions.layout(layout -> layout.widthPercent(100).height(16)
				.flexDirection(FlexDirection.ROW).gapAll(BUTTON_GAP));
		Button assign = button(ASSIGN, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ASSIGN, 0, 16);
		assign.layout(layout -> layout.width(0).minWidth(0).flexGrow(1));
		Button release = button(RELEASE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_RELEASE, 0, 16);
		release.layout(layout -> layout.width(0).minWidth(0).flexGrow(1));
		teamActions.addChildren(assign, release);
		ScrollerView rosterList = flatScroller(ROSTER_LIST);
		rosterList.layout(layout -> layout.height(0).minHeight(0).flexGrow(1));
		roster.addChildren(heading, teamActions, label(SELECTED_COUNT),
				searchRow(ROSTER_SEARCH, ROSTER_QUERY, ROSTER_CLEAR), rosterList);
		return roster;
	}

	private UIElement buildSkillPanel() {
		UIElement rail = panel(SKILL_RAIL);
		rail.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
				.left(DEFAULT_ROSTER_PANEL_WIDTH + SECTION_GAP * 2).top(TOP_BAR_HEIGHT + EDGE_MARGIN * 2)
				.width(DEFAULT_SKILL_PANEL_WIDTH).height(DEFAULT_SKILL_PANEL_HEIGHT)
				.paddingAll(SECTION_PADDING).flexDirection(FlexDirection.COLUMN).gapAll(BUTTON_GAP));
		var heading = new UIElement();
		heading.layout(layout -> layout.widthPercent(100).height(PANEL_HEADER_HEIGHT)
				.flexDirection(FlexDirection.ROW).gapAll(BUTTON_GAP));
		Label skillTitle = label(SKILL_TITLE);
		skillTitle.layout(layout -> layout.flexGrow(1).minWidth(0).height(PANEL_HEADER_HEIGHT));
		skillTitle.setText(Component.translatable(ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_SKILLS));
		Button pin = button(SKILL_PIN, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_PIN, 28, PANEL_HEADER_HEIGHT);
		Button reset = button(SKILL_RESET, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_RESET_PANEL, 28, PANEL_HEADER_HEIGHT);
		heading.addChildren(skillTitle, pin, reset);
		var cats = new UIElement();
		cats.layout(layout -> layout.widthPercent(100).height(16).flexDirection(FlexDirection.ROW).gapAll(1));
		for (String id : List.of(SKILL_CAT_ALL, SKILL_CAT_BASIC, SKILL_CAT_ATTACK, SKILL_CAT_SUPPORT)) {
			Button cat = button(id, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ALL_SKILLS, 0, 16);
			cat.layout(layout -> layout.width(0).minWidth(0).flexGrow(1));
			cats.addChild(cat);
		}
		ScrollerView skills = flatScroller(SKILL_LIST);
		skills.layout(layout -> layout.height(0).minHeight(0).flexGrow(1));
		rail.addChildren(heading, cats, searchRow(SKILL_SEARCH, SKILL_QUERY, SKILL_CLEAR), skills);
		return rail;
	}

	private UIElement buildSquadPanel() {
		UIElement squad = panel(SQUAD_PANEL);
		squad.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
				.left(EDGE_MARGIN).bottom(COMPACT_DOCK_HEIGHT + EDGE_MARGIN + SECTION_GAP)
				.width(260).height(CARD_SIZE + SECTION_PADDING * 2 + BORDER * 2)
				.paddingAll(SECTION_PADDING));
		ScrollerView selected = flatScroller(SELECTED_LIST);
		selected.layout(layout -> layout.widthPercent(100).heightPercent(100));
		selected.viewPort.layout(layout -> layout.paddingAll(SELECTED_PADDING));
		squad.addChild(selected);
		return squad;
	}

	private UIElement buildTacticalPanel() {
		UIElement tactical = panel(TACTICAL_PANEL);
		tactical.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
				.right(EDGE_MARGIN).bottom(COMPACT_DOCK_HEIGHT + EDGE_MARGIN + SECTION_GAP)
				.width(214).height(92).paddingAll(SECTION_PADDING)
				.flexDirection(FlexDirection.COLUMN).gapAll(BUTTON_GAP));
		for (String id : List.of(BEHAVIOR_MODE, ACTIVITY_MODE, ATTACK_MODE)) {
			Button selector = button(id, ATTACK_MODE.equals(id) ? ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ATTACK_MODE
					: ACTIVITY_MODE.equals(id) ? ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ACTIVITY_MODE
					: ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_BEHAVIOR_MODE, 0, 18);
			selector.layout(layout -> layout.widthPercent(100).flexShrink(0));
			tactical.addChild(selector);
		}
		var formationRow = new UIElement();
		formationRow.layout(layout -> layout.widthPercent(100).height(18).flexDirection(FlexDirection.ROW).gapAll(1));
		for (String id : List.of(FORMATION_SCATTERED, FORMATION_REGULAR, FORMATION_UNIFORM)) {
			Button option = button(id, formationKey(id), 0, 18);
			option.layout(layout -> layout.width(0).minWidth(0).flexGrow(1));
			formationRow.addChild(option);
		}
		tactical.addChild(formationRow);
		return tactical;
	}

	private UIElement buildBottomDock() {
		UIElement bottom = panel(BOTTOM);
		bottom.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
				.left(EDGE_MARGIN).bottom(EDGE_MARGIN).width(COMPACT_DOCK_MAX_WIDTH).height(COMPACT_DOCK_HEIGHT)
				.paddingAll(SECTION_PADDING).flexDirection(FlexDirection.ROW).gapAll(SECTION_GAP));
		var current = new UIElement();
		current.layout(layout -> layout.width(156).heightPercent(100).flexShrink(0)
				.flexDirection(FlexDirection.ROW).gapAll(SECTION_GAP));
		UIElement portrait = panel(FOCUS_PORTRAIT);
		portrait.layout(layout -> layout.width(44).height(44).flexShrink(0));
		var info = new UIElement();
		info.setId(FOCUS_INFO);
		info.layout(layout -> layout.width(0).minWidth(0).flexGrow(1).heightPercent(100).flexDirection(FlexDirection.COLUMN));
		for (String id : List.of(FOCUS_DETAILS, FOCUS_EFFECTS)) {
			ScrollerView section = flatScroller(id);
			section.layout(layout -> layout.heightPercent((float) PERCENT / FOCUS_INFO_SECTIONS).minHeight(0).flexShrink(0));
			section.getScrollerViewStyle().mode(ScrollerMode.BOTH);
			section.viewContainer.layout(layout -> layout.flexShrink(0));
			section.horizontalScroller.layout(layout -> layout.height(SCROLLBAR_WIDTH));
			info.addChild(section);
		}
		current.addChildren(portrait, info);

		var skillZone = new UIElement();
		skillZone.layout(layout -> layout.width(0).minWidth(0).flexGrow(1).heightPercent(100)
				.flexDirection(FlexDirection.COLUMN).gapAll(BUTTON_GAP));
		var quickRow = new UIElement();
		quickRow.layout(layout -> layout.widthPercent(100).height(QUICK_SKILL_SIZE)
				.flexDirection(FlexDirection.ROW).gapAll(BUTTON_GAP));
		for (int index = 0; index < QUICK_SKILL_COUNT; index++) {
			Button slot = button(QUICK_SKILL_PREFIX + index, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_SKILLS, QUICK_SKILL_SIZE, QUICK_SKILL_SIZE);
			quickRow.addChild(slot);
		}
		Button skillToggle = button(SKILL_TOGGLE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_SKILLS, 36, QUICK_SKILL_SIZE);
		quickRow.addChild(skillToggle);
		var pageRow = new UIElement();
		pageRow.layout(layout -> layout.widthPercent(100).height(14).flexDirection(FlexDirection.ROW).gapAll(BUTTON_GAP));
		UIElement pageSpacer = new UIElement();
		pageSpacer.setAllowHitTest(false);
		pageSpacer.layout(layout -> layout.width(0).minWidth(0).flexGrow(1));
		pageRow.addChildren(pageSpacer,
				button(SKILL_PREV_PAGE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_PREVIOUS, 16, 14),
				button(SKILL_NEXT_PAGE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_NEXT, 16, 14));
		skillZone.addChildren(quickRow, pageRow);

		var commands = new UIElement();
		commands.layout(layout -> layout.width(142).heightPercent(100).flexShrink(0)
				.flexDirection(FlexDirection.COLUMN).gapAll(BUTTON_GAP));
		var orderRow = new UIElement();
		orderRow.layout(layout -> layout.widthPercent(100).height(22).flexDirection(FlexDirection.ROW).gapAll(BUTTON_GAP));
		Button move = button(MOVE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_MOVE, 0, 22);
		move.layout(layout -> layout.width(0).minWidth(0).flexGrow(1));
		Button attack = button(ATTACK, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_ATTACK, 0, 22);
		attack.layout(layout -> layout.width(0).minWidth(0).flexGrow(1));
		Button stop = button(STOP, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_STOP, 36, 22);
		orderRow.addChildren(move, attack, stop);
		Button tacticalToggle = button(TACTICAL_TOGGLE, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_TACTICAL_CONFIG, 0, 18);
		tacticalToggle.layout(layout -> layout.widthPercent(100).flexShrink(0));
		commands.addChildren(orderRow, tacticalToggle);

		bottom.addChildren(current, skillZone, commands);
		return bottom;
	}

	private UIElement searchRow(String id, String queryId, String clearId) {
		UIElement row = panel(id);
		row.layout(layout -> layout.widthPercent(100).height(SEARCH_HEIGHT).flexShrink(0)
				.flexDirection(FlexDirection.ROW).paddingAll(BORDER).gapAll(BUTTON_GAP));
		Label query = label(queryId);
		query.layout(layout -> layout.width(0).minWidth(0).flexGrow(1));
		row.addChildren(query, button(clearId, ConductorTranslationKeys.SCREEN_LOBECORP_CONDUCTOR_CLEAR_SEARCH, SEARCH_ICON_SIZE, SEARCH_ICON_SIZE));
		return row;
	}

	private Button button(String id, String key, int width, int height) {
		var button = new Button();
		button.setId(id);
		button.noText();
		model.hints().put(id, Component.translatable(key));
		button.layout(layout -> layout.width(width).height(height).paddingAll(0).flexShrink(0));
		button.buttonStyle(style -> style.baseTexture(IGuiTexture.EMPTY)
				.hoverTexture(IGuiTexture.EMPTY)
				.pressedTexture(IGuiTexture.EMPTY));
		return button;
	}

	/// 按当前窗口尺寸、折叠状态与拖拽偏好更新面板槽位；只读模型状态。
	public void updateLayout() {
		Minecraft minecraft = Minecraft.getInstance();
		int width = minecraft.getWindow().getGuiScaledWidth();
		int height = minecraft.getWindow().getGuiScaledHeight();
		rosterHidden = model.rosterCollapsed();
		skillsHidden = model.skillsCollapsed();
		element(ROSTER_PANEL).setDisplay(!rosterHidden);
		element(SKILL_RAIL).setDisplay(!skillsHidden);
		element(TACTICAL_PANEL).setDisplay(model.tacticalOpen());
		element(SQUAD_PANEL).setDisplay(model.squadOpen());

		int dockWidth = Math.max(260, Math.min(COMPACT_DOCK_MAX_WIDTH, width - EDGE_MARGIN * 2));
		int dockLeft = Math.max(EDGE_MARGIN, (width - dockWidth) / 2);
		int dockHeight = COMPACT_DOCK_HEIGHT;
		element(BOTTOM).layout(layout -> layout.left(dockLeft).bottom(EDGE_MARGIN).width(dockWidth).height(dockHeight));

		int squadWidth = Math.min(dockWidth, 260);
		element(SQUAD_PANEL).layout(layout -> layout.left(dockLeft).bottom(dockHeight + EDGE_MARGIN + SECTION_GAP).width(squadWidth));
		int tacticalRight = Math.max(EDGE_MARGIN, width - (dockLeft + dockWidth));
		element(TACTICAL_PANEL).layout(layout -> layout.right(tacticalRight).bottom(dockHeight + EDGE_MARGIN + SECTION_GAP));

		applyFloatingPanelBounds(ROSTER_PANEL, width, height,
				model.preferences().rosterPanelX, model.preferences().rosterPanelY,
				model.preferences().rosterPanelWidth, model.preferences().rosterPanelHeight,
				EDGE_MARGIN, TOP_BAR_HEIGHT + EDGE_MARGIN * 2, DEFAULT_ROSTER_PANEL_WIDTH, DEFAULT_ROSTER_PANEL_HEIGHT);
		applyFloatingPanelBounds(SKILL_RAIL, width, height,
				model.preferences().skillPanelX, model.preferences().skillPanelY,
				model.preferences().skillPanelWidth, model.preferences().skillPanelHeight,
				Math.max(EDGE_MARGIN, (width - DEFAULT_SKILL_PANEL_WIDTH) / 2),
				Math.max(TOP_BAR_HEIGHT + EDGE_MARGIN * 2, height - dockHeight - EDGE_MARGIN * 2 - DEFAULT_SKILL_PANEL_HEIGHT),
				DEFAULT_SKILL_PANEL_WIDTH, DEFAULT_SKILL_PANEL_HEIGHT);

		if (!panelLayoutInitialized || width != previousScreenWidth || height != previousScreenHeight) {
			focusSize = 44;
			infoWidth = Math.max(0, 156 - focusSize - SECTION_GAP);
			element(FOCUS_PORTRAIT).layout(layout -> layout.width(focusSize).height(focusSize));
			element(FOCUS_INFO).layout(layout -> layout.width(infoWidth).height(focusSize));
			previousScreenWidth = width;
			previousScreenHeight = height;
			panelLayoutInitialized = true;
		}

		element(FOCUS_INFO).setDisplay(infoWidth >= 60);
	}

	private void applyFloatingPanelBounds(String panelId, int screenW, int screenH,
	                                      int prefX, int prefY, int prefW, int prefH,
	                                      int defaultX, int defaultY, int defaultW, int defaultH) {
		int maxW = Math.max(PANEL_MIN_WIDTH, screenW - EDGE_MARGIN * 2);
		int maxH = Math.max(PANEL_MIN_HEIGHT, screenH - TOP_BAR_HEIGHT - COMPACT_DOCK_HEIGHT - EDGE_MARGIN * 4);
		int panelW = Math.clamp(prefW > 0 ? prefW : defaultW, PANEL_MIN_WIDTH, maxW);
		int panelH = Math.clamp(prefH > 0 ? prefH : defaultH, PANEL_MIN_HEIGHT, maxH);
		int panelX = Math.clamp(prefX >= 0 ? prefX : defaultX, EDGE_MARGIN, Math.max(EDGE_MARGIN, screenW - panelW - EDGE_MARGIN));
		int panelY = Math.clamp(prefY >= 0 ? prefY : defaultY, TOP_BAR_HEIGHT + EDGE_MARGIN,
				Math.max(TOP_BAR_HEIGHT + EDGE_MARGIN, screenH - panelH - EDGE_MARGIN));
		element(panelId).layout(layout -> layout.left(panelX).top(panelY).width(panelW).height(panelH));
	}

	/// 清除布局缓存的屏幕尺寸与面板状态，用于会话重建。
	public void clearTransient() {
		panelLayoutInitialized = false;
		previousScreenWidth = -1;
		previousScreenHeight = -1;
		// model.clearTransient 会清空全部提示；静态按钮提示只在这里重建，动态选择提示仍由渲染阶段刷新。
		configureIcons();
	}
}
