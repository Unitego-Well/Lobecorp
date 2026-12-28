package org.unitego.lobecorp.client.entity.ordeal.indigo.model;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.registry.client.animation.LcDataTickets;
import org.unitego.lobecorp.world.entity.ordeal.indigo.Sweeper;
import org.unitego.lobecorp.world.entity.ordeal.indigo.SweeperVariant;

import java.util.Map;

/// 根据清道夫变种选择模型、动画和纹理资源。
///
/// 资源命名约定：sweeper_&lt;variant&gt;.geo.json / .animation.json / .png
public class SweeperModel extends GeoModel<Sweeper> {
	/// 清道夫尸体纹理资源。
	public static final Identifier TEXTURES_CORPSE = Identifier.fromNamespaceAndPath("containment", "geckolib/textures/entity/sweeper_a_corpse.png");
	/// 清道夫尸体模型资源。
	public static final Identifier MODEL_CORPSE = Identifier.fromNamespaceAndPath("containment", "entity/sweeper_a_corpse");
	/// 清道夫 A 变种纹理资源。
	public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("containment", "geckolib/textures/entity/sweeper_a.png");
	/// 清道夫动画资源。
	public static final Identifier ANIMATION = Identifier.fromNamespaceAndPath("containment", "entity/sweeper_a");
	/// 当前已有资源对应的清道夫外观；缺少独立资源的变种显式回退到 A。
	private static final SweeperResources SWEEPER_A_RESOURCES =
			new SweeperResources(ANIMATION, TEXTURE, ANIMATION);
	/// 清道夫各变体对应的模型、纹理与动画资源。
	private static final Map<SweeperVariant, SweeperResources> RESOURCES = Map.of(
			SweeperVariant.A, SWEEPER_A_RESOURCES,
			SweeperVariant.B, SWEEPER_A_RESOURCES,
			SweeperVariant.C, SWEEPER_A_RESOURCES,
			SweeperVariant.D, SWEEPER_A_RESOURCES);

	private static SweeperResources resources(SweeperVariant variant) {
		return RESOURCES.getOrDefault(variant, SWEEPER_A_RESOURCES);
	}

	private static SweeperVariant variantOf(GeoRenderState renderState) {
		return renderState.getOrDefaultGeckolibData(LcDataTickets.SWEEPER_VARIANT, SweeperVariant.A);
	}

	@Override
	public Identifier getModelResource(GeoRenderState renderState) {
		Boolean isCorpse = renderState.getGeckolibData(LcDataTickets.IS_CORPSE);

		if (isCorpse != null && isCorpse) {
			return MODEL_CORPSE;
		}

		return resources(variantOf(renderState)).model();
	}

	@Override
	public Identifier getTextureResource(GeoRenderState renderState) {
		Boolean isCorpse = renderState.getGeckolibData(LcDataTickets.IS_CORPSE);

		if (isCorpse != null && isCorpse) {
			return TEXTURES_CORPSE;
		}

		return resources(variantOf(renderState)).texture();
	}

	@Override
	public Identifier getAnimationResource(Sweeper sweeper) {
		return resources(sweeper.getVariant()).animation();
	}

	private record SweeperResources(Identifier model, Identifier texture, Identifier animation) {
	}
}
