package org.unitego.lobecorp.client.containment;

import com.lowdragmc.lowdraglib2.gui.ui.elements.TextField;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.client.hud.HudLayerManager;
import org.unitego.lobecorp.client.gui.style.SlateTechStyle;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload;
import org.unitego.lobecorp.network.ts.containment.ContainmentStationActionPayload;
import org.unitego.lobecorp.network.ts.containment.ContainmentWorkInputPayload;
import org.unitego.lobecorp.registry.translation.ContainmentUiTranslationKeys;
import org.unitego.lobecorp.registry.translation.ContainmentTranslationKeys;
import org.unitego.lobecorp.world.containment.room.FacilityStations;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.containment.work.WorkSnapshot;

import java.util.List;

public class ContainmentClient {
	private static final int WORK_RETRY_TICKS = 2;
	private static final int STATION_CHECK_TICKS = 20;
	private static final int WORK_RESULT_TICKS = 100;
	private static final int STATION_PAGE_SIZE = 32;
	private static @Nullable ContainmentPanel stationPanel;
	private static @Nullable ContainmentStationPayload station;
	private static int stationPage;
	private static int stationRevision;
	private static @Nullable WorkSnapshot work;
	private static long workConfirmedTick;
	private static boolean waiting;
	private static int retryDelay;
	private static int stationCheckDelay;
	private static int resultTicks;
	private static boolean workWasHeld;

	public static void station(@Nullable Connection connection, Player player, ContainmentStationPayload snapshot) {
		var minecraft = Minecraft.getInstance();
		if (!accepts(minecraft, connection, player)) {
			return;
		}

		HudLayerManager.INSTANCE.synchronizeSession();
		if (snapshot.open()) {
			stationPanel = ContainmentPanel.create(Component.translatable(title(snapshot.kind())));
			minecraft.setScreen(stationPanel);
		} else if (station == null || !station.session().equals(snapshot.session())
				|| snapshot.revision() <= station.revision() || minecraft.screen != stationPanel) {
			return;
		}

		if (!snapshot.available()) {
			closeStation();
			return;
		}

		var pages = stationPages(snapshot);
		if (snapshot.open() || station == null || station.tab() != snapshot.tab()) {
			stationPage = 0;
		} else if (snapshot.offset() != station.offset()) {
			stationPage = snapshot.offset() < station.offset() && !snapshot.denied() ? pages.size() - 1 : 0;
		}
		station = snapshot;
		stationRevision = snapshot.revision();
		waiting = false;
		if (stationPanel != null) {
			stationPage = Math.min(stationPage, pages.size() - 1);
			selectStationPage(snapshot, pages.get(stationPage));
			renderStation(stationPanel, snapshot, pages);
		}
	}

	private static List<List<ContainmentStationPayload.Entry>> stationPages(ContainmentStationPayload snapshot) {
		return ContainmentStationPayload.batches(ContainmentStationPresentation.ordered(snapshot.entries()), STATION_PAGE_SIZE);
	}

	private static void selectStationPage(ContainmentStationPayload snapshot, List<ContainmentStationPayload.Entry> entries) {
		var actions = entries.stream().map(ContainmentStationPayload.Entry::action).filter(id -> id > 0).toList();
		ClientPacketDistributor.sendToServer(new ContainmentStationActionPayload(snapshot.session(), stationRevision++,
				ContainmentStationActionPayload.SELECT_PAGE, 0, actions));
	}

	private static void renderStation(ContainmentPanel panel, ContainmentStationPayload snapshot,
	                                  List<List<ContainmentStationPayload.Entry>> pages) {
		panel.replaceContent(content -> {
			if (snapshot.kind() == FacilityStations.Kind.CONTROL_CONSOLE) {
				boolean extraction = snapshot.tab() == ContainmentStationPayload.Tab.EXTRACTION;
				content.addChild(ContainmentPanel.button(Component.translatable(extraction
								? ContainmentUiTranslationKeys.CONTROL : ContainmentTranslationKeys.CORE_EXTRACTION),
						() -> sendStation(snapshot, extraction ? ContainmentStationActionPayload.OVERVIEW
								: ContainmentStationActionPayload.EXTRACTION, 0)));
				content.addChild(ContainmentPanel.button(Component.translatable(ContainmentTranslationKeys.VISITOR_APPROVAL),
						() -> placeholder(panel, snapshot, ContainmentTranslationKeys.VISITOR_APPROVAL_PLACEHOLDER)));
			}
			if (snapshot.denied()) {
				content.addChild(ContainmentPanel.label(Component.translatable(ContainmentUiTranslationKeys.DENIED)));
			}
			int lastPage = pages.size() - 1;
			if (stationPage > 0 || snapshot.offset() > 0) {
				content.addChild(ContainmentPanel.button(Component.translatable(ContainmentUiTranslationKeys.PREVIOUS),
						() -> stepStation(panel, snapshot, -1, pages)));
			}
			if (stationPage < lastPage || snapshot.more()) {
				content.addChild(ContainmentPanel.button(Component.translatable(ContainmentUiTranslationKeys.NEXT),
						() -> stepStation(panel, snapshot, 1, pages)));
			}
			for (var entry : pages.get(stationPage)) {
				var text = ContainmentStationPresentation.text(entry);
				if (entry.action() == 0) {
					content.addChild(ContainmentPanel.label(text));
					continue;
				}
				if (entry.fact() == ContainmentStationPayload.Fact.START_SHIFT) {
					var field = new TextField();
					field.addClass(SlateTechStyle.WELL);
					field.setAnyString();
					field.layout(layout -> layout.height(20).widthPercent(100).flexShrink(0));
					field.textFieldStyle(style -> style.placeholder(Component.translatable(ContainmentUiTranslationKeys.ENERGY_TARGET)));
					content.addChild(field);
					content.addChild(ContainmentPanel.button(text, () -> sendStationInput(snapshot, entry.action(), field)));
				} else {
					content.addChild(ContainmentPanel.button(text, () -> sendStation(snapshot, entry.action(), 0)));
				}
			}
			content.addChild(ContainmentPanel.button(Component.translatable(ContainmentUiTranslationKeys.REFRESH),
					() -> sendStation(snapshot, 0, 0)));
		});
	}

	private static void stepStation(ContainmentPanel panel, ContainmentStationPayload snapshot, int step,
	                                List<List<ContainmentStationPayload.Entry>> pages) {
		if (waiting || station != snapshot) {
			return;
		}

		int page = stationPage + step;
		if (page >= 0 && page < pages.size()) {
			stationPage = page;
			selectStationPage(snapshot, pages.get(page));
			renderStation(panel, snapshot, pages);
		} else {
			sendStation(snapshot, ContainmentStationActionPayload.FETCH, snapshot.offset() + (long) step);
		}
	}

	private static void placeholder(ContainmentPanel panel, ContainmentStationPayload snapshot, String description) {
		panel.replaceContent(content -> {
			content.addChild(ContainmentPanel.label(Component.translatable(description)));
			content.addChild(ContainmentPanel.button(Component.translatable(ContainmentUiTranslationKeys.CONTROL),
					() -> renderStation(panel, snapshot, stationPages(snapshot))));
		});
	}

	public static void openSpecialArchive() {
		var panel = ContainmentPanel.create(Component.translatable(ContainmentTranslationKeys.SPECIAL_ARCHIVE));
		panel.replaceContent(content -> {
			content.addChild(ContainmentPanel.label(Component.translatable(ContainmentTranslationKeys.MEMORY_PLACEHOLDER)));
			content.addChild(ContainmentPanel.label(Component.translatable(ContainmentTranslationKeys.MIRROR_PLACEHOLDER)));
		});
		Minecraft.getInstance().setScreen(panel);
	}

	private static void sendStationInput(ContainmentStationPayload snapshot, int action, TextField field) {
		try {
			sendStation(snapshot, action, Long.parseLong(field.getValue().strip()));
		} catch (NumberFormatException ignored) {
			sendStation(snapshot, action, 0);
		}
	}

	private static void sendStation(ContainmentStationPayload snapshot, int action, long argument) {
		if (!waiting && station == snapshot) {
			waiting = true;
			ClientPacketDistributor.sendToServer(new ContainmentStationActionPayload(
					snapshot.session(), stationRevision, action, argument));
		}
	}

	public static void applyWork(@Nullable Connection connection, Player player, WorkSnapshot snapshot) {
		var minecraft = Minecraft.getInstance();
		if (!accepts(minecraft, connection, player)) {
			return;
		}

		HudLayerManager.INSTANCE.synchronizeSession();
		switch (snapshot.phase()) {
			case QUEUED -> {
				work = snapshot;
				resultTicks = 0;
				if (station != null && station.kind() == FacilityStations.Kind.TERMINAL
						&& minecraft.screen == stationPanel) {
					notifyStationClosed(minecraft);
					closeStation();
				}
			}
			case ACTIVE -> {
				work = snapshot;
				resultTicks = 0;
			}
			default -> {
				if (work != null && work.sessionId().equals(snapshot.sessionId())) {
					work = snapshot;
					resultTicks = WORK_RESULT_TICKS;
				}
			}
		}
		if (work == snapshot) {
			workConfirmedTick = player.tickCount;
		}
	}

	private static boolean accepts(Minecraft minecraft, @Nullable Connection connection, Player player) {
		var listener = minecraft.getConnection();
		return connection != null && listener != null && listener.getConnection() == connection
				&& minecraft.player == player;
	}

	public static @Nullable WorkSnapshot work() {
		return work;
	}

	public static long workElapsedTicks(WorkSnapshot snapshot, long playerTick) {
		return snapshot.displayElapsedTicks(playerTick - workConfirmedTick);
	}

	public static void tick() {
		var minecraft = Minecraft.getInstance();
		boolean profileClick = ContainmentKeys.consumeProfile();
		boolean workHeld = ContainmentKeys.workHeld();
		boolean workClick = ContainmentKeys.consumeWork() && !workWasHeld;
		workWasHeld = workHeld;
		if (resultTicks > 0 && --resultTicks == 0) {
			work = null;
		}

		if (minecraft.screen != stationPanel) {
			notifyStationClosed(minecraft);
			stationPanel = null;
			station = null;
			waiting = false;
		}

		if (station != null && !waiting && --stationCheckDelay <= 0) {
			stationCheckDelay = STATION_CHECK_TICKS;
			ClientPacketDistributor.sendToServer(new ContainmentStationActionPayload(
					station.session(), stationRevision, ContainmentStationActionPayload.CHECK, 0));
		}

		if (minecraft.player == null || minecraft.screen != null) {
			return;
		}

		if (profileClick) {
			minecraft.setScreen(SupervisorProfilePanel.create(minecraft.player));
			return;
		}

		if (retryDelay > 0) {
			--retryDelay;
		}
		var current = work;
		if (current != null && current.phase() == WorkSnapshot.Phase.ACTIVE && current.opportunity() >= 0
				&& !current.paused()
				&& (workClick || current.workType() == WorkType.REPRESSION && retryDelay == 0 && workHeld)) {
			ClientPacketDistributor.sendToServer(new ContainmentWorkInputPayload(current.sessionId(), current.opportunity()));
			retryDelay = WORK_RETRY_TICKS;
		}
	}

	private static void notifyStationClosed(Minecraft minecraft) {
		if (station != null && minecraft.getConnection() != null) {
			ClientPacketDistributor.sendToServer(new ContainmentStationActionPayload(
					station.session(), stationRevision, ContainmentStationActionPayload.CLOSE, 0));
		}
	}

	private static void closeStation() {
		var minecraft = Minecraft.getInstance();
		if (stationPanel != null && minecraft.screen == stationPanel) {
			minecraft.setScreen(null);
		}
		stationPanel = null;
		station = null;
		waiting = false;
		stationCheckDelay = 0;
	}

	public static void clear() {
		closeStation();
		work = null;
		workConfirmedTick = 0;
		retryDelay = 0;
		resultTicks = 0;
		workWasHeld = false;
	}

	private static String title(FacilityStations.Kind kind) {
		return switch (kind) {
			case TERMINAL -> ContainmentUiTranslationKeys.UNIT;
			case CONTROL_CONSOLE -> ContainmentUiTranslationKeys.CONTROL;
			case RESEARCH_BENCH -> ContainmentUiTranslationKeys.RESEARCH;
			case SPECIAL_ARCHIVE -> ContainmentUiTranslationKeys.ARCHIVE;
		};
	}
}
