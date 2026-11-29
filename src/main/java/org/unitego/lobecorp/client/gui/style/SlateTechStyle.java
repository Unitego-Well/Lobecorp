package org.unitego.lobecorp.client.gui.style;

import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.style.Stylesheet;
import com.lowdragmc.lowdraglib2.gui.ui.style.StylesheetManager;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;

import java.util.List;

/// Slate Tech 风格的 LDLib2 样式表、类名与调色板常量入口。
///
/// 对应资源样式表 `lobecorp:lss/slate_tech.lss` 与 9-slice 像素图集 `lobecorp:textures/gui/slate_tech.png`，
/// 供 Java 代码与 XML 界面直接复用，避免硬编码资源路径和样式类名。
public interface SlateTechStyle {
	/// 资源包加载的 LSS 样式表标识。
	Identifier STYLESHEET = Lobecorp.id("lss/slate_tech.lss");
	/// 9-slice 像素切面图集标识。
	Identifier TEXTURE = Lobecorp.id("textures/gui/slate_tech.png");

	/// 根框架容器类名（深底与间距）。
	String SHELL = "st-shell";
	/// 主内容画布类名。
	String CANVAS = "st-canvas";
	/// 顶部栏位容器类名。
	String TOPBAR = "st-topbar";
	/// 左侧导航栏容器类名。
	String SIDEBAR = "st-sidebar";
	/// 区块分组面板类名。
	String SECTION = "st-section";
	/// 立体列表卡片类名。
	String CARD = "st-card";
	/// 选中态卡片类名（蓝青高亮描边）。
	String CARD_SELECTED = "st-card-selected";
	/// 深凹槽容器类名（公式区、内嵌预览或输入背景）。
	String WELL = "st-well";
	/// 悬浮信息卡容器类名。
	String TOOLTIP = "st-tooltip";
	/// 水平 1px 分隔线类名。
	String DIVIDER = "st-divider";

	/// 侧栏导航项类名。
	String NAV_ITEM = "st-nav-item";
	/// 激活态侧栏导航项类名。
	String NAV_ITEM_ACTIVE = "st-nav-item-active";
	/// 筛选芯片类名。
	String CHIP = "st-chip";
	/// 选中态筛选芯片类名。
	String CHIP_ACTIVE = "st-chip-active";
	/// 分类树行容器类名。
	String TREE_ROW = "st-tree-row";
	/// 选中态分类树行类名。
	String TREE_ROW_SELECTED = "st-tree-row-selected";
	/// 16x16 紧凑图标按钮类名。
	String ICON_BUTTON = "st-icon-btn";
	/// 绿色主操作确认按钮类名。
	String CONFIRM_BUTTON = "st-btn-confirm";
	/// 红色危险拒绝按钮类名。
	String REJECT_BUTTON = "st-btn-reject";
	/// 琥珀色能量/警告进度条修饰类名。
	String PROGRESS_WARN = "st-progress-warn";

	/// 蓝色信息徽章类名。
	String BADGE_INFO = "st-badge-info";
	/// 绿色成功/可运行徽章类名。
	String BADGE_SUCCESS = "st-badge-success";
	/// 琥珀色警告/倍率徽章类名。
	String BADGE_WARN = "st-badge-warn";
	/// 青色耗时/数值徽章类名。
	String BADGE_CYAN = "st-badge-cyan";
	/// 紫色标签/投影徽章类名。
	String BADGE_PURPLE = "st-badge-purple";
	/// 红色移除/错误徽章类名。
	String BADGE_DANGER = "st-badge-danger";

	/// 蓝色管线边框块类名。
	String CALLOUT_INFO = "st-callout-info";
	/// 绿色管线边框块类名。
	String CALLOUT_SUCCESS = "st-callout-success";
	/// 琥珀色管线边框块类名。
	String CALLOUT_WARN = "st-callout-warn";
	/// 青色管线边框块类名。
	String CALLOUT_CYAN = "st-callout-cyan";
	/// 紫色管线边框块类名。
	String CALLOUT_PURPLE = "st-callout-purple";
	/// 红色管线边框块类名。
	String CALLOUT_DANGER = "st-callout-danger";

	/// 主文字颜色工具类名。
	String TEXT_PRIMARY = "st-text-primary";
	/// 次级文字颜色工具类名。
	String TEXT_SECONDARY = "st-text-secondary";
	/// 弱化说明文字颜色工具类名。
	String TEXT_MUTED = "st-text-muted";
	/// 主强调蓝文字工具类名。
	String TEXT_ACCENT = "st-text-accent";
	/// 成功绿文字工具类名。
	String TEXT_SUCCESS = "st-text-success";
	/// 警告琥珀文字工具类名。
	String TEXT_WARN = "st-text-warn";
	/// 青色数值文字工具类名。
	String TEXT_CYAN = "st-text-cyan";
	/// 紫罗兰文字工具类名。
	String TEXT_PURPLE = "st-text-purple";
	/// 危险红文字工具类名。
	String TEXT_DANGER = "st-text-danger";

	/// 外框暗线色（ARGB）。
	int COLOR_OUTER_BORDER = 0xFF14171E;
	/// 深层画布底色（ARGB）。
	int COLOR_BG_DEEP = 0xFF1E232D;
	/// 深凹槽底色（ARGB）。
	int COLOR_WELL = 0xFF222834;
	/// 内容区背景色（ARGB）。
	int COLOR_CANVAS = 0xFF232833;
	/// 顶栏与侧栏底色（ARGB）。
	int COLOR_BAR = 0xFF292F3B;
	/// 常规面板底色（ARGB）。
	int COLOR_PANEL = 0xFF2B313E;
	/// 列表卡片底色（ARGB）。
	int COLOR_CARD = 0xFF343B4A;
	/// 选中态与高亮底色（ARGB）。
	int COLOR_SELECTED = 0xFF3B4659;
	/// 默认按钮填充色（ARGB）。
	int COLOR_CONTROL = 0xFF434C5E;
	/// 常规高光内边色（ARGB）。
	int COLOR_RIM = 0xFF4E586D;
	/// 按钮顶部强高光边色（ARGB）。
	int COLOR_RIM_STRONG = 0xFF626E87;
	/// 主文字颜色（ARGB）。
	int COLOR_TEXT_PRIMARY = 0xFFEFF2F7;
	/// 次级文字颜色（ARGB）。
	int COLOR_TEXT_SECONDARY = 0xFFC7D1DD;
	/// 弱化与占位文字颜色（ARGB）。
	int COLOR_TEXT_MUTED = 0xFF99A6BA;
	/// 主强调蓝（ARGB）。
	int COLOR_ACCENT = 0xFF63BCFC;
	/// 成功绿文字与高亮色（ARGB）。
	int COLOR_SUCCESS = 0xFF55D889;
	/// 确认按钮绿色主体填充（ARGB）。
	int COLOR_SUCCESS_FILL = 0xFF2F7D38;
	/// 警告/能量琥珀色（ARGB）。
	int COLOR_WARN = 0xFFF6BD4B;
	/// 耗时/数值青色（ARGB）。
	int COLOR_CYAN = 0xFF59CEF2;
	/// 投影/标签紫罗兰色（ARGB）。
	int COLOR_PURPLE = 0xFFC9A6FC;
	/// 移除/错误危险红色（ARGB）。
	int COLOR_DANGER = 0xFFFF858E;

	/// 返回当前资源管理器已加载的 Slate Tech 样式表；未加载时回退为空样式表。
	static Stylesheet stylesheet() {
		return StylesheetManager.INSTANCE.getStylesheetSafe(STYLESHEET);
	}

	/// 使用 Slate Tech 样式表构建 [UI] 实例。
	static UI ui(UIElement rootElement) {
		return UI.of(rootElement, stylesheet());
	}

	/// 使用 Slate Tech 样式表并附带动态尺寸提供器构建 [UI] 实例。
	static UI ui(UIElement rootElement, UI.DynamicSizeProvider dynamicSize) {
		return UI.of(rootElement, List.of(stylesheet()), dynamicSize);
	}
}
