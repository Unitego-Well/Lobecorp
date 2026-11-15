package org.unitego.lobecorp.registry;

import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.unitego.lobecorp.serialization.codecs.SetCodec;
import org.unitego.lobecorp.world.entity.skill.EntitySkillGroup;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

public interface LcCodecs {
	Codec<Optional<EntityType<?>>> OPTIONAL_ENTITY_TYPE = LcMapCodecs.ENTITY_TYPE.codec();
	Codec<Set<IEntitySkill<?>>> ENTITY_SKILL_SET_CODEC = LcCodecs.set(LcRegistries.ENTITY_SKILL.byNameCodec());
	Codec<Map<EntitySkillGroup, Integer>> ENTITY_SKILL_GROUP_MAP_CODEC = Codec.dispatchedMap(
			LcRegistries.ENTITY_SKILL_GROUP.byNameCodec(), _ -> Codec.INT);
	Codec<Map<Identifier, Long>> ENTITY_SKILL_COOLDOWN_MAP_CODEC =
			Codec.unboundedMap(Identifier.CODEC, Codec.LONG);

	static <E extends Enum<E>> Codec<E> enumCodec(Class<E> type) {
		return Codec.STRING.comapFlatMap(value -> {
			try {
				return com.mojang.serialization.DataResult.success(Enum.valueOf(type, value));
			} catch (IllegalArgumentException exception) {
				return com.mojang.serialization.DataResult.error(() -> "Unknown " + type.getSimpleName() + ": " + value);
			}
		}, Enum::name);
	}

	static <E> Codec<Set<E>> set(final Codec<E> elementCodec) {
		return set(elementCodec, 0, Integer.MAX_VALUE);
	}

	static <E> Codec<Set<E>> set(final Codec<E> elementCodec, final int minSize, final int maxSize) {
		return new SetCodec<>(elementCodec, minSize, maxSize);
	}
}
