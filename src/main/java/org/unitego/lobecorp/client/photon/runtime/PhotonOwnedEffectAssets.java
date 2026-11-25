package org.unitego.lobecorp.client.photon.runtime;

import com.lowdragmc.lowdraglib2.Platform;
import com.lowdragmc.photon.client.compat.iris.IrisCompat;
import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.PreloadContext;
import com.lowdragmc.photon.client.fx.timeline.AnimationTrack;
import com.lowdragmc.photon.client.fx.timeline.Timeline;
import com.lowdragmc.photon.client.fx.timeline.property.ConfigPropertyType;
import com.lowdragmc.photon.client.gameobject.FXInstanceObject;
import com.lowdragmc.photon.client.gameobject.IFXObject;
import com.lowdragmc.photon.client.gameobject.emitter.Emitter;
import com.lowdragmc.photon.client.gameobject.emitter.aratrail.AraTrailEmitter;
import com.lowdragmc.photon.client.gameobject.emitter.beam.BeamEmitter;
import com.lowdragmc.photon.client.gameobject.emitter.data.InstancedRendererSetting;
import com.lowdragmc.photon.client.gameobject.emitter.data.RendererSetting;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.TextureMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.particle.ParticleRendererSetting;
import com.lowdragmc.photon.client.gameobject.emitter.trail.TrailEmitter;
import com.lowdragmc.photon.client.render.PhotonPipelines;
import com.lowdragmc.photon.client.render.PhotonRenderTypes;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.client.photon.playback.spawn.PhotonChildSpawner;
import org.unitego.lobecorp.client.photon.render.PhotonIrisPipelineAccess;
import org.unitego.lobecorp.client.photon.runtime.creation.PhotonRuntimeFactory;
import org.unitego.lobecorp.config.photon.playback.PhotonSpawnConfig;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/// 仅处理资源定义，不建立运行实例；共享纹理和管线由原有管理器持有。
public class PhotonOwnedEffectAssets {
	private static final Map<PhotonOwnedEffectResources.SourceKey, Map<FX, List<Object>>> PREPARED = new LinkedHashMap<>();
	private static final Map<PhotonOwnedEffectResources.SourceKey, String> DEVICE_STAMPS = new LinkedHashMap<>();
	private static final Map<FX, AuthoringDependencies> AUTHORS = new WeakHashMap<>();
	private static long deviceRevision;
	private static volatile DeviceStampKey cachedDeviceStamp;

	public static void invalidateDeviceResources() {
		deviceRevision++;
	}

	public static String deviceIdentity() {
		return deviceStamp();
	}

	private static String deviceStamp() {
		long revision = deviceRevision;
		int fxGeneration = PhotonOwnedEffectResources.fullCacheRevision();
		long renderGeneration = PhotonRenderTypes.reloadGeneration();
		boolean iris = IrisCompat.isUsingShaderPack();
		String pack = IrisCompat.packName();
		var mode = PhotonRuntimeFactory.mode();
		var cached = cachedDeviceStamp;
		if (cached != null && cached.revision() == revision && cached.fxGeneration() == fxGeneration
				&& cached.renderGeneration() == renderGeneration && cached.iris() == iris
				&& Objects.equals(cached.pack(), pack) && cached.mode() == mode) {
			return cached.value();
		}
		var value = revision + ":" + fxGeneration + ":" + renderGeneration + ":" + iris + ":" + pack + ":" + mode;
		cachedDeviceStamp = new DeviceStampKey(revision, fxGeneration, renderGeneration, iris, pack, mode, value);
		return value;
	}

	public static boolean deviceCurrent(PhotonOwnedEffectResources.SourceKey source) {
		return deviceStamp().equals(DEVICE_STAMPS.get(source));
	}

	/// 只读判断：当前设备 stamp 是否已与已准备 stamp 不同；不触发任何准备或设备操作。
	public static boolean devicePending(PhotonOwnedEffectResources.SourceKey source) {
		return !deviceCurrent(source);
	}

	public static void prepare(FX definition, PhotonOwnedEffectResources.SourceKey source) {
		if (!Minecraft.getInstance().isSameThread()) {
			throw new IllegalStateException("静态资源准备必须在客户端线程");
		}
		var stamp = deviceStamp();
		if (!stamp.equals(DEVICE_STAMPS.get(source))) {
			invalidate(source);
		}
		var retained = PREPARED.computeIfAbsent(source, _ -> new IdentityHashMap<>());
		try {
			prepare(definition, source, retained, new HashSet<>(), 0);
			DEVICE_STAMPS.put(source, stamp);
		} catch (RuntimeException failure) {
			invalidate(source);
			throw failure;
		}
	}

	private static void prepare(FX definition, PhotonOwnedEffectResources.SourceKey source,
	                            Map<FX, List<Object>> retained, Set<Identifier> path, int depth) {
		if (retained.containsKey(definition)) {
			return;
		}
		if (depth > PhotonSpawnConfig.MAX_DEPTH) {
			throw new IllegalArgumentException("自有特效子资源深度超限");
		}
		PhotonChildSpawner.bindPreloadDefinition(definition.getFxData());
		var context = new PreloadContext() {
			@Override
			public void texture(Identifier id) {
				Minecraft.getInstance().getTextureManager().getTexture(id);
			}

			@Override
			public void onRenderThread(Runnable job) {
				PhotonIrisPipelineAccess.useNativePipeline(job);
			}

			@Override
			public void fx(Identifier id) {
				if (!path.add(id)) {
					throw new IllegalArgumentException("自有特效子资源循环：" + id);
				}
				try {
					prepare(PhotonOwnedEffectResources.resolveDefinition(id, source), source, retained, path, depth + 1);
				} finally {
					path.remove(id);
				}
			}

			@Override
			public boolean isAnimated(IFXObject object, String propertyPath) {
				var timelines = new ArrayList<Timeline>();
				timelines.add(definition.getFxData().timeline());
				for (var candidate : definition.getFxData().objects()) {
					if (candidate instanceof FXInstanceObject instance) {
						timelines.add(instance.getTimeline());
					}
				}
				for (var timeline : timelines) {
					for (var track : timeline.leafTracks(false)) {
						if (track.mute() || !(track instanceof AnimationTrack animation)
								|| !object.id().equals(animation.targetId())) {
							continue;
						}
						for (var property : animation.properties()) {
							if (property.type() instanceof ConfigPropertyType config && config.storeKey().equals(propertyPath)) {
								return true;
							}
						}
					}
				}
				return false;
			}
		};
		var assets = new ArrayList<Object>();
		for (var object : definition.getFxData().objects()) {
			if (object instanceof Emitter emitter) {
				prepareMaterials(emitter.rendererRuntime(), emitter.geometryMode(), variants(emitter));
			}
			object.preload(context);
			if (object instanceof PhotonChildSpawner child && child.config.source == PhotonSpawnConfig.Source.FX) {
				var id = child.config.fxLocation;
				if (id == null || !path.add(id)) {
					throw new IllegalArgumentException("自有特效子资源缺失或循环：" + id);
				}
				try {
					var nested = PhotonOwnedEffectResources.resolveDefinition(id, source);
					prepare(nested, source, retained, path, depth + 1);
					assets.add(nested);
				} finally {
					path.remove(id);
				}
			}
		}

		var location = definition.getFxLocation();
		var identity = source.kind().name() + ":" + source.effectId() + ":" + (source.workspace() == null ? "" : source.workspace() + ":") +
				(location == null ? definition.getFxData().objects().stream().map(IFXObject::getName).toList() : location);
		if (PhotonRuntimeFactory.mode() != PhotonRuntimeFactory.Mode.NATIVE) {
			var preparedDefinition = PhotonRuntimeFactory.registerPreparedSource(definition,
					new PhotonRuntimeFactory.PreparedSourceKey(identity, source.revision()));

			try {
				for (var node : preparedDefinition.nodes()) {
					node.prepareStatic();
				}
			} catch (IOException failure) {
				PhotonRuntimeFactory.unregisterPreparedSource(definition);
				throw new UncheckedIOException("自有实例静态准备失败", failure);
			} catch (RuntimeException failure) {
				PhotonRuntimeFactory.unregisterPreparedSource(definition);
				throw failure;
			}
		}

		retained.put(definition, List.copyOf(assets));
	}

	private static void prepareMaterials(RendererSetting.Runtime renderer, VertexFormat.Mode mode) {
		prepareMaterials(renderer, mode, List.of());
	}

	private static void precompile(RenderPipeline pipeline) {
		PhotonIrisPipelineAccess.useNativePipeline(() -> {
			if (!RenderSystem.getDevice().precompilePipeline(pipeline).isValid()) {
				throw new IllegalStateException("自有材质管线编译失败");
			}
		});
	}

	private static List<PhotonPipelines.InstancedVariant> variants(Emitter emitter) {
		if (emitter.rendererRuntime() instanceof ParticleRendererSetting.Runtime tile) {
			if (!tile.isUseGPUInstance()) {
				return List.of();
			}
			if (tile.getRenderMode() == ParticleRendererSetting.Mode.Model && tile.getModel() != null) {
				return List.of(PhotonPipelines.InstancedVariant.TILE, tile.isTangent() ? PhotonPipelines.InstancedVariant.MODEL_TANGENT : PhotonPipelines.InstancedVariant.MODEL);
			}
			return List.of(PhotonPipelines.InstancedVariant.TILE);
		}
		if (!(emitter.rendererRuntime() instanceof InstancedRendererSetting.Runtime instanced) || !instanced.isUseGPUInstance()) {
			return List.of();
		}
		return switch (emitter) {
			case BeamEmitter ignored -> List.of(PhotonPipelines.InstancedVariant.BEAM);
			case TrailEmitter ignored -> List.of(PhotonPipelines.InstancedVariant.TRAIL);
			case AraTrailEmitter ignored ->
					List.of(PhotonPipelines.InstancedVariant.ARA, PhotonPipelines.InstancedVariant.ARA_TUBE);
			default -> List.of();
		};
	}

	private static void prepareMaterials(RendererSetting.Runtime renderer, VertexFormat.Mode mode, List<PhotonPipelines.InstancedVariant> variants) {
		for (var setting : renderer.getMaterials()) {
			var type = setting.getRenderType(mode);
			if (type == null) {
				throw new IllegalStateException("自有材质未能创建渲染类型");
			}
			var info = PhotonRenderTypes.drawInfo(type);
			if (info == null) {
				throw new IllegalStateException("自有材质缺少可准备的渲染描述");
			}
			precompile(info.programs().main());
			var cpuData = PhotonRenderTypes.cpuDataPipeline(info);
			if (cpuData != null) {
				precompile(cpuData);
			}
			if (!variants.isEmpty()) {
				var instancedType = mode == VertexFormat.Mode.QUADS ? type : setting.getRenderType(VertexFormat.Mode.QUADS);
				var instancedInfo = instancedType == null ? null : PhotonRenderTypes.drawInfo(instancedType);
				var recipe = instancedInfo == null ? null : instancedInfo.instanced();
				if (recipe != null) {
					for (var variant : variants) {
						var graph = instancedInfo.bindings().graph();
						if (graph != null) {
							precompile(PhotonPipelines.graphShader(graph.compiled(), variant, recipe.key(), graph.usedChannelMask(), graph.usesCustomData()));
						} else if (recipe.source() != null) {
							var pipeline = recipe.source().pipeline(variant, false);
							if (pipeline != null) {
								precompile(pipeline);
							}
						} else if (recipe.customShaderKey() != null) {
							precompile(PhotonPipelines.instancedCustomShader(variant, recipe.customShaderKey()));
						} else {
							precompile(PhotonPipelines.instancedHdrParticle(variant, recipe.hdrFragment(), recipe.key()));
						}
					}
				}
			}
			if (info.bindings().binder() != null) {
				info.bindings().binder().prepare();
			}
			var manager = Minecraft.getInstance().getTextureManager();
			info.bindings().textures().values().forEach(manager::getTexture);
			if (info.bindings().customUniforms() != null) {
				info.bindings().customUniforms().prepareUpload();
			}
			if (info.bindings().graph() != null) {
				info.bindings().graph().material().prepareUniforms();
			}
		}
	}

	/// 客户端只捕获内存 NBT 与依赖清单；文件和资源流的内容确认放到 worker。
	public static CompletableFuture<String> probeAuthoring(FX definition) {
		var memory = definition.serializeNBT(Platform.getFrozenRegistry()).toString();
		var dependencies = AUTHORS.computeIfAbsent(definition, _ -> new AuthoringDependencies());
		var resources = List.copyOf(dependencies.resources.keySet());
		var manager = Minecraft.getInstance().getResourceManager();
		return CompletableFuture.supplyAsync(() -> {
			try {
				var digest = MessageDigest.getInstance("SHA-256");
				digest.update(memory.getBytes(StandardCharsets.UTF_8));
				for (var id : resources) {
					digest.update(id.toString().getBytes(StandardCharsets.UTF_8));
					var resource = manager.getResource(id);
					if (resource.isEmpty()) {
						digest.update("missing".getBytes(StandardCharsets.UTF_8));
						continue;
					}
					try (var input = resource.get().open()) {
						digest.update(resource.get().sourcePackId().getBytes(StandardCharsets.UTF_8));
						digest.update(streamFingerprint(input).getBytes(StandardCharsets.UTF_8));
					}
				}
				return HexFormat.of().formatHex(digest.digest());
			} catch (IOException failure) {
				throw new UncheckedIOException(failure);
			} catch (NoSuchAlgorithmException impossible) {
				throw new AssertionError(impossible);
			}
		});
	}

	/// 在显式打开或新修订提交后发现依赖；tick 轮询只使用独占清单异步确认内容。
	public static String authoringFingerprint(FX definition) {
		var dependencies = AUTHORS.computeIfAbsent(definition, _ -> new AuthoringDependencies());
		try {
			long generation = PhotonOwnedEffectResources.resourceRevision();
			String memory = definition.serializeNBT(Platform.getFrozenRegistry()).toString();
			boolean reset = dependencies.generation != generation;
			if (reset) {
				dependencies.resources.clear();
				dependencies.probe = 0;
				dependencies.value = "";
			}
			boolean changed = reset || !memory.equals(dependencies.memory);
			int dependencyCount = dependencies.resources.size();
			if (dependencyCount > 0) {
				int probe = Math.floorMod(dependencies.probe++, dependencyCount);
				var id = new ArrayList<>(dependencies.resources.keySet()).get(probe);
				var next = resourceFingerprint(id);
				changed |= !next.equals(dependencies.resources.put(id, next));
			}
			if (changed || dependencies.value.isEmpty()) {
				var resources = new HashSet<Identifier>();
				var digest = MessageDigest.getInstance("SHA-256");
				fingerprint(definition, digest, new HashSet<>(), 0, dependencies, resources);
				dependencies.resources.keySet().retainAll(resources);
				dependencies.value = HexFormat.of().formatHex(digest.digest());
				dependencies.generation = generation;
				dependencies.memory = memory;
			}
			return dependencies.value;
		} catch (IOException failure) {
			dependencies.value = "";
			throw new UncheckedIOException(failure);
		} catch (NoSuchAlgorithmException impossible) {
			throw new AssertionError(impossible);
		}
	}

	private static String streamFingerprint(InputStream input) throws IOException {
		try {
			var digest = MessageDigest.getInstance("SHA-256");
			var buffer = new byte[8192];
			int count;
			while ((count = input.read(buffer)) != -1) {
				digest.update(buffer, 0, count);
			}
			return HexFormat.of().formatHex(digest.digest());
		} catch (NoSuchAlgorithmException impossible) {
			throw new AssertionError(impossible);
		}
	}

	private static String resourceFingerprint(Identifier id) throws IOException {
		var resource = Minecraft.getInstance().getResourceManager().getResource(id);
		if (resource.isEmpty()) {
			return "missing";
		}
		try (var input = resource.get().open()) {
			return resource.get().sourcePackId() + ":" + streamFingerprint(input);
		}
	}

	private static void fingerprintResource(Identifier id, MessageDigest digest, AuthoringDependencies dependencies,
	                                        Set<Identifier> resources) throws IOException {
		resources.add(id);
		var value = dependencies.resources.get(id);
		if (value == null) {
			value = resourceFingerprint(id);
			dependencies.resources.put(id, value);
		}
		digest.update(id.toString().getBytes(StandardCharsets.UTF_8));
		digest.update(value.getBytes(StandardCharsets.UTF_8));
	}

	private static void fingerprint(FX definition, MessageDigest digest, Set<Identifier> path, int depth,
	                                AuthoringDependencies dependencies, Set<Identifier> resources) throws IOException {
		if (depth > PhotonSpawnConfig.MAX_DEPTH) {
			throw new IOException("作者子资源深度超限");
		}
		digest.update(definition.serializeNBT(Platform.getFrozenRegistry()).toString().getBytes(StandardCharsets.UTF_8));
		for (var object : definition.getFxData().objects()) {
			if (object instanceof Emitter emitter) {
				for (var material : emitter.rendererRuntime().getMaterials()) {
					if (material.getMaterial() instanceof TextureMaterial texture) {
						fingerprintResource(texture.getTexture(), digest, dependencies, resources);
					}
				}
			}
			if (object instanceof PhotonChildSpawner child && child.config.source == PhotonSpawnConfig.Source.FX) {
				var id = child.config.fxLocation;
				if (id == null || !path.add(id)) {
					throw new IOException("作者子资源缺失或循环：" + id);
				}
				try {
					fingerprintResource(Identifier.fromNamespaceAndPath(id.getNamespace(), "fx/" + id.getPath() + ".fx"), digest, dependencies, resources);
					var key = new PhotonOwnedEffectResources.SourceKey(id, PhotonOwnedEffectResources.SourceKind.AUTHORING, 0);
					fingerprint(PhotonOwnedEffectResources.resolveDefinition(id, key), digest, path, depth + 1, dependencies, resources);
				} finally {
					path.remove(id);
				}
			}
		}
	}

	public static void invalidate(PhotonOwnedEffectResources.SourceKey source) {
		var prepared = PREPARED.remove(source);
		if (prepared != null) {
			prepared.keySet().forEach(PhotonRuntimeFactory::unregisterPreparedSource);
		}
		DEVICE_STAMPS.remove(source);
	}

	public static boolean prepared(PhotonOwnedEffectResources.SourceKey source) {
		return PREPARED.containsKey(source) && !PREPARED.get(source).isEmpty() && deviceCurrent(source);
	}

	private record DeviceStampKey(long revision, int fxGeneration, long renderGeneration, boolean iris,
	                              String pack, PhotonRuntimeFactory.Mode mode, String value) {
	}

	private static class AuthoringDependencies {
		private final Map<Identifier, String> resources = new LinkedHashMap<>();
		private long generation = -1;
		private String memory = "";
		private String value = "";
		private int probe;
	}
}
