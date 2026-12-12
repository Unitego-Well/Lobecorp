package org.unitego.lobecorp.client.containment;

import com.lowdragmc.lowdraglib2.gui.holder.ModularUIScreen;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.data.ScrollDisplay;
import com.lowdragmc.lowdraglib2.gui.ui.data.ScrollerMode;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ScrollerView;
import com.lowdragmc.lowdraglib2.math.Size;
import dev.vfyjxf.taffy.style.FlexDirection;
import net.minecraft.network.chat.Component;
import org.unitego.lobecorp.client.gui.style.SlateTechStyle;

import java.util.function.Consumer;

public class ContainmentPanel extends ModularUIScreen {
	private static final int WIDTH = 360;
	private static final int HEIGHT = 252;
	private static final int MARGIN = 24;

	private final ScrollerView content;

	private ContainmentPanel(UIElement root, ScrollerView content, Component title) {
		super(ModularUI.of(SlateTechStyle.ui(root, size -> Size.of(
				Math.max(1, Math.min(WIDTH, size.width - MARGIN)),
				Math.max(1, Math.min(HEIGHT, size.height - MARGIN))))), title);
		this.content = content;
	}

	public static ContainmentPanel create(Component title) {
		var root = new UIElement();
		root.addClass(SlateTechStyle.SHELL);
		root.layout(layout -> layout.widthPercent(100).heightPercent(100)
				.flexDirection(FlexDirection.COLUMN).paddingAll(10).gapAll(6));
		var top = new UIElement();
		top.addClass(SlateTechStyle.TOPBAR);
		var heading = label(title);
		heading.addClass(SlateTechStyle.TEXT_ACCENT);
		top.addChild(heading);
		root.addChild(top);

		var content = new ScrollerView();
		content.layout(layout -> layout.widthPercent(100).height(0).flexGrow(1).flexShrink(1));
		content.getScrollerViewStyle().mode(ScrollerMode.VERTICAL).adaptiveWidth(false).adaptiveHeight(false)
				.verticalScrollDisplay(ScrollDisplay.AUTO).horizontalScrollDisplay(ScrollDisplay.NEVER);
		content.viewPort.layout(layout -> layout.paddingAll(6));
		content.viewPort.addClass(SlateTechStyle.CANVAS);
		content.viewContainer.layout(layout -> layout.flexDirection(FlexDirection.COLUMN).gapAll(4));
		root.addChild(content);
		return new ContainmentPanel(root, content, title);
	}

	public void replaceContent(Consumer<UIElement> populate) {
		content.viewContainer.clearAllChildren();
		populate.accept(content.viewContainer);
	}

	public static Label label(Component text) {
		var label = new Label();
		label.addClass(SlateTechStyle.TEXT_PRIMARY);
		label.setText(text);
		label.layout(layout -> layout.height(16).paddingAll(2).flexShrink(0));
		return label;
	}

	public static Button button(Component text, Runnable action) {
		var button = new Button();
		button.addClass(SlateTechStyle.CONFIRM_BUTTON);
		button.setText(text);
		button.layout(layout -> layout.widthPercent(100).height(22).flexShrink(0));
		button.setOnClick(_ -> action.run());
		return button;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
