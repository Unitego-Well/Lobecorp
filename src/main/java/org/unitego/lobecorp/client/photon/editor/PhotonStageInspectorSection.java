package org.unitego.lobecorp.client.photon.editor;

import com.lowdragmc.lowdraglib2.configurator.ui.ConfiguratorGroup;
import com.lowdragmc.lowdraglib2.configurator.ui.NumberConfigurator;
import com.lowdragmc.lowdraglib2.configurator.ui.SelectorConfigurator;
import com.lowdragmc.lowdraglib2.configurator.ui.StringConfigurator;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import dev.vfyjxf.taffy.style.FlexDirection;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import org.unitego.lobecorp.config.photon.playback.PhotonNamedLibrary;
import org.unitego.lobecorp.util.photon.playback.PhotonStageTagUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/// 阶段演出（入场/持续/退场）与泛光曲线/参数绑定的可视化检视区，直接读写正式阶段扩展块。
final class PhotonStageInspectorSection {

	private static final String NONE = "";
	private static final String DEFAULT_BLOOM_TARGET = "bloom";

	private PhotonStageInspectorSection() {
	}

	static void attach(UIElement parent, UUID definitionId, Supplier<PhotonNamedLibrary> librarySupplier,
	                   Supplier<CompoundTag> rawDefinitionSupplier, Consumer<CompoundTag> stageWriter,
	                   Consumer<UUID> openTimeline, Consumer<String> errorReporter) {
		var rawDefinition = rawDefinitionSupplier.get();
		boolean unknownVersion = rawDefinition.contains(PhotonStageTagUtil.FIELD)
				&& PhotonStageTagUtil.read(rawDefinition) == null;

		var group = new ConfiguratorGroup("阶段演出", false);
		group.layout(layout -> layout.widthPercent(100).flexShrink(0));
		if (unknownVersion) {
			group.configuratorContainer(container -> {
				var notice = new StringConfigurator("状态", () -> "未知高版本阶段数据（只读保留）", _ -> {},
						"未知高版本阶段数据（只读保留）", false);
				notice.layout(layout -> layout.widthPercent(100).flexShrink(0));
				container.addChild(notice);
			});
			parent.addChild(group);
			return;
		}

		var library = librarySupplier.get();
		var animationChoices = new ArrayList<String>();
		animationChoices.add(NONE);
		for (var anim : library.animations()) {
			animationChoices.add(anim.id().toString());
		}

		group.configuratorContainer(container -> {
			addPhaseSlot(container, "入场片段 (enter)", "enter", animationChoices, librarySupplier,
					rawDefinitionSupplier, stageWriter, openTimeline, errorReporter);
			addPhaseSlot(container, "持续片段 (loop)", "loop", animationChoices, librarySupplier,
					rawDefinitionSupplier, stageWriter, openTimeline, errorReporter);
			addPhaseSlot(container, "退场片段 (exit)", "exit", animationChoices, librarySupplier,
					rawDefinitionSupplier, stageWriter, openTimeline, errorReporter);

			var bloomTarget = new StringConfigurator("泛光目标",
					() -> readBloomTarget(rawDefinitionSupplier.get()),
					value -> mutateStage(rawDefinitionSupplier, stageWriter, errorReporter, stage -> {
						String trimmed = value == null ? "" : value.trim();
						if (trimmed.isEmpty()) {
							stage.remove("bloom");
						} else {
							var bloom = stage.getCompoundOrEmpty("bloom").copy();
							bloom.putString("target", trimmed);
							stage.put("bloom", bloom);
						}
					}),
					readBloomTarget(rawDefinition), false);
			bloomTarget.layout(layout -> layout.widthPercent(100).flexShrink(0));
			container.addChild(bloomTarget);

			addBloomPhaseRow(container, "入场泛光", "enter", rawDefinitionSupplier, stageWriter, errorReporter);
			addBloomPhaseRow(container, "持续泛光", "loop", rawDefinitionSupplier, stageWriter, errorReporter);
			addBloomPhaseRow(container, "退场泛光(保留比)", "exit", rawDefinitionSupplier, stageWriter, errorReporter);
		});

		parent.addChild(group);
	}

	private static void addPhaseSlot(UIElement container, String label, String slotKey, List<String> choices,
	                                 Supplier<PhotonNamedLibrary> librarySupplier,
	                                 Supplier<CompoundTag> rawDefinitionSupplier,
	                                 Consumer<CompoundTag> stageWriter,
	                                 Consumer<UUID> openTimeline,
	                                 Consumer<String> errorReporter) {
		var row = new UIElement().layout(layout -> layout.widthPercent(100).flexDirection(FlexDirection.ROW).gapAll(3));
		var selector = new SelectorConfigurator<>(label,
				() -> readSlot(rawDefinitionSupplier.get(), slotKey),
				value -> mutateStage(rawDefinitionSupplier, stageWriter, errorReporter, stage -> {
					if (value == null || value.isEmpty()) {
						stage.remove(slotKey);
					} else {
						stage.putString(slotKey, value);
					}
				}),
				readSlot(rawDefinitionSupplier.get(), slotKey), false, choices,
				value -> displayAnimationName(librarySupplier.get(), value));
		selector.layout(layout -> layout.flex(1));
		row.addChild(selector);

		var jump = new Button().setText(Component.literal("定位")).setOnClick(_ -> {
			String idText = readSlot(rawDefinitionSupplier.get(), slotKey);
			if (!idText.isEmpty()) {
				try {
					openTimeline.accept(UUID.fromString(idText));
				} catch (IllegalArgumentException invalid) {
					errorReporter.accept("无效的片段标识：" + idText);
				}
			}
		});
		row.addChild(jump);
		container.addChild(row);
	}

	private static void addBloomPhaseRow(UIElement container, String label, String phaseKey,
	                                     Supplier<CompoundTag> rawDefinitionSupplier,
	                                     Consumer<CompoundTag> stageWriter,
	                                     Consumer<String> errorReporter) {
		var startField = new NumberConfigurator(label + " 起点",
				() -> readBloomEndpoint(rawDefinitionSupplier.get(), phaseKey, true),
				value -> updateBloomEndpoints(rawDefinitionSupplier, stageWriter, errorReporter, phaseKey,
						value.doubleValue(), readBloomEndpoint(rawDefinitionSupplier.get(), phaseKey, false)),
				readBloomEndpoint(rawDefinitionSupplier.get(), phaseKey, true), false)
				.setRange(0.0, 10.0);
		startField.layout(layout -> layout.widthPercent(100).flexShrink(0));

		var endField = new NumberConfigurator(label + " 终点",
				() -> readBloomEndpoint(rawDefinitionSupplier.get(), phaseKey, false),
				value -> updateBloomEndpoints(rawDefinitionSupplier, stageWriter, errorReporter, phaseKey,
						readBloomEndpoint(rawDefinitionSupplier.get(), phaseKey, true), value.doubleValue()),
				readBloomEndpoint(rawDefinitionSupplier.get(), phaseKey, false), false)
				.setRange(0.0, 10.0);
		endField.layout(layout -> layout.widthPercent(100).flexShrink(0));

		var paramField = new StringConfigurator(label + " 参数",
				() -> readBloomParameter(rawDefinitionSupplier.get(), phaseKey),
				value -> mutateStage(rawDefinitionSupplier, stageWriter, errorReporter, stage -> {
					var bloom = ensureBloom(stage);
					var curve = bloom.getCompoundOrEmpty(phaseKey).copy();
					String trimmed = value == null ? "" : value.trim();
					if (trimmed.isEmpty()) {
						curve.remove("parameter");
					} else {
						curve.putString("parameter", trimmed);
					}
					if (!curve.contains("keys")) {
						curve.put("keys", buildTwoPointKeys(0.0, 1.0));
					}
					bloom.put(phaseKey, curve);
					stage.put("bloom", bloom);
				}),
				readBloomParameter(rawDefinitionSupplier.get(), phaseKey), false);
		paramField.layout(layout -> layout.widthPercent(100).flexShrink(0));

		container.addChild(startField);
		container.addChild(endField);
		container.addChild(paramField);
	}

	private static void updateBloomEndpoints(Supplier<CompoundTag> rawDefinitionSupplier,
	                                         Consumer<CompoundTag> stageWriter,
	                                         Consumer<String> errorReporter,
	                                         String phaseKey, double startValue, double endValue) {
		mutateStage(rawDefinitionSupplier, stageWriter, errorReporter, stage -> {
			var bloom = ensureBloom(stage);
			var curve = bloom.getCompoundOrEmpty(phaseKey).copy();
			curve.put("keys", buildTwoPointKeys(startValue, endValue));
			bloom.put(phaseKey, curve);
			stage.put("bloom", bloom);
		});
	}

	private static CompoundTag ensureBloom(CompoundTag stage) {
		var bloom = stage.getCompoundOrEmpty("bloom").copy();
		if (bloom.getStringOr("target", "").isEmpty()) {
			bloom.putString("target", DEFAULT_BLOOM_TARGET);
		}
		return bloom;
	}

	private static ListTag buildTwoPointKeys(double startValue, double endValue) {
		var keys = new ListTag();
		var first = new CompoundTag();
		first.putDouble("time", 0.0);
		first.putDouble("value", startValue);
		var second = new CompoundTag();
		second.putDouble("time", 1.0);
		second.putDouble("value", endValue);
		keys.add(first);
		keys.add(second);
		return keys;
	}

	private static void mutateStage(Supplier<CompoundTag> rawDefinitionSupplier,
	                                Consumer<CompoundTag> stageWriter,
	                                Consumer<String> errorReporter,
	                                Consumer<CompoundTag> mutator) {
		try {
			var current = PhotonStageTagUtil.read(rawDefinitionSupplier.get());
			var next = current == null ? new CompoundTag() : current.copy();
			mutator.accept(next);
			next.remove("version");
			if (next.isEmpty()) {
				stageWriter.accept(null);
			} else {
				stageWriter.accept(next);
			}
		} catch (IllegalArgumentException | IllegalStateException invalid) {
			errorReporter.accept(invalid.getMessage());
		}
	}

	private static String readSlot(CompoundTag rawDefinition, String slotKey) {
		var stage = PhotonStageTagUtil.read(rawDefinition);
		return stage == null ? NONE : stage.getStringOr(slotKey, NONE);
	}

	private static String readBloomTarget(CompoundTag rawDefinition) {
		var stage = PhotonStageTagUtil.read(rawDefinition);
		if (stage == null || !(stage.get("bloom") instanceof CompoundTag bloom)) {
			return "";
		}
		return bloom.getStringOr("target", "");
	}

	private static double readBloomEndpoint(CompoundTag rawDefinition, String phaseKey, boolean start) {
		var stage = PhotonStageTagUtil.read(rawDefinition);
		if (stage == null || !(stage.get("bloom") instanceof CompoundTag bloom)
				|| !(bloom.get(phaseKey) instanceof CompoundTag curve)
				|| !(curve.get("keys") instanceof ListTag keys) || keys.isEmpty()) {
			return phaseKey.equals("exit") ? (start ? 1.0 : 0.0) : 0.0;
		}
		var tag = start ? keys.getFirst() : keys.getLast();
		return tag instanceof CompoundTag point ? point.getDoubleOr("value", 0.0) : 0.0;
	}

	private static String readBloomParameter(CompoundTag rawDefinition, String phaseKey) {
		var stage = PhotonStageTagUtil.read(rawDefinition);
		if (stage == null || !(stage.get("bloom") instanceof CompoundTag bloom)
				|| !(bloom.get(phaseKey) instanceof CompoundTag curve)) {
			return "";
		}
		return curve.getStringOr("parameter", "");
	}

	private static String displayAnimationName(PhotonNamedLibrary library, String idText) {
		if (idText == null || idText.isEmpty()) {
			return "（无）";
		}
		for (var anim : library.animations()) {
			if (anim.id().toString().equals(idText)) {
				return anim.name();
			}
		}
		return idText;
	}
}
