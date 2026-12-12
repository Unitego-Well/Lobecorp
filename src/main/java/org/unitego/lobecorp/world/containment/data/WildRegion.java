package org.unitego.lobecorp.world.containment.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.unitego.lobecorp.config.server.ContainmentConfig;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;

import java.util.Objects;

public class WildRegion {
	public static final Codec<WildRegion> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(region -> region.dimension),
			Codec.INT.fieldOf("region_x").forGetter(region -> region.regionX),
			Codec.INT.fieldOf("region_z").forGetter(region -> region.regionZ),
			ResourceKey.codec(LcRegistrieKeys.ABNORMALITY).fieldOf("definition").forGetter(WildRegion::definition)
	).apply(instance, WildRegion::new));

	private final ResourceKey<Level> dimension;
	private final int regionX;
	private final int regionZ;
	private final ResourceKey<AbnormalityDefinition> definition;

	private WildRegion(ResourceKey<Level> dimension, int regionX, int regionZ, ResourceKey<AbnormalityDefinition> definition) {
		this.dimension = dimension;
		this.regionX = regionX;
		this.regionZ = regionZ;
		this.definition = definition;
	}

	public static WildRegion at(GlobalPos position, ResourceKey<AbnormalityDefinition> definition) {
		int width = ContainmentConfig.WILD_REGION_WIDTH.get();
		return new WildRegion(position.dimension(), Math.floorDiv(position.pos().getX(), width),
				Math.floorDiv(position.pos().getZ(), width), definition);
	}

	public ResourceKey<AbnormalityDefinition> definition() {
		return definition;
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof WildRegion region && dimension.equals(region.dimension)
				&& regionX == region.regionX && regionZ == region.regionZ && definition.equals(region.definition);
	}

	@Override
	public int hashCode() {
		return Objects.hash(dimension, regionX, regionZ, definition);
	}
}
