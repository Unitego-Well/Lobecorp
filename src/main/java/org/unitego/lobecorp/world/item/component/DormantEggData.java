package org.unitego.lobecorp.world.item.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class DormantEggData {
	public static final Codec<DormantEggData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			ResourceKey.codec(LcRegistrieKeys.ABNORMALITY).fieldOf("definition").forGetter(DormantEggData::definition),
			UUIDUtil.CODEC.fieldOf("specimen_id").forGetter(DormantEggData::specimenId),
			Codec.LONG.fieldOf("claim_version").forGetter(DormantEggData::claimVersion),
			Codec.BOOL.fieldOf("relocated").forGetter(DormantEggData::relocated),
			GlobalPos.CODEC.optionalFieldOf("origin_core").forGetter(DormantEggData::originCorePos),
			UUIDUtil.CODEC.optionalFieldOf("origin_unit").forGetter(DormantEggData::originUnitId)
	).apply(instance, DormantEggData::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, DormantEggData> STREAM_CODEC =
			ByteBufCodecs.fromCodecWithRegistries(CODEC);

	private final ResourceKey<AbnormalityDefinition> definition;
	private final UUID specimenId;
	private final long claimVersion;
	private final boolean relocated;
	private final Optional<GlobalPos> originCorePos;
	private final Optional<UUID> originUnitId;

	public DormantEggData(ResourceKey<AbnormalityDefinition> definition, UUID specimenId, long claimVersion,
	                      boolean relocated, Optional<GlobalPos> originCorePos) {
		this(definition, specimenId, claimVersion, relocated, originCorePos, Optional.empty());
	}

	public DormantEggData(ResourceKey<AbnormalityDefinition> definition, UUID specimenId, long claimVersion,
	                      boolean relocated, Optional<GlobalPos> originCorePos, Optional<UUID> originUnitId) {
		this.definition = definition;
		this.specimenId = specimenId;
		this.claimVersion = claimVersion;
		this.relocated = relocated;
		this.originCorePos = originCorePos;
		this.originUnitId = originUnitId;
	}

	public ResourceKey<AbnormalityDefinition> definition() {
		return definition;
	}

	public UUID specimenId() {
		return specimenId;
	}

	public long claimVersion() {
		return claimVersion;
	}

	public boolean relocated() {
		return relocated;
	}

	public Optional<GlobalPos> originCorePos() {
		return originCorePos;
	}

	public Optional<UUID> originUnitId() {
		return originUnitId;
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof DormantEggData data && claimVersion == data.claimVersion && relocated == data.relocated
				&& definition.equals(data.definition) && specimenId.equals(data.specimenId)
				&& originCorePos.equals(data.originCorePos) && originUnitId.equals(data.originUnitId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(definition, specimenId, claimVersion, relocated, originCorePos, originUnitId);
	}
}
