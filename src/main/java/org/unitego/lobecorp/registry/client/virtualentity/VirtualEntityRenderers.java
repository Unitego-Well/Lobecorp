package org.unitego.lobecorp.registry.client.virtualentity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.unitego.lobecorp.world.virtualentity.MagicStarVirtualEntity;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.client.animation.ILcAnimationDisplay;
import org.unitego.lobecorp.client.animation.LcAnimationDisplays;
import org.unitego.lobecorp.client.virtualentity.IVirtualEntityRenderer;
import org.unitego.lobecorp.registry.world.virtualentity.VirtualEntityTypes;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityType;

import java.util.IdentityHashMap;
import java.util.Map;

public class VirtualEntityRenderers {
	private static final Map<VirtualEntityType<?>, IVirtualEntityRenderer<?>> RENDERERS = new IdentityHashMap<>();
	private static final Identifier SUSPENDED_BELL_TEXTURE = Identifier.withDefaultNamespace("textures/block/gold_block.png");
	public static final IVirtualEntityRenderer<VirtualEntity> DEFAULT =
			(entity, partialTick) -> animationFrame(entity, entity.texture(), partialTick);

	public static void registerDefaults() {
		register(VirtualEntityTypes.MAGIC_STAR.get(), VirtualEntityRenderers::starFrame);
		register(VirtualEntityTypes.SUSPENDED_BELL_HEAD.get(),
				(entity, partialTick) -> animationFrame(entity, SUSPENDED_BELL_TEXTURE, partialTick));
	}

	private static ILcAnimationDisplay.Frame starFrame(MagicStarVirtualEntity star, float partialTick) {
		if (!star.isWeaponStar()) {
			return DEFAULT.extract(star, partialTick);
		}

		var state = new ItemStackRenderState();
		Minecraft.getInstance().getItemModelResolver().updateForTopItem(state, new ItemStack(Items.NETHER_STAR),
				ItemDisplayContext.GROUND, star.level(), null, 0);
		float scale = star.visualScale();
		return (poses, collector, camera, _) -> {
			poses.pushPose();
			try {
				poses.scale(scale, scale, scale);
				poses.mulPose(camera.orientation);
				state.submit(poses, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
			} finally {
				poses.popPose();
			}
		};
	}

	private static ILcAnimationDisplay.Frame animationFrame(VirtualEntity entity, @Nullable Identifier texture,
	                                                       float partialTick) {
		var animation = entity.animation();
		if (animation == null || texture == null) {
			return (_, _, _, _) -> {
			};
		}
		return LcAnimationDisplays.modelFrame(animation, texture, entity.level(), partialTick);
	}

	public static <T extends VirtualEntity> void register(VirtualEntityType<T> type, IVirtualEntityRenderer<T> renderer) {
		if (RENDERERS.putIfAbsent(type, renderer) != null) {
			throw new IllegalStateException("Duplicate virtual entity renderer");
		}
	}

	public static IVirtualEntityRenderer<?> renderer(VirtualEntityType<?> type) {
		return RENDERERS.getOrDefault(type, DEFAULT);
	}

	@SuppressWarnings("unchecked")
	public static <T extends VirtualEntity> IVirtualEntityRenderer<T> renderer(T entity) {
		return (IVirtualEntityRenderer<T>) RENDERERS.getOrDefault(entity.type(), DEFAULT);
	}

	public static boolean isRegistered(VirtualEntityType<?> type) {
		return RENDERERS.containsKey(type);
	}
}
