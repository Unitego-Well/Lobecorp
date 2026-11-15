package org.unitego.lobecorp.client.entity.abnormalitie.the_queen_of_hatred.model;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.client.animation.LcDataTickets;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatred;

public class TheQueenOfHatredModel extends GeoModel<TheQueenOfHatred> {
	/// 憎恶皇后模型资源。
	private static final Identifier MODEL = Lobecorp.id("entity/the_queen_of_hatred");
	/// 憎恶皇后纹理资源。
	private static final Identifier TEXTURE = Lobecorp.id("geckolib/textures/entity/the_queen_of_hatred.png");
	/// 女皇癫狂阶段使用的纹理资源。
	private static final Identifier HYSTERICAL_TEXTURE = Lobecorp.id("geckolib/textures/entity/the_queen_of_hatred_hysterical.png");
	/// 憎恶皇后动画资源。
	private static final Identifier ANIMATION = Lobecorp.id("entity/the_queen_of_hatred");

	@Override
	public Identifier getModelResource(GeoRenderState renderState) {
		return MODEL;
	}

	@Override
	public Identifier getTextureResource(GeoRenderState renderState) {
		return renderState.getOrDefaultGeckolibData(LcDataTickets.QUEEN_PHASE, TheQueenOfHatred.PHASE_ONE)
				>= TheQueenOfHatred.PHASE_TWO
				? HYSTERICAL_TEXTURE : TEXTURE;
	}

	@Override
	public Identifier getAnimationResource(TheQueenOfHatred animatable) {
		return ANIMATION;
	}
}
