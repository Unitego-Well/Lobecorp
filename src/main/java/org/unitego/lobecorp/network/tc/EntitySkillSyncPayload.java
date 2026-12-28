package org.unitego.lobecorp.network.tc;

import org.unitego.lobecorp.network.LcWireEnums;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.event.EntitySkillEvent;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.entity.skill.weapon.WeaponSkillSource;
import org.unitego.lobecorp.world.item.component.ItemSkillEntry;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.Optional;
import java.util.UUID;

import static org.unitego.lobecorp.Lobecorp.id;

public record EntitySkillSyncPayload(
		int ownerId,
		long runtimeId,
		Identifier skillId,
		Callback callback,
		EntitySkillRuntime.SkillState state,
		int ticksLeft,
		int activeTicks,
		int sequenceStage,
		boolean successful,
		int targetId,
		int sourceHand,
		int sourceItem,
		long inputId,
		Optional<ItemSkillEntry> configuration,
		CompoundTag runtimeState,
		int elapsedTicks,
		Optional<UUID> sourceIdentity
) implements IToClientPayload {
	/// 实体技能运行态同步载荷类型。
	public static final CustomPacketPayload.Type<EntitySkillSyncPayload> TYPE = new CustomPacketPayload.Type<>(id("entity_skill_sync"));
	public static final StreamCodec<RegistryFriendlyByteBuf, EntitySkillSyncPayload> STREAM_CODEC = new StreamCodec<>() {
		@Override
		public @NonNull EntitySkillSyncPayload decode(@NonNull RegistryFriendlyByteBuf buffer) {
			return new EntitySkillSyncPayload(
					buffer.readVarInt(),
					buffer.readVarLong(),
					Identifier.STREAM_CODEC.decode(buffer),
					LcWireEnums.SKILL_CALLBACK.read(buffer),
					LcWireEnums.SKILL_STATE.read(buffer),
					buffer.readVarInt(),
					buffer.readVarInt(),
					buffer.readVarInt(),
					buffer.readBoolean(),
					buffer.readVarInt(),
					readSourceHand(buffer),
					buffer.readVarInt(),
					buffer.readVarLong(),
					ByteBufCodecs.fromCodecWithRegistries(ItemSkillEntry.CODEC).apply(ByteBufCodecs::optional).decode(buffer),
					buffer.readNbt(),
					buffer.readVarInt(),
					buffer.readOptional(RegistryFriendlyByteBuf::readUUID)
			);
		}

		@Override
		public void encode(@NonNull RegistryFriendlyByteBuf buffer, @NonNull EntitySkillSyncPayload payload) {
			buffer.writeVarInt(payload.ownerId);
			buffer.writeVarLong(payload.runtimeId);
			Identifier.STREAM_CODEC.encode(buffer, payload.skillId);
			LcWireEnums.SKILL_CALLBACK.write(buffer, payload.callback);
			LcWireEnums.SKILL_STATE.write(buffer, payload.state);
			buffer.writeVarInt(payload.ticksLeft);
			buffer.writeVarInt(payload.activeTicks);
			buffer.writeVarInt(payload.sequenceStage);
			buffer.writeBoolean(payload.successful);
			buffer.writeVarInt(payload.targetId);
			buffer.writeVarInt(payload.sourceHand);
			buffer.writeVarInt(payload.sourceItem);
			buffer.writeVarLong(payload.inputId);
			ByteBufCodecs.fromCodecWithRegistries(ItemSkillEntry.CODEC).apply(ByteBufCodecs::optional)
					.encode(buffer, payload.configuration);
			buffer.writeNbt(payload.runtimeState);
			buffer.writeVarInt(payload.elapsedTicks);
			buffer.writeOptional(payload.sourceIdentity, RegistryFriendlyByteBuf::writeUUID);
		}
	};
	/// 表示运行态没有目标实体的网络值。
	private static final int NO_TARGET = -1;

	public static void send(EntitySkillRuntime<?> runtime, Callback callback) {
		if (runtime.owner().level().isClientSide()) {
			return;
		}
		PacketDistributor.sendToPlayersTrackingEntityAndSelf(runtime.owner(), snapshot(runtime, callback));
	}

	public static EntitySkillSyncPayload snapshot(EntitySkillRuntime<?> runtime, Callback callback) {
		Entity target = runtime.target();
		var source = runtime.weaponSource();
		return new EntitySkillSyncPayload(
				runtime.owner().getId(),
				runtime.id(),
				runtime.skill().id(),
				callback,
				runtime.state(),
				runtime.ticksLeft(),
				runtime.activeTicks(),
				runtime.sequenceStage(),
				runtime.isSuccessful(),
				target == null ? NO_TARGET : target.getId(),
				source == null ? -1 : LcWireEnums.HAND.id(source.hand()),
				source == null ? -1 : BuiltInRegistries.ITEM.getId(source.weapon().asItem()),
				runtime.inputId(),
				runtime.skill() instanceof ConfiguredSkill<?> configured ? Optional.ofNullable(configured.entry()) : Optional.empty(),
				runtime.skill().logic().snapshot(runtime),
				runtime.elapsedTicks(),
				source == null ? Optional.empty() : Optional.ofNullable(source.identity())
		);
	}

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		Entity entity = player.level().getEntity(ownerId);

		if (!(entity instanceof LivingEntity owner)) {
			return;
		}

		IEntitySkill<?> skill = LcRegistries.ENTITY_SKILL.getValue(skillId);

		if (skill == null) {
			return;
		}

		runCallback(owner, configuration.flatMap(entry -> entry.resolve(
				sourceItem < 0 ? skill.id() : BuiltInRegistries.ITEM.getKey(BuiltInRegistries.ITEM.byId(sourceItem)))).orElse(skill));
	}

	@SuppressWarnings("unchecked")
	private <T extends LivingEntity> void runCallback(T owner, IEntitySkill<?> skill) {
		if (owner == Minecraft.getInstance().player && sourceHand >= 0
				&& sourceIdentity.isPresent()
				&& !sourceIdentity.get().equals(owner.getItemInHand(LcWireEnums.HAND.requireId(sourceHand))
				.get(LcDataComponents.WEAPON_SOURCE_ID))) {
			return;
		}
		var data = EntitySkillUtil.activeRuntimeData(owner);
		EntitySkillRuntime<?> existing = data.find(runtimeId);
		boolean predicted = false;
		if (existing == null && inputId != 0 && owner == Minecraft.getInstance().player) {
			existing = data.predictions.remove(inputId);
			if (existing != null && !existing.skill().id().equals(skillId)) {
				existing = null;
			}
			if (existing != null) {
				existing.confirmId(runtimeId);
				predicted = true;
			}
		}
		EntitySkillRuntime<T> runtime;

		if (existing != null) {
			runtime = (EntitySkillRuntime<T>) existing;
			if (!data.active.contains(runtime)) {
				data.active.add(runtime);
			}
			runtime.setState(state);
			runtime.setTicksLeft(ticksLeft);
		} else {
			runtime = new EntitySkillRuntime<>(runtimeId, owner, (IEntitySkill<T>) skill, state, ticksLeft);
			data.active.add(runtime);
		}

		runtime.setActiveTicks(activeTicks);
		runtime.setInputId(inputId);
		runtime.setElapsedTicks(elapsedTicks);
		runtime.setSequenceStage(sequenceStage);
		if (sourceHand >= 0
				&& IEgoWeapon.provider(BuiltInRegistries.ITEM.byId(sourceItem)) instanceof IEgoWeapon weapon) {
			var hand = LcWireEnums.HAND.requireId(sourceHand);
			runtime.setWeaponSource(new WeaponSkillSource(
					weapon, hand, owner.getItemInHand(hand), sourceIdentity.orElse(null)));
		}

		if (successful) {
			runtime.markSuccessful();
		}

		runtime.setTarget(targetId == NO_TARGET ? null : owner.level().getEntity(targetId));
		runtime.skill().logic().restore(runtime, runtimeState);

		if (callback == Callback.SNAPSHOT || callback == Callback.ENTER_RECOVERY || !runtime.receivedCallback(callback)) {
			callback.run(runtime);
		}

		switch (callback) {
			case WINDUP_START -> NeoForge.EVENT_BUS.post(new EntitySkillEvent.Started(runtime));
			case ACTIVATE -> NeoForge.EVENT_BUS.post(new EntitySkillEvent.Activated(runtime));
			case ENTER_RECOVERY -> NeoForge.EVENT_BUS.post(new EntitySkillEvent.RecoveryStarted(runtime));
			case RECOVERY_END -> NeoForge.EVENT_BUS.post(new EntitySkillEvent.Completed(runtime));
			case CANCEL -> NeoForge.EVENT_BUS.post(new EntitySkillEvent.Cancelled(runtime));
			case END -> {
			}
			case SNAPSHOT -> {
			}
		}

		if (callback == Callback.RECOVERY_END || callback == Callback.CANCEL) {
			data.active.remove(runtime);
		}
	}

	private static int readSourceHand(RegistryFriendlyByteBuf buffer) {
		int id = buffer.readVarInt();
		if (id != -1) {
			LcWireEnums.HAND.requireId(id);
		}
		return id;
	}

	public enum Callback {
		WINDUP_START(EntitySkillRuntime::onWindupStart),
		ACTIVATE(EntitySkillRuntime::onActivate),
		END(EntitySkillRuntime::onEnd),
		RECOVERY_END(EntitySkillRuntime::onRecoveryEnd),
		CANCEL(EntitySkillRuntime::onCancel),
		ENTER_RECOVERY(null),
		SNAPSHOT(null);

		@Nullable
		private final RuntimeCallback callback;

		Callback(@Nullable RuntimeCallback callback) {
			this.callback = callback;
		}

		private void run(EntitySkillRuntime<?> runtime) {
			if (callback != null) {
				callback.run(runtime);
			}
		}
	}

	@FunctionalInterface
	private interface RuntimeCallback {
		void run(EntitySkillRuntime<?> runtime);
	}
}
