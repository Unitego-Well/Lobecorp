package org.unitego.lobecorp.network.tc.containment;

import io.netty.handler.codec.DecoderException;
import org.unitego.lobecorp.network.LcWireEnums;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.virtue.VirtueType;
import org.unitego.lobecorp.client.containment.ContainmentClient;
import org.unitego.lobecorp.network.tc.IToClientPayload;
import org.unitego.lobecorp.world.containment.room.FacilityStations;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.containment.data.SpecimenState;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record ContainmentStationPayload(UUID session, int revision, boolean open, boolean available,
                                        FacilityStations.Kind kind, Tab tab, boolean denied, int offset, boolean more,
                                        List<Entry> entries) implements IToClientPayload {
	public enum Tab { OVERVIEW, EXTRACTION }
	public static final int MAX_ENTRIES = 96;
	public static final Type<ContainmentStationPayload> TYPE = new Type<>(Lobecorp.id("containment_station"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ContainmentStationPayload> STREAM_CODEC =
			StreamCodec.of(ContainmentStationPayload::encode, ContainmentStationPayload::decode);
	private static final StreamCodec<RegistryFriendlyByteBuf, List<Entry>> ENTRIES =
			Entry.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_ENTRIES));

	private static void encode(RegistryFriendlyByteBuf buffer, ContainmentStationPayload payload) {
		UUIDUtil.STREAM_CODEC.encode(buffer, payload.session());
		buffer.writeVarInt(payload.revision());
		buffer.writeBoolean(payload.open());
		buffer.writeBoolean(payload.available());
		LcWireEnums.STATION.write(buffer, payload.kind());
		LcWireEnums.STATION_TAB.write(buffer, payload.tab());
		buffer.writeBoolean(payload.denied());
		buffer.writeVarInt(payload.offset());
		buffer.writeBoolean(payload.more());
		ENTRIES.encode(buffer, payload.entries());
	}

	private static ContainmentStationPayload decode(RegistryFriendlyByteBuf buffer) {
		return new ContainmentStationPayload(UUIDUtil.STREAM_CODEC.decode(buffer), buffer.readVarInt(),
				buffer.readBoolean(), buffer.readBoolean(), LcWireEnums.STATION.read(buffer),
				LcWireEnums.STATION_TAB.read(buffer), buffer.readBoolean(), buffer.readVarInt(),
				buffer.readBoolean(), ENTRIES.decode(buffer));
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		ContainmentClient.station(context.connection(), player, this);
	}

	public static List<List<Entry>> batches(List<Entry> entries, int limit) {
		if (limit < 2) {
			throw new IllegalArgumentException("Station batch must fit a heading and a detail");
		}

		var batches = new ArrayList<List<Entry>>();
		var batch = new ArrayList<Entry>();
		int start = 0;
		while (start < entries.size()) {
			var heading = entries.get(start);
			int end = start + 1;
			while (heading.group() != 0 && end < entries.size() && entries.get(end).group() == heading.group()) {
				end++;
			}

			if (!batch.isEmpty() && batch.size() + end - start > limit) {
				batches.add(List.copyOf(batch));
				batch.clear();
			}

			for (int index = start; index < end; index++) {
				if (batch.size() == limit) {
					batches.add(List.copyOf(batch));
					batch.clear();
					batch.add(new Entry(heading.fact(), heading.group(), 0, heading.values()));
				}
				batch.add(entries.get(index));
			}
			start = end;
		}
		if (!batch.isEmpty() || batches.isEmpty()) {
			batches.add(List.copyOf(batch));
		}
		return List.copyOf(batches);
	}

	public enum Fact {
		UNIT_NUMBER, NO_SPECIMEN, MONITOR, QLIPHOTH, MELTDOWN, NO_SHIFT, BORROW_TOOL, RESERVE, EMPLOYEE_ASSIGN,
		ENERGY, THREE_BIRDS_ACTIVE, EMPLOYEE_HIRE, EXCHANGE_EMERALDS, EXCHANGE_TRACE, VISIT_DISGUISE,
		VISIT_APPROVE, VISIT_REJECT, ORDEAL_LEVEL, ORDEAL_ACTIVE, ORDEAL_ENDED, SHIFT, SETTLE_SHIFT,
		STOP_SHIFT, START_SHIFT, TRAIN, SPECIES, RESEARCH_POINTS, ARCHIVE_ENTRY, UNLOCK,
		EXTRACTION_EMPTY, EXTRACTION_START, EXTRACTION_CLAIM, ARCHIVE_ACTIVE, ARCHIVE_MEMORY,
		ARCHIVE_NO_HISTORY, ARCHIVE_TRACE, ARCHIVE_MIRROR, RECIPE, MATERIAL, NO_BLUEPRINTS
	}

	public record Entry(Fact fact, int group, int action, List<Value> values) {
		private static final StreamCodec<RegistryFriendlyByteBuf, List<Value>> VALUES =
				StreamCodec.<RegistryFriendlyByteBuf, Value>of(Value::encode, Value::decode).apply(ByteBufCodecs.list(3));
		private static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.of(
				(buffer, entry) -> {
					buffer.writeVarInt(entry.fact.ordinal());
					buffer.writeVarInt(entry.group);
					buffer.writeVarInt(entry.action);
					VALUES.encode(buffer, entry.values);
				},
				buffer -> new Entry(readEnum(buffer, Fact.values()), buffer.readVarInt(), buffer.readVarInt(), VALUES.decode(buffer)));

		public Entry {
			values = List.copyOf(values);
		}
	}

	public sealed interface Value {
		record Amount(long value) implements Value {}
		record Unit(UUID id) implements Value {}
		record DisclosedText(String key) implements Value {}
		record UnknownSpecimen() implements Value {}
		record EmployeeName(Component customName) implements Value {}
		record UnnamedEmployee() implements Value {}
		record Work(WorkType type) implements Value {}
		record State(SpecimenState state) implements Value {}
		record Virtue(VirtueType type) implements Value {}
		record Item(Identifier id) implements Value {}

		private static void encode(RegistryFriendlyByteBuf buffer, Value value) {
			switch (value) {
				case Amount amount -> { buffer.writeByte(0); buffer.writeVarLong(amount.value()); }
				case Unit unit -> { buffer.writeByte(1); UUIDUtil.STREAM_CODEC.encode(buffer, unit.id()); }
				case DisclosedText text -> { buffer.writeByte(2); buffer.writeUtf(text.key(), 512); }
				case UnknownSpecimen ignored -> buffer.writeByte(3);
				case EmployeeName name -> { buffer.writeByte(4); ComponentSerialization.STREAM_CODEC.encode(buffer, name.customName()); }
				case UnnamedEmployee ignored -> buffer.writeByte(5);
				case Work work -> { buffer.writeByte(6); buffer.writeVarInt(work.type().ordinal()); }
				case State state -> { buffer.writeByte(7); buffer.writeVarInt(state.state().ordinal()); }
				case Virtue virtue -> { buffer.writeByte(8); buffer.writeVarInt(virtue.type().ordinal()); }
				case Item item -> { buffer.writeByte(9); Identifier.STREAM_CODEC.encode(buffer, item.id()); }
			}
		}

		private static Value decode(RegistryFriendlyByteBuf buffer) {
			return switch (buffer.readUnsignedByte()) {
				case 0 -> new Amount(buffer.readVarLong());
				case 1 -> new Unit(UUIDUtil.STREAM_CODEC.decode(buffer));
				case 2 -> new DisclosedText(buffer.readUtf(512));
				case 3 -> new UnknownSpecimen();
				case 4 -> new EmployeeName(ComponentSerialization.STREAM_CODEC.decode(buffer));
				case 5 -> new UnnamedEmployee();
				case 6 -> new Work(readEnum(buffer, WorkType.values()));
				case 7 -> new State(readEnum(buffer, SpecimenState.values()));
				case 8 -> new Virtue(readEnum(buffer, VirtueType.values()));
				case 9 -> new Item(Identifier.STREAM_CODEC.decode(buffer));
				default -> throw new DecoderException("Unknown containment station value");
			};
		}
	}

	private static <T> T readEnum(RegistryFriendlyByteBuf buffer, T[] values) {
		int index = buffer.readVarInt();
		if (index < 0 || index >= values.length) {
			throw new DecoderException("Unknown containment station enum value: " + index);
		}
		return values[index];
	}
}
