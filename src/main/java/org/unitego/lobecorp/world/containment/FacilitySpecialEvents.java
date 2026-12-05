package org.unitego.lobecorp.world.containment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.damage.ILcDamageContextHolder;
import org.unitego.lobecorp.events.ContainmentEvents;
import org.unitego.lobecorp.registry.world.containment.AbnormalityCatalogEntries;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.util.entity.damage.MultiDamageUtil;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.SpecimenData;
import org.unitego.lobecorp.world.containment.data.SpecimenState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class FacilitySpecialEvents {
	public static final int APOCALYPSE_RESEARCH = 30;
	public static final int BLESSING_LIMIT = 12;
	private static final int SWAN_COOLDOWN = 40;
	private static final float SWAN_DAMAGE = 3.0F;
	private static final List<UUID> NO_BIRDS = List.of();

	private FacilitySpecialEvents() {
	}

	public static Optional<ThreeBirds> startThreeBirds(Map<UUID, SpecimenData> specimens, UUID starter) {
		var triggering = specimens.get(starter);
		var species = List.of(AbnormalityCatalogEntries.PUNISHING_BIRD, AbnormalityCatalogEntries.BIG_BIRD,
				AbnormalityCatalogEntries.JUDGEMENT_BIRD);
		if (!species.contains(triggering.definition())) {
			return Optional.empty();
		}

		var origin = triggering.lastPosition().or(triggering::unit).orElse(null);
		if (origin == null) {
			return Optional.empty();
		}

		var birds = new ArrayList<UUID>(species.size());
		for (var key : species) {
			var bird = specimens.entrySet().stream().filter(entry -> {
				var specimen = entry.getValue();
				return specimen.definition().equals(key) && specimen.state() == SpecimenState.BREACHED
						&& specimen.lastPosition().or(specimen::unit).filter(position -> position.dimension().equals(origin.dimension())).isPresent();
			}).map(Map.Entry::getKey).min(Comparator.comparing(UUID::toString)).orElse(null);
			if (bird == null) {
				return Optional.empty();
			}
			birds.add(bird);
		}
		return Optional.of(new ThreeBirds(birds, NO_BIRDS, starter));
	}

	public static boolean directMelee(DamageSource source, LivingEntity defender) {
		return source.getEntity() instanceof LivingEntity attacker && attacker != defender
				&& source.getDirectEntity() == attacker && !source.is(DamageTypeTags.IS_PROJECTILE)
				&& !source.is(LcDamageTypes.SOUL_COMPENSATION)
				&& !source.is(LcDamageTypes.WORK_RETALIATION.key(LcDamageType.SPIRIT))
				&& (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK)
				|| source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)
				|| source.is(DamageTypes.MACE_SMASH) || source.is(DamageTypes.SPEAR) || source.is(DamageTypes.STING)
				|| Boolean.TRUE.equals(source.lobecorp$getHitboxMelee()));
	}

	public static void retaliate(LivingDamageEvent.Post event) {
		var defender = event.getEntity();
		var source = event.getSource();
		var context = ((ILcDamageContextHolder) event).lobecorp$getDamageContext();
		if (event.getHealthDamage() <= 0 || context != null && context.resourceOnly()
				|| !(defender.level() instanceof ServerLevel level) || !directMelee(source, defender)
				|| !(source.getEntity() instanceof LivingEntity attacker) || !attacker.isAlive() || attacker.level() != level) {
			return;
		}

		var server = level.getServer();
		var ledger = FacilitySavedData.get(server);
		var specimen = ContainmentEvents.boundSpecimen(defender).orElse(null);
		if (specimen != null && ledger.tryStartSwanRetaliation(specimen, defender.getUUID(),
				server.overworld().getGameTime(), SWAN_COOLDOWN)) {
			var retaliation = LcDamageTypes.source(level, LcDamageTypes.WORK_RETALIATION.key(LcDamageType.SPIRIT), defender, defender);
			MultiDamageUtil.dispatch(level, attacker, retaliation,
					List.of(new MultiDamageUtil.Part(LcDamageType.SPIRIT, SWAN_DAMAGE)), true);
		}
	}

	public static final class ThreeBirds {
		private static final Codec<List<UUID>> BIRDS = UUIDUtil.CODEC.listOf(0, 3).validate(birds ->
				new HashSet<>(birds).size() == birds.size() ? DataResult.success(birds) : DataResult.error(() -> "Duplicate bird"));
		public static final Codec<ThreeBirds> CODEC = RecordCodecBuilder.<ThreeBirds>create(instance -> instance.group(
				BIRDS.validate(birds -> birds.size() == 3 ? DataResult.success(birds) : DataResult.error(() -> "Expected three birds"))
						.fieldOf("specimens").forGetter(ThreeBirds::specimens),
				BIRDS.optionalFieldOf("suppressed", List.of()).forGetter(value -> value.suppressed),
				UUIDUtil.CODEC.fieldOf("starter").forGetter(ThreeBirds::starter)
		).apply(instance, ThreeBirds::new)).validate(value ->
				value.specimens.containsAll(value.suppressed) && value.remaining() > 0
						? DataResult.success(value) : DataResult.error(() -> "Invalid suppression progress"));

		private final List<UUID> specimens;
		private final List<UUID> suppressed;
		private final UUID starter;

		private ThreeBirds(List<UUID> specimens, List<UUID> suppressed, UUID starter) {
			this.specimens = List.copyOf(specimens);
			this.suppressed = List.copyOf(suppressed);
			this.starter = starter;
		}

		public List<UUID> specimens() {
			return specimens;
		}

		public UUID starter() {
			return starter;
		}

		public int remaining() {
			return specimens.size() - suppressed.size();
		}

		public ThreeBirds suppress(UUID specimen) {
			if (!specimens.contains(specimen) || suppressed.contains(specimen)) {
				return this;
			}
			var next = new ArrayList<>(suppressed);
			next.add(specimen);
			return new ThreeBirds(specimens, next, starter);
		}
	}
}
