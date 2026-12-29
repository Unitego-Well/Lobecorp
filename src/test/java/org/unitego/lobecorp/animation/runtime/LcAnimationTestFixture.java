package org.unitego.lobecorp.animation.runtime;

import com.geckolib.cache.animation.BakedAnimations;
import java.io.ByteArrayInputStream;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.behavior.LcRootMotion;
import org.unitego.lobecorp.animation.definition.ILcAnimationBehavior;
import org.unitego.lobecorp.animation.definition.LcAnimationBehaviorKey;
import org.unitego.lobecorp.animation.definition.LcAnimationDefinition;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy;
import org.unitego.lobecorp.animation.resource.LcAnimationContent;
import org.unitego.lobecorp.animation.resource.LcAnimationResources;
import org.unitego.lobecorp.animation.resource.LcGeckoResources;
import org.unitego.lobecorp.attachment.ILcTransformTarget;
import org.unitego.lobecorp.attachment.LcAttachments;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitions;
import org.unitego.seedoflight.api.transform.LcTransform;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class LcAnimationTestFixture implements AutoCloseable {
	public static final String QUERY = "q.amplitude";
	private static final Identifier RESOURCE = Identifier.parse("lobecorp:runtime_contract_test");
	private static final String MODEL = """
			{"format_version":"1.12.0","minecraft:geometry":[{
			  "description":{"identifier":"geometry.runtime_contract_test","texture_width":16,"texture_height":16},
			  "bones":[{"name":"root","pivot":[0,0,0]}]
			}]}
			""";
	private static final String ANIMATION = """
			{"format_version":"1.8.0","animations":{"test":{
			  "loop":%s,"animation_length":1.0,
			  "bones":{"root":{"position":[0,0,"-16 * q.amplitude * (q.anim_time + 1)"]}}
			}}}
			""";

	private final AtomicLong clock = new AtomicLong();
	private final ServerLevel level;
	private final TestResources resources;
	private boolean closed;

	public LcAnimationTestFixture() {
		this(true);
	}

	public LcAnimationTestFixture(boolean looping) {
		level = mock(ServerLevel.class);
		when(level.getGameTime()).thenAnswer(_ -> clock.get());
		resources = new TestResources(ANIMATION.formatted(looping));
	}

	public ServerLevel level() {
		return level;
	}

	public void tick() {
		clock.incrementAndGet();
		LcServerAnimations.finishTick(level);
	}

	public LcAnimationDefinition.Builder<?> definition(LcAnimationBehaviorKey<State> key) {
		return LcAnimationDefinition.wrap(RESOURCE, RESOURCE, "test")
				.behavior(key)
				.query(QUERY, context -> context.instance().behavior(key).amplitude())
				.at(0, instance -> instance.behavior(key).zeroActions++)
				.rootMotion(LcRootMotion.direct("root", Set.of(LcRootMotion.Axis.Z), false))
				.playerAnimation(LcPlayerAnimationPolicy.fullOverride().withFadeTicks(0, 3));
	}

	public LcAnimationInstance play(LcAnimationDefinition definition) {
		return play(definition, new Target(level));
	}

	public LcAnimationInstance play(LcAnimationDefinition definition, ILcTransformTarget target) {
		var id = Identifier.parse("lobecorp:runtime_test_" + UUID.randomUUID());
		var reference = new LcAnimationDefinitionRef(id, () -> definition);
		return Objects.requireNonNull(LcServerAnimations.play(level, target, reference));
	}

	@Override
	public void close() {
		if (closed) {
			return;
		}
		closed = true;
		try {
			try {
				LcServerAnimations.clear(level);
			} finally {
				LcAttachments.clear(level);
			}
		} finally {
			resources.restore();
		}
	}

	private static class TestResources extends LcAnimationResources {
		private static final VarHandle CURRENT = field(LcAnimationResources.class, "current", LcAnimationResources.class);
		private static final VarHandle DERIVED = field(LcGeckoResources.class, "SERVER_DERIVED", Map.class);
		private static final VarHandle BAKED = field(LcGeckoResources.class, "SERVER_BAKED", Map.class);
		private final @Nullable LcAnimationResources previous = (LcAnimationResources) CURRENT.getVolatile();
		private final Map<String, LcAnimationContent> derived = Map.copyOf(derivedCache());
		private final Map<Identifier, BakedAnimations> baked = Map.copyOf(bakedCache());

		private TestResources(String animation) {
			var pack = mock(PackResources.class);
			var models = new HashMap<Identifier, Resource>();
			var animations = new HashMap<Identifier, Resource>();
			addResource(models, pack, RESOURCE, MODEL_DIRECTORY, ".geo.json", MODEL);
			addResource(animations, pack, RESOURCE, ANIMATION_DIRECTORY, ".animation.json", animation);
			for (var reference : LcAnimationDefinitions.mirrored()) {
				var definition = reference.resolve();
				addResource(models, pack, definition.modelId(), MODEL_DIRECTORY, ".geo.json", null);
				addResource(animations, pack, definition.animationId(), ANIMATION_DIRECTORY, ".animation.json", null);
			}
			var manager = mock(ResourceManager.class);
			when(manager.listResources(eq(MODEL_DIRECTORY), any())).thenReturn(models);
			when(manager.listResources(eq(ANIMATION_DIRECTORY), any())).thenReturn(animations);
			var profiler = InactiveProfiler.INSTANCE;
			try {
				apply(prepare(manager, profiler), manager, profiler);
			} catch (RuntimeException | Error failure) {
				restore();
				throw failure;
			}
		}

		private static VarHandle field(Class<?> owner, String name, Class<?> type) {
			try {
				return MethodHandles.privateLookupIn(owner, MethodHandles.lookup()).findStaticVarHandle(owner, name, type);
			} catch (ReflectiveOperationException exception) {
				throw new ExceptionInInitializerError(exception);
			}
		}

		@SuppressWarnings("unchecked")
		private static Map<String, LcAnimationContent> derivedCache() {
			return (Map<String, LcAnimationContent>) DERIVED.get();
		}

		@SuppressWarnings("unchecked")
		private static Map<Identifier, BakedAnimations> bakedCache() {
			return (Map<Identifier, BakedAnimations>) BAKED.get();
		}

		private static void addResource(Map<Identifier, Resource> files, PackResources pack, Identifier id,
		                                String directory, String suffix, @Nullable String text) {
			var file = id.withPath(directory + "/" + id.getPath() + suffix);
			files.computeIfAbsent(file, key -> new Resource(pack, () -> text == null
					? Objects.requireNonNull(LcAnimationTestFixture.class.getResourceAsStream("/data/" + key.getNamespace() + "/" + key.getPath()), key::toString)
					: new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8))));
		}

		private void restore() {
			derivedCache().clear();
			derivedCache().putAll(derived);
			bakedCache().clear();
			bakedCache().putAll(baked);
			CURRENT.setVolatile(previous);
		}
	}

	private static class Target implements ILcTransformTarget {
		private final ServerLevel level;
		private LcTransform transform = LcTransform.identity();

		private Target(ServerLevel level) {
			this.level = level;
		}

		@Override
		public Level level() {
			return level;
		}

		@Override
		public LcTransform transform() {
			return transform;
		}

		@Override
		public void applyTransform(LcTransform transform) {
			this.transform = transform;
		}
	}

	public static class State implements ILcAnimationBehavior {
		private double amplitude = 1;
		private double startAmplitude = 1;
		private double startTime = -1;
		private Double pendingAmplitude;
		private boolean invalid;
		private boolean failOnTick;
		private boolean failOnStart;
		private boolean stopOnStart;
		private int starts;
		private int stops;
		private int reads;
		private int readsBeforeStart;
		private int zeroActions;
		private int actions;

		public double amplitude() {
			reads++;

			if (starts == 0) {
				readsBeforeStart++;
			}

			if (invalid) {
				throw new IllegalStateException("Invalid animation test state");
			}

			return amplitude;
		}

		public void setAmplitude(double value) {
			amplitude = value;
		}

		public void queueAmplitude(double value) {
			pendingAmplitude = value;
		}

		public void setInvalid(boolean value) {
			invalid = value;
		}

		public void failOnNextTick() {
			failOnTick = true;
		}

		public State startAmplitude(double value) {
			startAmplitude = value;
			return this;
		}

		public State startTime(double value) {
			startTime = value;
			return this;
		}

		public State failOnStart() {
			failOnStart = true;
			return this;
		}

		public State stopOnStart() {
			stopOnStart = true;
			return this;
		}

		public int starts() {
			return starts;
		}

		public int stops() {
			return stops;
		}

		public int reads() {
			return reads;
		}

		public int readsBeforeStart() {
			return readsBeforeStart;
		}

		public int zeroActions() {
			return zeroActions;
		}

		public int actions() {
			return actions;
		}

		public void action() {
			actions++;
		}

		@Override
		public void onStart(LcAnimationInstance instance) {
			starts++;
			amplitude = startAmplitude;

			if (startTime >= 0) {
				instance.seek(startTime);
			}

			if (failOnStart) {
				throw new IllegalStateException("Animation test startup failure");
			}

			if (stopOnStart) {
				instance.stop();
			}
		}

		@Override
		public void onTick(LcAnimationContext context) {
			if (failOnTick) {
				invalid = true;
				context.instance().rebasePose();
			}

			if (pendingAmplitude != null) {
				amplitude = pendingAmplitude;
				pendingAmplitude = null;
				context.instance().rebasePose();
			}
		}

		@Override
		public void onStop(LcAnimationInstance instance) {
			stops++;
		}
	}
}
