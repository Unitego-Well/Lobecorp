package org.unitego.lobecorp.client.render;

import net.irisshaders.iris.Iris;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.vertices.ImmediateState;
import net.neoforged.fml.ModList;
import org.unitego.lobecorp.client.render.pit.IPitTerrainMaskSupport;
import java.util.function.Supplier;

/// 可选Iris依赖边界；原生离屏绘制期间恢复所有临时状态。
public class IrisRenderBridge {
	public static boolean active() {
		return ModList.get().isLoaded("iris") && Access.active();
	}

	public static boolean shadowPass() {
		return ModList.get().isLoaded("iris") && Access.shadowPass();
	}

	public static boolean supportsTerrainPitMask() {
		return !active() || Access.supportsTerrainPitMask();
	}

	public static boolean reverseDepth() {
		return active() && Access.reverseDepth();
	}

	public static void nativeDraw(Runnable draw) {
		if (ModList.get().isLoaded("iris")) {
			Access.nativeDraw(draw);
		} else {
			draw.run();
		}
	}

	private static class Access {
		private static <T> T nativeProgram(Supplier<T> resolve) {
			boolean previous = ImmediateState.bypass;
			try {
				ImmediateState.bypass = true;
				return resolve.get();
			} finally {
				ImmediateState.bypass = previous;
			}
		}
		private static boolean supportsTerrainPitMask() {
			var pipeline = Iris.getPipelineManager().getPipelineNullable();
			return pipeline != null && pipeline.getSodiumPrograms() instanceof IPitTerrainMaskSupport support
					&& support.lobecorp$supportsTerrainMask();
		}

		private static boolean active() {
			return IrisApi.getInstance().isShaderPackInUse();
		}

		private static boolean shadowPass() {
			return IrisApi.getInstance().isRenderingShadowPass();
		}

		private static boolean reverseDepth() {
			return IrisApi.getInstance().isReverseZDuringShaders();
		}

		private static void nativeDraw(Runnable draw) {
			boolean bypass = ImmediateState.bypass;
			boolean extended = ImmediateState.renderWithExtendedVertexFormat;
			boolean multiply = ImmediateState.safeToMultiply;
			try {
				ImmediateState.bypass = true;
				ImmediateState.renderWithExtendedVertexFormat = false;
				ImmediateState.safeToMultiply = false;
				draw.run();
			} finally {
				ImmediateState.safeToMultiply = multiply;
				ImmediateState.renderWithExtendedVertexFormat = extended;
				ImmediateState.bypass = bypass;
			}
		}
	}

	public static <T> T worldColorProgram(Supplier<T> resolve) {
		return ModList.get().isLoaded("iris") && Access.active() && !Access.shadowPass() ? Access.nativeProgram(resolve) : resolve.get();
	}
}
