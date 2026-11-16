package org.unitego.lobecorp.client.entity.model;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

public class EntityGeoModel<T extends GeoEntity> extends GeoModel<T> {
	private final Identifier resource;
	private final Identifier texture;

	public EntityGeoModel(Identifier resource) {
		this.resource = resource;
		texture = resource.withPath(path -> "geckolib/textures/" + path + ".png");
	}

	@Override
	public @NonNull Identifier getModelResource(@NonNull GeoRenderState state) {
		return resource;
	}

	@Override
	public @NonNull Identifier getTextureResource(@NonNull GeoRenderState state) {
		return texture;
	}

	@Override
	public @NonNull Identifier getAnimationResource(@NonNull T entity) {
		return resource;
	}
}
