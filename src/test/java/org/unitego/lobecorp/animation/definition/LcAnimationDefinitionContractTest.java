package org.unitego.lobecorp.animation.definition;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class LcAnimationDefinitionContractTest {
	private static final Identifier RESOURCE = Identifier.parse("lobecorp:animation_contract_test");

	@Test
	public void mixedFactoriesRemainLazyOrderedAndIndependentPerPlayback() {
		var sequence = new AtomicInteger();
		var firstKey = new LcAnimationBehaviorKey<>(LocalBehavior.class,
				() -> new LocalBehavior(sequence.incrementAndGet()));
		var secondKey = new LcAnimationBehaviorKey<>(LocalBehavior.class,
				() -> new LocalBehavior(sequence.incrementAndGet()));
		var definition = LcAnimationDefinition.wrap(RESOURCE, RESOURCE, "test")
				.behavior(() -> new LocalBehavior(sequence.incrementAndGet()))
				.behavior(firstKey)
				.behavior(secondKey)
				.query("q.serial", context -> context.instance().behavior(firstKey).serial())
				.at(0.5, instance -> instance.behavior(secondKey).advance())
				.build();

		assertEquals(0, sequence.get());
		assertEquals(1, definition.behaviorIndex(firstKey));
		assertEquals(2, definition.behaviorIndex(secondKey));

		var firstPlayback = definition.createBehaviors();
		var secondPlayback = definition.createBehaviors();
		assertEquals(List.of(1, 2, 3), firstPlayback.stream()
				.map(LocalBehavior.class::cast)
				.map(LocalBehavior::serial)
				.toList());
		firstKey.type().cast(firstPlayback.get(definition.behaviorIndex(firstKey))).advance();
		assertEquals(3, firstKey.type().cast(firstPlayback.get(definition.behaviorIndex(firstKey))).serial());
		assertEquals(5, firstKey.type().cast(secondPlayback.get(definition.behaviorIndex(firstKey))).serial());
		assertNotSame(firstPlayback.get(definition.behaviorIndex(firstKey)),
				secondPlayback.get(definition.behaviorIndex(firstKey)));
	}

	@Test
	public void keysRejectDuplicatesAndStayScopedToTheBuiltDefinition() {
		var firstKey = new LcAnimationBehaviorKey<>(LocalBehavior.class, () -> new LocalBehavior(1));
		var secondKey = new LcAnimationBehaviorKey<>(LocalBehavior.class, () -> new LocalBehavior(2));
		var builder = LcAnimationDefinition.wrap(RESOURCE, RESOURCE, "test")
				.behavior(firstKey);
		var definition = builder.build();

		assertThrows(IllegalArgumentException.class, () -> builder.behavior(firstKey));
		builder.behavior(secondKey);
		assertThrows(IllegalArgumentException.class, () -> definition.behaviorIndex(secondKey));
		assertEquals(1, definition.createBehaviors().size());
		assertEquals(1, builder.build().behaviorIndex(secondKey));
	}

	@Test
	public void specializedBuilderKeepsItsTypeAfterInheritedConfiguration() {
		var definition = new ExtendedBuilder()
				.query("q.limit", _ -> 0)
				.limit(3)
				.at(0.25, _ -> {})
				.build();

		assertEquals(3, definition.limit());
	}

	private static class LocalBehavior implements ILcAnimationBehavior {
		private int serial;

		private LocalBehavior(int serial) {
			this.serial = serial;
		}

		private int serial() {
			return serial;
		}

		private void advance() {
			serial++;
		}
	}

	private static class ExtendedDefinition extends LcAnimationDefinition {
		private final int limit;

		private ExtendedDefinition(ExtendedBuilder builder) {
			super(builder);
			limit = builder.limit;
		}

		private int limit() {
			return limit;
		}
	}

	private static class ExtendedBuilder extends LcAnimationDefinition.Builder<ExtendedBuilder> {
		private int limit;

		private ExtendedBuilder() {
			super(RESOURCE, RESOURCE, "test");
		}

		@Override
		protected ExtendedBuilder self() {
			return this;
		}

		private ExtendedBuilder limit(int value) {
			limit = value;
			return this;
		}

		@Override
		public ExtendedDefinition build() {
			return new ExtendedDefinition(this);
		}
	}
}
