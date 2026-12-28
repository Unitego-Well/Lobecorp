package org.unitego.lobecorp.util.entity.damage;

import net.minecraft.core.registries.Registries;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.event.damage.ContinuousDamageEvent;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.seedoflight.api.combat.CombatShields;
import org.unitego.seedoflight.api.containment.WorkRisk.Channel;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.damage.DamageActions;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.registry.world.tag.ContinuousDamageTags;
import org.unitego.lobecorp.world.entity.damage.continuous.ContinuousDamageState;
import org.unitego.lobecorp.world.entity.damage.continuous.DamageTypeStack;
import org.unitego.lobecorp.world.entity.damage.continuous.DamageSourceSpec;
import org.unitego.lobecorp.world.entity.damage.continuous.DamageActionType;

import java.util.Map;

public class ContinuousDamageUtil {
	private static final int MAX_CLIENT_UNITS = 256;

	public static void apply(LivingEntity entity, Identifier key, DamageTypeStack stack) {
		if (entity.level().isClientSide() || !entity.isAlive()) {
			return;
		}

		if (stack.budget().remaining() == 0 || stack.lifetime().remainingTicks() == 0) {
			remove(entity, key);
			return;
		}

		if (stack.type().unwrapKey().isEmpty()) {
			throw new IllegalArgumentException("Continuous damage template must be registered");
		}
		entity.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(stack.damageSource().damageType());
		for (var rule : stack.schedule().rules()) {
			if (!LcRegistries.DAMAGE_ACTION_TYPE.containsKey(rule.action())) {
				throw new IllegalArgumentException("Unregistered damage action: " + rule.action());
			}
		}

		var fresh = stack.fresh();
		var state = entity.getData(LcAttachmentTypes.CONTINUOUS_DAMAGE);
		if (state.lastPosition() == null) {
			state.sampleMotion(entity.position(), entity.getYRot(), entity.getXRot(),
					entity instanceof Player player ? player.getInventory().getSelectedSlot() : -1, entity.getMainHandItem());
		}
		state.put(key, fresh);
		entity.syncData(LcAttachmentTypes.CONTINUOUS_DAMAGE);
		post(entity, key, fresh, ContinuousDamageEvent.Stage.APPLIED, 0, false);
	}

	public static Map<Identifier, DamageTypeStack> snapshot(LivingEntity entity) {
		return entity.getExistingData(LcAttachmentTypes.CONTINUOUS_DAMAGE).map(ContinuousDamageState::snapshot).orElse(Map.of());
	}

	public static boolean remove(LivingEntity entity, Identifier key) {
		var state = entity.getExistingDataOrNull(LcAttachmentTypes.CONTINUOUS_DAMAGE);
		if (state == null || entity.level().isClientSide()) {
			return false;
		}

		var old = state.get(key);
		if (old == null) {
			return false;
		}

		state.remove(key);
		if (state.isEmpty()) {
			entity.removeData(LcAttachmentTypes.CONTINUOUS_DAMAGE);
		} else {
			entity.syncData(LcAttachmentTypes.CONTINUOUS_DAMAGE);
		}
		post(entity, key, old, ContinuousDamageEvent.Stage.REMOVED, 0, false);
		return true;
	}

	public static void clear(LivingEntity entity) {
		if (entity.level().isClientSide()) {
			return;
		}

		var state = entity.getExistingDataOrNull(LcAttachmentTypes.CONTINUOUS_DAMAGE);
		if (state != null) {
			var old = state.snapshot();
			state.clear();
			entity.removeData(LcAttachmentTypes.CONTINUOUS_DAMAGE);
			old.forEach((key, stack) -> post(entity, key, stack, ContinuousDamageEvent.Stage.REMOVED, 0, false));
		}
	}

	public static void joined(LivingEntity entity) {
		var state = entity.getExistingDataOrNull(LcAttachmentTypes.CONTINUOUS_DAMAGE);
		if (state != null && !entity.level().isClientSide()) {
			state.sampleMotion(entity.position(), entity.getYRot(), entity.getXRot(),
					entity instanceof Player player ? player.getInventory().getSelectedSlot() : -1, entity.getMainHandItem());
		}
	}

	public static void tick(LivingEntity entity) {
		var state = entity.getExistingDataOrNull(LcAttachmentTypes.CONTINUOUS_DAMAGE);
		if (state == null || entity.level().isClientSide()) {
			return;
		}

		if (!entity.isAlive()) {
			clear(entity);
			return;
		}

		for (var entry : state.snapshot().entrySet()) {
			if (state.get(entry.getKey()) == entry.getValue()) {
				state.put(entry.getKey(), entry.getValue().advance());
			}
		}

		for (var entry : state.snapshot().entrySet()) {
			var stack = entry.getValue();
			if (state.get(entry.getKey()) == stack && stack.type().value().periodic()
					&& stack.schedule().sharedRemaining() == 0) {
				trigger(entity, state, entry.getKey(), stack, DamageActions.PERIODIC.getId(), 1);
			}
			if (!entity.isAlive()) {
				return;
			}
		}

		// 移动与转向也先于本tick到期清理，避免行为型漏掉最后一次合法触发。
		reportMotion(entity, state);
		for (var entry : state.snapshot().entrySet()) {
			if (state.get(entry.getKey()) == entry.getValue() && entry.getValue().lifetime().remainingTicks() == 0) {
				remove(entity, entry.getKey());
			}
		}
	}

	private static void reportMotion(LivingEntity entity, ContinuousDamageState state) {
		int slot = entity instanceof Player player ? player.getInventory().getSelectedSlot() : -1;
		if (state.lastPosition() != null) {
			if (state.lastPosition().distanceToSqr(entity.position()) > 1.0E-8) {
				report(entity, DamageActions.MOVE, "", 1);
			}
			if (Math.abs(state.lastYaw() - entity.getYRot()) > 0.0001 || Math.abs(state.lastPitch() - entity.getXRot()) > 0.0001) {
				report(entity, DamageActions.TURN, "", 1);
			}
			if (state.selectedItemChanged(slot, entity.getMainHandItem())) {
				report(entity, DamageActions.ITEM_SWITCH, "", 1);
				report(entity, DamageActions.ITEM, "", 1);
			}
		}

		state.sampleMotion(entity.position(), entity.getYRot(), entity.getXRot(), slot, entity.getMainHandItem());
	}

	public static void report(LivingEntity entity, Holder<DamageActionType> action, String detail, int units) {
		report(entity, action.unwrapKey().orElseThrow().identifier(), detail, units);
	}

	public static boolean reportClient(ServerPlayer player, Identifier action, String detail, int units) {
		if (!player.isAlive()) {
			return false;
		}

		var actionType = LcRegistries.DAMAGE_ACTION_TYPE.get(action).orElse(null);
		if (actionType == null) {
			return false;
		}

		int count = clientUnits(actionType.value(), units);
		if (count == 0) {
			return false;
		}

		report(player, actionType, detail, count);
		return true;
	}

	public static int clientUnits(DamageActionType action, int units) {
		if (!action.clientReportable() || units <= 0 || action.countedCharacters() && units > MAX_CLIENT_UNITS) {
			return 0;
		}

		return action.countedCharacters() ? units : 1;
	}

	public static void report(LivingEntity entity, Identifier action, String detail, int units) {
		if (entity.level().isClientSide() || !entity.isAlive() || units < 1 || !LcRegistries.DAMAGE_ACTION_TYPE.containsKey(action)) {
			return;
		}

		var state = entity.getExistingDataOrNull(LcAttachmentTypes.CONTINUOUS_DAMAGE);
		if (state == null) {
			return;
		}

		for (var entry : state.snapshot().entrySet()) {
			var stack = entry.getValue();
			if (state.get(entry.getKey()) == stack && stack.type().value().accepts(stack, action, detail)
					&& stack.schedule().ready(action)) {
				trigger(entity, state, entry.getKey(), stack, action, units);
			}
			if (!entity.isAlive()) {
				return;
			}
		}
	}

	private static void trigger(LivingEntity entity, ContinuousDamageState state, Identifier key,
	                            DamageTypeStack stack, Identifier action, int units) {
		int count = stack.budget().remaining() < 0 ? units : Math.min(units, stack.budget().remaining());
		if (count <= 0) {
			remove(entity, key);
			return;
		}

		boolean succeeded = hurt(entity, stack, count);
		var next = stack.triggered(action, count, succeeded);
		if (state.get(key) != stack || !entity.isAlive()) {
			post(entity, key, next, ContinuousDamageEvent.Stage.TRIGGERED, count, succeeded);
			return;
		}

		state.put(key, next);
		entity.syncData(LcAttachmentTypes.CONTINUOUS_DAMAGE);
		post(entity, key, next, ContinuousDamageEvent.Stage.TRIGGERED, count, succeeded);
		if (state.get(key) == next && next.budget().remaining() == 0) {
			remove(entity, key);
		}
	}

	private static boolean hurt(LivingEntity entity, DamageTypeStack stack, int units) {
		if (!(entity.level() instanceof ServerLevel level)) {
			return false;
		}

		var spec = stack.damageSource();
		var owner = spec.source().map(level::getEntity).orElse(null);
		float amount = (float) Math.min(Float.MAX_VALUE, (double) stack.damagePerTrigger() * units);
		var before = pools(entity);
		if (amount > 0) {
			dispatchDamage(level, entity, spec, owner, amount);
		}

		var after = pools(entity);
		for (int i = 0; i < before.length; i++) {
			if (after[i] < before[i]) {
				return true;
			}
		}

		return false;
	}

	public static boolean dispatchDamage(ServerLevel level, LivingEntity entity, DamageSourceSpec spec,
	                                     @Nullable Entity owner, float amount) {
		var parts = MultiDamageUtil.parts(spec.channels(), amount);
		if (spec.damageType().equals(LcDamageTypes.CONTINUOUS_DAMAGE)) {
			return MultiDamageUtil.dispatchRegistered(level, entity, color -> {
				var key = color == null ? LcDamageTypes.CONTINUOUS_DAMAGE : LcDamageTypes.CONTINUOUS.key(color);
				return applyContinuousTags(LcDamageTypes.source(level, key, owner, owner), spec);
			}, parts, false);
		}

		var source = applyContinuousTags(LcDamageTypes.source(level, spec.damageType(), owner, owner), spec);
		return MultiDamageUtil.dispatch(level, entity, source, parts);
	}

	private static DamageSource applyContinuousTags(DamageSource source, DamageSourceSpec spec) {
		source.lobecorp$add(ContinuousDamageTags.CONTINUOUS);
		if (spec.bypassCooldown()) {
			source.addBypassesCooldow();
		} else {
			source.lobecorp$remove(DamageTypeTags.BYPASSES_COOLDOWN);
		}
		return source;
	}

	private static float[] pools(LivingEntity entity) {
		return new float[]{entity.getHealth(), entity.getAbsorptionAmount(), LcDamageUtil.getRationality(entity),
				LcDamageUtil.getTheSoul(entity), CombatShields.remaining(entity, Channel.PHYSICS), CombatShields.remaining(entity, Channel.SPIRIT),
				CombatShields.remaining(entity, Channel.EROSION), CombatShields.remaining(entity, Channel.THE_SOUL)};
	}

	public static boolean isContinuous(DamageSource source) {
		return source.is(ContinuousDamageTags.CONTINUOUS);
	}

	private static void post(LivingEntity entity, Identifier key, DamageTypeStack stack, ContinuousDamageEvent.Stage stage,
	                         int units, boolean succeeded) {
		NeoForge.EVENT_BUS.post(new ContinuousDamageEvent(entity, key, stack, stage, units, succeeded));
	}
}
