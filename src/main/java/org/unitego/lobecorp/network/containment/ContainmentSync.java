package org.unitego.lobecorp.network.containment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload.Tab;
import org.unitego.lobecorp.network.tc.containment.ContainmentWorkStatePayload;
import org.unitego.lobecorp.network.ts.containment.ContainmentStationActionPayload;
import org.unitego.lobecorp.registry.translation.ContainmentUiTranslationKeys;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.room.FacilityStations;
import org.unitego.lobecorp.world.containment.work.WorkSnapshot;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.WeakHashMap;

public class ContainmentSync {
	private static final Map<ServerPlayer, StationSession> STATIONS = new WeakHashMap<>();

	public static synchronized void open(ServerPlayer player, BlockPos position) {
		var view = FacilityStations.resolve(player, position).orElse(null);
		var replaced = STATIONS.remove(player);

		if (view == null) {
			if (replaced != null) {
				unavailable(player, replaced);
			}
			player.sendSystemMessage(Component.translatable(ContainmentUiTranslationKeys.CLOSED), true);
			return;
		}

		var session = new StationSession(GlobalPos.of(player.level().dimension(), position.immutable()),
				view, specimen(player, view));
		STATIONS.put(player, session);
		send(player, view, session, true, false);
	}

	public static synchronized void action(ServerPlayer player, ContainmentStationActionPayload request) {
		var session = STATIONS.get(player);
		if (session == null || !session.token.equals(request.session())) {
			return;
		}

		if (request.action() == ContainmentStationActionPayload.CLOSE) {
			STATIONS.remove(player);
			return;
		}

		if (request.revision() != session.revision) {
			return;
		}

		var view = resolve(player, session);
		if (view == null) {
			STATIONS.remove(player);
			unavailable(player, session);
			return;
		}

		if (request.action() == ContainmentStationActionPayload.CHECK) {
			return;
		}

		if (request.action() == ContainmentStationActionPayload.SELECT_PAGE) {
			session.pageActions = request.pageActions().stream()
					.filter(id -> session.rows.containsAction(session.offset, id)).distinct().toList();
			++session.revision;
			return;
		}

		if (request.action() == ContainmentStationActionPayload.FETCH) {
			if (session.rows.acceptsOffset(request.argument())) {
				session.offset = (int) request.argument();
				++session.revision;
				send(player, view, session, false, false);
			}
			return;
		}

		boolean denied = false;
		++session.revision;
		switch (request.action()) {
			case StationRows.REFRESH -> {}
			case ContainmentStationActionPayload.OVERVIEW, ContainmentStationActionPayload.EXTRACTION -> {
				if (view.kind() == FacilityStations.Kind.CONTROL_CONSOLE) {
					session.tab = request.action() == ContainmentStationActionPayload.EXTRACTION ? Tab.EXTRACTION : Tab.OVERVIEW;
					session.offset = 0;
				}
			}
			default -> {
				var current = rows(player, view, session);
				var operation = session.rows.action(session.offset, session.pageActions, request.action(), current);
				denied = operation == null || !operation.test(player, request.argument());
			}
		}

		var updated = resolve(player, session);
		if (updated == null) {
			STATIONS.remove(player);
			unavailable(player, session);
			return;
		}

		send(player, updated, session, false, denied);
	}

	public static void work(ServerPlayer player, WorkSnapshot snapshot) {
		PacketDistributor.sendToPlayer(player, new ContainmentWorkStatePayload(snapshot));
	}

	private static FacilityStations.@Nullable View resolve(ServerPlayer player, StationSession session) {
		if (!player.level().dimension().equals(session.position.dimension())) {
			return null;
		}

		var view = FacilityStations.resolve(player, session.position.pos()).orElse(null);
		return view != null && view.kind() == session.kind && view.facilityId().equals(session.facility)
				&& Objects.equals(view.unitId(), session.unit) && Objects.equals(specimen(player, view), session.specimen)
				? view : null;
	}

	private static @Nullable UUID specimen(ServerPlayer player, FacilityStations.View view) {
		if (view.unitId() == null) {
			return null;
		}

		var level = player.level();
		var core = FacilityStations.loadedCore(level, FacilitySavedData.get(level.getServer()), view.unitId());
		return core == null ? null : core.specimenId();
	}

	private static void send(ServerPlayer player, FacilityStations.View view, StationSession session,
	                         boolean open, boolean denied) {
		session.rows = rows(player, view, session);
		session.pageActions = List.of();
		if (!session.rows.acceptsOffset(session.offset)) {
			session.offset = 0;
		}
		sendWindow(player, session, open, denied);
	}

	private static StationRows rows(ServerPlayer player, FacilityStations.View view, StationSession session) {
		long gameTime = player.level().getServer().overworld().getGameTime();
		return StationRows.create(player, session.position.pos(), view, session.specimen, session.tab, gameTime);
	}

	private static void sendWindow(ServerPlayer player, StationSession session, boolean open, boolean denied) {
		PacketDistributor.sendToPlayer(player, new ContainmentStationPayload(session.token, session.revision,
				open, true, session.kind, session.tab, denied, session.offset, session.rows.hasMore(session.offset),
				session.rows.entries(session.offset)));
	}

	private static void unavailable(ServerPlayer player, StationSession session) {
		PacketDistributor.sendToPlayer(player, new ContainmentStationPayload(session.token, ++session.revision,
				false, false, session.kind, session.tab, false, 0, false, List.of()));
	}

	private static class StationSession {
		private final UUID token = UUID.randomUUID();
		private final GlobalPos position;
		private final FacilityStations.Kind kind;
		private final UUID facility;
		private final @Nullable UUID unit;
		private final @Nullable UUID specimen;
		private int revision;
		private int offset;
		private Tab tab = Tab.OVERVIEW;
		private StationRows rows;
		private List<Integer> pageActions = List.of();

		private StationSession(GlobalPos position, FacilityStations.View view, @Nullable UUID specimen) {
			this.position = position;
			kind = view.kind();
			facility = view.facilityId();
			unit = view.unitId();
			this.specimen = specimen;
		}
	}
}
