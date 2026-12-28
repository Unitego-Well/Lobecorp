package org.unitego.lobecorp.client.entity.abnormalitie.the_queen_of_hatred.model;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.registry.client.animation.LcDataTickets;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatred;

public class TheQueenOfHatredModel extends GeoModel<TheQueenOfHatred> {
	/// 憎恶皇后人形模型资源。
	private static final Identifier MODEL = Identifier.parse("ego_abnormalities:entity/the_queen_of_hatred");
	/// 憎恶皇后三阶段蛇形怪物模型资源。
	private static final Identifier SNAKE_MODEL = Identifier.parse("ego_abnormalities:entity/the_queen_of_hatred_snake");
	/// 憎恶皇后一阶段纹理资源。
	private static final Identifier TEXTURE = Identifier.parse("ego_abnormalities:geckolib/textures/entity/the_queen_of_hatred.png");
	/// 女皇二阶段癫狂纹理资源。
	private static final Identifier HYSTERICAL_TEXTURE = Identifier.parse("ego_abnormalities:geckolib/textures/entity/the_queen_of_hatred_hysterical.png");
	/// 女皇三阶段蛇形怪物纹理资源。
	private static final Identifier SNAKE_TEXTURE = Identifier.parse("ego_abnormalities:geckolib/textures/entity/the_queen_of_hatred_snake.png");
	/// 憎恶皇后人形动画资源。
	private static final Identifier ANIMATION = Identifier.parse("ego_abnormalities:entity/the_queen_of_hatred");
	/// 憎恶皇后三阶段蛇形怪物动画资源。
	private static final Identifier SNAKE_ANIMATION = Identifier.parse("ego_abnormalities:entity/the_queen_of_hatred_snake");

	@Override
	public Identifier getModelResource(GeoRenderState renderState) {
		int phase = renderState.getOrDefaultGeckolibData(LcDataTickets.QUEEN_PHASE, TheQueenOfHatred.PHASE_ONE);
		return phase >= TheQueenOfHatred.PHASE_THREE ? SNAKE_MODEL : MODEL;
	}

	@Override
	public Identifier getTextureResource(GeoRenderState renderState) {
		int phase = renderState.getOrDefaultGeckolibData(LcDataTickets.QUEEN_PHASE, TheQueenOfHatred.PHASE_ONE);
		if (phase >= TheQueenOfHatred.PHASE_THREE) {
			return SNAKE_TEXTURE;
		}
		return phase >= TheQueenOfHatred.PHASE_TWO ? HYSTERICAL_TEXTURE : TEXTURE;
	}

	@Override
	public Identifier getAnimationResource(TheQueenOfHatred animatable) {
		return animatable.isPhaseThree() ? SNAKE_ANIMATION : ANIMATION;
	}
}
