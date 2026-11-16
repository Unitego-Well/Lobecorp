package org.unitego.lobecorp.animation.runtime;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.CloseableResourceManager;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.NullMarked;
import org.unitego.lobecorp.animation.behavior.LcRootMotion;
import org.unitego.lobecorp.animation.definition.ILcAnimationBehavior;
import org.unitego.lobecorp.animation.definition.LcAnimationBehaviorKey;
import org.unitego.lobecorp.animation.definition.LcAnimationDefinition;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy;
import org.unitego.lobecorp.animation.resource.LcAnimationContent;
import org.unitego.lobecorp.animation.resource.LcAnimationResources;
import org.unitego.lobecorp.attachment.ILcTransformTarget;
import org.unitego.lobecorp.attachment.LcAttachments;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;

import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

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

	public LcAnimationTestFixture() {
		this(true);
	}

	public LcAnimationTestFixture(boolean looping) {
		var resources = new TestResources(ANIMATION.formatted(looping));
		var managers = mock(ReloadableServerResources.class);
		when(managers.getListener(LcAnimationResources.KEY)).thenReturn(resources);
		var serverResources = new MinecraftServer.ReloadableResources(mock(CloseableResourceManager.class), managers);
		var server = mock(MinecraftServer.class);
		when(server.getServerResources()).thenReturn(serverResources);
		level = mock(ServerLevel.class);
		when(level.getServer()).thenReturn(server);
		when(level.getGameTime()).thenAnswer(_ -> clock.get());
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
		try {
			LcServerAnimations.clear(level);
		} finally {
			LcAttachments.clear(level);
		}
	}

	@NullMarked
	private static class TestResources extends LcAnimationResources {
		private final LcAnimationContent content;

		private TestResources(String animation) {
			content = LcAnimationContent.of(RESOURCE, RESOURCE, MODEL, animation);
		}

		@Override
		public LcAnimationContent resolve(Identifier modelId, Identifier animationId) {
			if (!RESOURCE.equals(modelId) || !RESOURCE.equals(animationId)) {
				throw new NoSuchElementException(modelId + "/" + animationId);
			}

			return content;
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
