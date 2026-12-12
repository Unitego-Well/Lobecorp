package org.unitego.lobecorp.world.containment;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.particle.damage.DamageParticles;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.registry.world.effect.LcMobEffects;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.SpecimenData;
import org.unitego.lobecorp.world.containment.data.SpecimenState;
import org.unitego.lobecorp.world.containment.room.ContainmentCoreBlockEntity;
import org.unitego.lobecorp.world.containment.work.WorkRetaliation;
import org.unitego.lobecorp.world.entity.state.EntityStateTags;
import org.unitego.lobecorp.world.entity.state.EntityStateTags.Lease;
import org.unitego.lobecorp.world.item.component.BorrowedToolData;
import org.unitego.lobecorp.world.item.tool.BorrowedAbnormalityToolItem;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

public final class ToolBehavior {
	private static final Map<MinecraftServer, Map<UUID, ActiveLease>> LEASES = new HashMap<>();
	private static final int CONVERSION_INTERVAL = 40;
	private static final int ADJUSTMENT_LEASE_TICKS = 2;
	private static final int HAPPINESS_EXHAUSTION_TICKS = 200;
	public static final Identifier RESEARCH_NOTES_TAG = Lobecorp.id("state.notes_from_a_crazed_researcher");

	public enum Mode {
		INSTANT, CHANNELLED, BORROWED
	}

	public enum Effect {
		NONE(null),
		MIRROR_OF_ADJUSTMENT(Mode.INSTANT),
		SKIN_PROPHECY(Mode.INSTANT),
		PORTRAIT_OF_ANOTHER_WORLD(Mode.INSTANT),
		OLD_FAITH_AND_PROMISE(Mode.INSTANT),
		BACKWARD_CLOCK(Mode.INSTANT),
		WE_CAN_CHANGE_ANYTHING(Mode.CHANNELLED),
		YOU_MUST_BE_HAPPY(Mode.CHANNELLED),
		RESEARCH_NOTES(Mode.BORROWED),
		BEHAVIOR_ADJUSTMENT(Mode.BORROWED);

		private final @Nullable Mode requiredMode;

		Effect(@Nullable Mode requiredMode) {
			this.requiredMode = requiredMode;
		}

		public boolean supports(Mode mode) {
			return requiredMode == null || requiredMode == mode;
		}
	}

	private final Mode mode;
	private final long duration;
	private final @Nullable Identifier stateTag;
	private final AbnormalityTrait interaction;
	private final Effect effect;

	public ToolBehavior(Mode mode, long duration, @Nullable Identifier stateTag, AbnormalityTrait interaction) {
		this(mode, duration, stateTag, interaction, Effect.NONE);
	}

	public ToolBehavior(Mode mode, long duration, @Nullable Identifier stateTag, AbnormalityTrait interaction, Effect effect) {
		this.mode = Objects.requireNonNull(mode);
		if (duration < 0 || mode != Mode.INSTANT && duration == 0) {
			throw new IllegalArgumentException("Invalid tool duration");
		}
		this.duration = duration;
		this.stateTag = stateTag;
		this.interaction = Objects.requireNonNull(interaction);
		this.effect = Objects.requireNonNull(effect);
		if (!effect.supports(mode)) {
			throw new IllegalArgumentException("Tool effect " + effect + " requires a different mode");
		}
	}

	public Mode mode() {
		return mode;
	}

	public Effect effect() {
		return effect;
	}

	public boolean use(ServerPlayer player, UUID facility, UUID specimenId, SpecimenData specimen) {
		var server = player.level().getServer();
		var ledger = FacilitySavedData.get(server);
		var definition = ledger.definition(specimen).orElse(null);
		var current = specimen.behavior();
		long now = server.overworld().getGameTime();
		if (definition == null || specimen.state() != SpecimenState.CONTAINED || !player.isAlive() || player.isSpectator()
				|| ledger.facility(facility).filter(FacilitySavedData.Facility::shiftActive).isEmpty()
				|| ledger.specimen(facility, specimenId).filter(actual -> actual.claimVersion() == specimen.claimVersion()).isEmpty()) {
			return false;
		}
		if (mode == Mode.CHANNELLED && !insideSpecimenRoom(player, specimen)) {
			return false;
		}
		if (current.holder().isPresent()) {
			return current.holder().filter(player.getUUID()::equals).isPresent()
					&& finish(ledger, server, facility, specimenId, specimen, definition, player, true);
		}
		if (mode == Mode.INSTANT) {
			return useInstant(ledger, server, player, facility, specimenId, specimen, definition, now);
		}
		if (current.version() == Long.MAX_VALUE || mode == Mode.BORROWED && player.getInventory().getFreeSlot() < 0) {
			return false;
		}
		var next = new SpecimenBehaviorState(Optional.of(player.getUUID()), current.version() + 1, now, current.charge(), current.cooldownUntil());
		var token = new BorrowedToolData(facility, specimenId, next.version());
		var borrowed = mode == Mode.BORROWED ? BorrowedAbnormalityToolItem.create(token) : null;
		if (!ledger.tryTransitionSpecimen(facility, specimenId, specimen.state(), specimen.claimVersion(), specimen.withBehavior(next))) {
			return false;
		}
		if (borrowed != null) {
			player.getInventory().add(borrowed);
		}
		retain(server, specimenId, player);
		maintainBorrowedEffect(player);
		return true;
	}

	private boolean useInstant(FacilitySavedData ledger, MinecraftServer server, ServerPlayer player, UUID facility,
	                           UUID id, SpecimenData specimen, AbnormalityDefinition definition, long now) {
		var current = specimen.behavior();
		if (current.version() == Long.MAX_VALUE || current.version() > 0 && current.started() == now) {
			return false;
		}
		var plan = InstantToolEffect.prepare(effect, player, ledger, facility, current, now);
		if (plan == null || !plan.beforeCommit.getAsBoolean()) {
			return false;
		}
		var next = specimen.withBehavior(new SpecimenBehaviorState(Optional.empty(), current.version() + 1,
				now, plan.charge, plan.cooldownUntil));
		boolean committed = plan.rewindsMeltdowns ? ledger.tryRewindMeltdowns(facility, id, specimen, next, now)
				: ledger.tryTransitionSpecimen(facility, id, specimen.state(), specimen.claimVersion(), next);
		if (!committed) {
			return false;
		}
		plan.apply.run();
		reward(server, facility, id, next, definition, player, 0);
		ledger.recordToolObservation(facility, specimen.definition(), CatalogResearch.TOOL_OBSERVATION_LIMIT);
		return true;
	}

	public static void tick(MinecraftServer server, @Nullable UUID departing) {
		var ledger = FacilitySavedData.get(server);
		var held = ledger.heldTools();
		var leases = LEASES.get(server);
		if (leases != null && departing == null) {
			for (var specimenId : List.copyOf(leases.keySet())) {
				if (!held.contains(specimenId)) {
					var removed = release(server, specimenId);
					if (removed != null && removed.effect == Effect.BEHAVIOR_ADJUSTMENT) {
						removeAdjustmentIfInactive(ledger, server, removed.player);
					}
				}
			}
		}
		for (var specimenId : held) {
			var facilityId = ledger.findSpecimenFacility(specimenId).orElse(null);
			var specimen = facilityId == null ? null : ledger.specimen(facilityId, specimenId).orElse(null);
			var holder = specimen == null ? null : specimen.behavior().holder().orElse(null);
			if (holder == null || departing != null && !departing.equals(holder)) {
				continue;
			}
			var player = server.getPlayerList().getPlayer(holder);
			var definition = ledger.definition(specimen).orElse(null);
			var tool = definition == null ? null : definition.toolBehavior().orElse(null);
			if (tool == null) {
				ledger.tryTransitionSpecimen(facilityId, specimenId, specimen.state(), specimen.claimVersion(),
						specimen.withBehavior(specimen.behavior().clearHolder()));
				var removed = release(server, specimenId);
				if (removed != null && removed.effect == Effect.BEHAVIOR_ADJUSTMENT) {
					removeAdjustmentIfInactive(ledger, server, removed.player);
				}
			} else if (departing != null || !tool.valid(ledger, server, facilityId, specimenId, specimen, player)) {
				tool.finish(ledger, server, facilityId, specimenId, specimen, definition, player, false);
			} else {
				tool.retain(server, specimenId, player);
				tool.tickEffect(ledger, server, facilityId, specimenId, specimen, player);
			}
		}
	}

	private void tickEffect(FacilitySavedData ledger, MinecraftServer server, UUID facility, UUID id,
	                        SpecimenData specimen, ServerPlayer player) {
		maintainBorrowedEffect(player);
		if (effect != Effect.WE_CAN_CHANGE_ANYTHING) {
			return;
		}
		long now = server.overworld().getGameTime();
		var state = specimen.behavior();
		long elapsed = now - state.started();
		if (elapsed < CONVERSION_INTERVAL || elapsed % CONVERSION_INTERVAL != 0 || now < state.cooldownUntil()) {
			return;
		}
		var next = new SpecimenBehaviorState(state.holder(), state.version(), state.started(), state.charge(),
				InstantToolEffect.deadline(now, CONVERSION_INTERVAL));
		if (!ledger.tryTransitionSpecimen(facility, id, specimen.state(), specimen.claimVersion(), specimen.withBehavior(next))) {
			return;
		}
		var level = player.level();
		var source = LcDamageTypes.source(level, LcDamageTypes.UNOWNED_WORK_RETALIATION.key(LcDamageType.PHYSICS), null, null);
		var receipt = new ConversionReceipt(player, source);
		NeoForge.EVENT_BUS.addListener(receipt);
		try {
			player.hurtServer(level, source, 2);
		} finally {
			NeoForge.EVENT_BUS.unregister(receipt);
		}
		if (receipt.effectiveDamage > 0 && player.isAlive()) {
			ledger.recordToolEnergy(facility, 4);
		}
	}

	private static final class ConversionReceipt implements Consumer<LivingDamageEvent.Post> {
		private final ServerPlayer player;
		private final DamageSource source;
		private float effectiveDamage;

		private ConversionReceipt(ServerPlayer player, DamageSource source) {
			this.player = player;
			this.source = source;
		}

		@Override
		public void accept(LivingDamageEvent.Post event) {
			if (event.getEntity() == player && event.getSource() == source) {
				effectiveDamage += DamageParticles.healthAndAbsorption(event);
			}
		}
	}

	private void maintainBorrowedEffect(ServerPlayer player) {
		if (effect == Effect.BEHAVIOR_ADJUSTMENT) {
			player.addEffect(new MobEffectInstance(LcMobEffects.BEHAVIOR_ADJUSTMENT, ADJUSTMENT_LEASE_TICKS));
		}
	}

	public static void clear(MinecraftServer server) {
		var leases = LEASES.remove(server);
		if (leases != null) {
			for (var lease : leases.values()) {
				lease.close();
				if (lease.effect == Effect.BEHAVIOR_ADJUSTMENT) {
					lease.player.removeEffect(LcMobEffects.BEHAVIOR_ADJUSTMENT);
				}
			}
		}
	}

	private boolean valid(FacilitySavedData ledger, MinecraftServer server, UUID facility, UUID specimenId,
	                      SpecimenData specimen, @Nullable ServerPlayer player) {
		return player != null && player.isAlive() && !player.isSpectator()
				&& specimen.state() == SpecimenState.CONTAINED
				&& ledger.facility(facility).filter(FacilitySavedData.Facility::shiftActive).isPresent()
				&& server.overworld().getGameTime() - specimen.behavior().started() < duration
				&& specimen.unit().filter(position -> position.dimension().equals(player.level().dimension())
				&& player.level().isLoaded(position.pos())).isPresent()
				&& (mode != Mode.CHANNELLED || insideSpecimenRoom(player, specimen))
				&& (mode != Mode.BORROWED || borrowedSlot(player,
				new BorrowedToolData(facility, specimenId, specimen.behavior().version())) >= 0);
	}

	private static boolean insideSpecimenRoom(ServerPlayer player, SpecimenData specimen) {
		var level = player.level();
		return specimen.unit().filter(position -> position.dimension().equals(level.dimension())
				&& level.isLoaded(position.pos())
				&& level.getBlockEntity(position.pos()) instanceof ContainmentCoreBlockEntity core
				&& core.containsInterior(level, player.blockPosition())).isPresent();
	}

	private boolean finish(FacilitySavedData ledger, MinecraftServer server, UUID facility, UUID specimenId,
	                       SpecimenData specimen, AbnormalityDefinition definition, @Nullable ServerPlayer player,
	                       boolean voluntary) {
		boolean reward = voluntary && valid(ledger, server, facility, specimenId, specimen, player)
				&& server.overworld().getGameTime() > specimen.behavior().started();
		if (voluntary && !reward) {
			return false;
		}
		var next = specimen.withBehavior(specimen.behavior().clearHolder());
		if (!ledger.tryTransitionSpecimen(facility, specimenId, specimen.state(), specimen.claimVersion(), next)) {
			return false;
		}
		var removed = release(server, specimenId);
		if (effect == Effect.BEHAVIOR_ADJUSTMENT) {
			var holder = player != null ? player : removed == null ? null : removed.player;
			if (holder != null) {
				removeAdjustmentIfInactive(ledger, server, holder);
			}
		}
		if (player != null) {
			if (mode == Mode.BORROWED) {
				var token = new BorrowedToolData(facility, specimenId, specimen.behavior().version());
				for (int slot = borrowedSlot(player, token); slot >= 0; slot = borrowedSlot(player, token)) {
					player.getInventory().getItem(slot).shrink(1);
				}
			}
			if (reward) {
				if (effect == Effect.YOU_MUST_BE_HAPPY) {
					player.addEffect(new MobEffectInstance(LcMobEffects.MUST_BE_HAPPY, InstantToolEffect.EFFECT_DURATION));
				}
				reward(server, facility, specimenId, next, definition, player,
						server.overworld().getGameTime() - specimen.behavior().started());
				ledger.recordToolObservation(facility, specimen.definition(), CatalogResearch.TOOL_OBSERVATION_LIMIT);
			} else if (player.isAlive()) {
				if (effect == Effect.YOU_MUST_BE_HAPPY
						&& server.overworld().getGameTime() - specimen.behavior().started() >= duration) {
					player.addEffect(new MobEffectInstance(LcMobEffects.HAPPINESS_EXHAUSTION, HAPPINESS_EXHAUSTION_TICKS));
				}
				var target = specimen.entity().map(player.level()::getEntity).orElse(null);
				WorkRetaliation.apply(player, target instanceof LivingEntity living ? living : null, definition.retaliationDamage());
			}
		}
		return true;
	}

	private void reward(MinecraftServer server, UUID facility, UUID specimenId, SpecimenData specimen,
	                    AbnormalityDefinition definition, ServerPlayer player, long elapsedTicks) {
		var context = new AbnormalityTrait.Context(server, facility, specimenId, specimen, player, elapsedTicks);
		interaction.onInteract(context);
		definition.traits().forEach(trait -> trait.onInteract(context));
	}

	private void retain(MinecraftServer server, UUID specimenId, ServerPlayer player) {
		if (stateTag != null || effect == Effect.BEHAVIOR_ADJUSTMENT) {
			var leases = LEASES.computeIfAbsent(server, ignored -> new HashMap<>());
			var previous = leases.get(specimenId);
			if (previous != null && previous.player == player) {
				return;
			}
			if (previous != null) {
				previous.close();
			}
			leases.put(specimenId, new ActiveLease(player, effect, stateTag == null ? null : EntityStateTags.retain(player, stateTag)));
		}
	}

	private static @Nullable ActiveLease release(MinecraftServer server, UUID specimenId) {
		var leases = LEASES.get(server);
		var lease = leases == null ? null : leases.remove(specimenId);
		if (lease != null) {
			lease.close();
		}
		return lease;
	}

	private static void removeAdjustmentIfInactive(FacilitySavedData ledger, MinecraftServer server, ServerPlayer player) {
		for (var specimenId : ledger.heldTools()) {
			var facilityId = ledger.findSpecimenFacility(specimenId).orElse(null);
			var specimen = facilityId == null ? null : ledger.specimen(facilityId, specimenId).orElse(null);
			if (specimen == null || specimen.behavior().holder().filter(player.getUUID()::equals).isEmpty()) {
				continue;
			}
			var tool = ledger.definition(specimen).flatMap(AbnormalityDefinition::toolBehavior).orElse(null);
			if (tool != null && tool.effect == Effect.BEHAVIOR_ADJUSTMENT && tool.valid(ledger, server, facilityId, specimenId, specimen, player)) {
				return;
			}
		}
		player.removeEffect(LcMobEffects.BEHAVIOR_ADJUSTMENT);
	}

	private static final class ActiveLease {
		private final ServerPlayer player;
		private final Effect effect;
		private final @Nullable Lease tag;

		private ActiveLease(ServerPlayer player, Effect effect, @Nullable Lease tag) {
			this.player = player;
			this.effect = effect;
			this.tag = tag;
		}

		private void close() {
			if (tag != null) {
				tag.close();
			}
		}
	}

	private static int borrowedSlot(ServerPlayer player, BorrowedToolData token) {
		var inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (token.equals(inventory.getItem(slot).get(LcDataComponents.BORROWED_ABNORMALITY_TOOL.get()))) {
				return slot;
			}
		}
		return -1;
	}
}
