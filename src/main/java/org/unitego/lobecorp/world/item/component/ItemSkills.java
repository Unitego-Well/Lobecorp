package org.unitego.lobecorp.world.item.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import org.unitego.egoequipment.api.WeaponSlots;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.item.operation.ItemOperation;
import org.unitego.lobecorp.world.item.operation.ItemOperationBinding;

import java.util.*;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

public record ItemSkills(List<ItemSkillEntry> innate, List<ItemSkillEntry> regular) {
	public static final Identifier PRIMARY = WeaponSlots.PRIMARY;
	public static final Identifier SECONDARY = WeaponSlots.SECONDARY;
	public static final Identifier AIM = Lobecorp.id("aim");
	public static final ItemSkills EMPTY = new ItemSkills(List.of(), List.of());
	public static final Codec<ItemSkills> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			ItemSkillEntry.CODEC.listOf().fieldOf("innate").forGetter(ItemSkills::innate),
			ItemSkillEntry.CODEC.listOf().fieldOf("regular").forGetter(ItemSkills::regular)
	).apply(instance, ItemSkills::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, ItemSkills> STREAM_CODEC =
			ByteBufCodecs.fromCodecWithRegistries(CODEC);

	public ItemSkills {
		innate = List.copyOf(innate);
		regular = List.copyOf(regular);
		var identifiers = new HashSet<Identifier>();
		var timings = new EnumMap<ItemOperation, ItemOperationBinding>(ItemOperation.class);
		for (var entry : Stream.concat(innate.stream(), regular.stream()).toList()) {
			if (!identifiers.add(entry.id())) {
				throw new IllegalArgumentException("Duplicate item skill: " + entry.id());
			}
			for (var trigger : entry.triggers()) {
				var previous = timings.putIfAbsent(trigger.operation(), trigger.timing());
				if (previous != null && !previous.equals(trigger.timing())) {
					throw new IllegalArgumentException("Conflicting gesture timing: " + trigger.operation());
				}
			}
		}
	}

	public Stream<ItemSkillEntry> entries() {
		return Stream.concat(innate.stream(), regular.stream());
	}

	public Optional<ItemSkillEntry> find(Identifier id) {
		return entries().filter(entry -> entry.id().equals(id)).findFirst();
	}

	public ItemSkills withRegular(ItemSkillEntry entry) {
		var next = new ArrayList<>(regular);
		var targetId = entry.id();
		var previous = regular.stream().filter(candidate -> candidate.id().equals(targetId)).findFirst();
		if (previous.isEmpty()) {
			entry = entry.installed();
		} else if (!previous.get().equals(entry) && previous.get().installation().equals(entry.installation())
				&& entry.revision() <= previous.get().revision()) {
			entry = entry.installed();
		}
		var selected = entry;
		next.removeIf(candidate -> candidate.id().equals(selected.id()));
		next.add(entry);
		return new ItemSkills(innate, next);
	}

	public ItemSkills withoutRegular(Identifier id) {
		return new ItemSkills(innate, regular.stream().filter(entry -> !entry.id().equals(id)).toList());
	}

	public ItemSkills editInnate(UnaryOperator<List<ItemSkillEntry>> editor) {
		return new ItemSkills(editor.apply(innate), regular);
	}
}
