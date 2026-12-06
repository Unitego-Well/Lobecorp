package org.unitego.lobecorp.client.containment;

import com.lowdragmc.lowdraglib2.gui.texture.ColorRectTexture;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import dev.vfyjxf.taffy.style.FlexDirection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.hud.HudLayerManager;
import org.unitego.lobecorp.client.hud.host.HudHost;
import org.unitego.lobecorp.registry.translation.ContainmentUiTranslationKeys;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.containment.work.WorkSnapshot;

public class ContainmentWorkHud {
	private static final Identifier ID = Lobecorp.id("containment_work");
	private static final int PANEL_COLOR = 0xCC172221;
	private static final int PANEL_WIDTH = 272;

	public static void register(RegisterGuiLayersEvent event) {
		var manager = HudLayerManager.INSTANCE;
		manager.register(ID, ContainmentWorkHud::visible, ContainmentWorkHud::create, ContainmentClient::clear);
		event.registerAbove(VanillaGuiLayers.CROSSHAIR, ID, manager.layer(ID));
	}

	private static boolean visible() {
		var minecraft = Minecraft.getInstance();
		return ContainmentClient.work() != null && minecraft.screen == null && !minecraft.options.hideGui;
	}

	private static HudHost create() {
		var panel = new UIElement();
		panel.layout(layout -> layout.width(PANEL_WIDTH).marginTop(12).marginLeft(12).paddingAll(4)
				.flexDirection(FlexDirection.COLUMN));
		panel.style(style -> style.backgroundTexture(new ColorRectTexture(PANEL_COLOR)));
		var progress = new Label();
		var timing = new Label();
		var hint = new Label();
		var target = new Label();
		panel.addChildren(progress, timing, hint, target);
		return new HudHost(panel, frame -> {
			var state = ContainmentClient.work();
			if (state != null && frame.player() != null) {
				update(state, frame.player(), progress, timing, hint, target);
			}
		}, () -> {
		});
	}

	private static void update(WorkSnapshot state, LocalPlayer player, Label progress, Label timing, Label hint, Label target) {
		var workName = Component.translatable(ContainmentUiTranslationKeys.workType(state.workType()));
		boolean active = state.phase() == WorkSnapshot.Phase.ACTIVE;
		progress.setText(state.phase() == WorkSnapshot.Phase.QUEUED
				? Component.translatable(ContainmentUiTranslationKeys.WORK_QUEUED, workName)
				: Component.translatable(ContainmentUiTranslationKeys.WORK_PROGRESS, workName,
						state.positiveBoxes(), state.negativeBoxes(), state.totalBoxes()));
		var position = state.target().orElse(null);
		timing.setDisplay(active && state.durationTicks() > 0);
		if (active && state.durationTicks() > 0) {
			long elapsed = ContainmentClient.workElapsedTicks(state, player.tickCount);
			int percentage = (int) Math.clamp(100L * elapsed / state.durationTicks(), 0, 100);
			timing.setText(Component.translatable(state.paused() ? ContainmentUiTranslationKeys.WORK_PAUSED
					: ContainmentUiTranslationKeys.WORK_TIMING, percentage));
		}
		boolean finished = !active && state.phase() != WorkSnapshot.Phase.QUEUED;
		hint.setDisplay(finished || active && !state.paused() && state.opportunity() >= 0);
		hint.setText(finished ? result(state)
				: Component.translatable(instruction(state.workType()), ContainmentKeys.workKeyText()));
		target.setDisplay(active && !state.paused() && position != null);
		if (active && !state.paused() && position != null) {
			target.setText(targetText(player, position));
		}
	}

	private static Component result(WorkSnapshot work) {
		var ending = Component.translatable(switch (work.phase()) {
			case COMPLETED -> ContainmentUiTranslationKeys.WORK_COMPLETED;
			case LEFT -> ContainmentUiTranslationKeys.WORK_LEFT;
			case DIED -> ContainmentUiTranslationKeys.WORK_DIED;
			case SHIFT_ENDED -> ContainmentUiTranslationKeys.WORK_SHIFT_ENDED;
			case CANCELLED, ACTIVE, QUEUED -> ContainmentUiTranslationKeys.WORK_CANCELLED;
		});
		return work.grade().<Component>map(grade -> Component.translatable(ContainmentUiTranslationKeys.WORK_GRADE,
				ending, Component.translatable(switch (grade) {
					case GOOD -> ContainmentUiTranslationKeys.GRADE_GOOD;
					case NORMAL -> ContainmentUiTranslationKeys.GRADE_NORMAL;
					case BAD -> ContainmentUiTranslationKeys.GRADE_BAD;
				}))).orElse(ending);
	}

	private static Component targetText(LocalPlayer player, BlockPos position) {
		var offset = position.getCenter().subtract(player.getEyePosition());
		var look = player.getViewVector(1);
		double side = look.z * offset.x - look.x * offset.z;
		double alignment = offset.normalize().dot(look);
		String direction = alignment > 0.9 ? ContainmentUiTranslationKeys.TARGET_AHEAD
				: alignment < -0.7 ? ContainmentUiTranslationKeys.TARGET_BEHIND
				: side > 0 ? ContainmentUiTranslationKeys.TARGET_LEFT : ContainmentUiTranslationKeys.TARGET_RIGHT;
		return Component.translatable(ContainmentUiTranslationKeys.WORK_TARGET, Component.translatable(direction),
				position.getX(), position.getY(), position.getZ(), Math.round(offset.length()));
	}

	private static String instruction(WorkType type) {
		return switch (type) {
			case INSTINCT -> ContainmentUiTranslationKeys.WORK_INSTINCT;
			case INSIGHT -> ContainmentUiTranslationKeys.WORK_INSIGHT;
			case ATTACHMENT -> ContainmentUiTranslationKeys.WORK_ATTACHMENT;
			case REPRESSION -> ContainmentUiTranslationKeys.WORK_REPRESSION;
		};
	}
}
