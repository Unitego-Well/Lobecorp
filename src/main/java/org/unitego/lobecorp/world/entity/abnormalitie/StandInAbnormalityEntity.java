package org.unitego.lobecorp.world.entity.abnormalitie;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.translation.ContainmentUiTranslationKeys;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;

import java.util.List;

public final class StandInAbnormalityEntity extends Mob {
	private static final EntityDataAccessor<String> APPEARANCE =
			SynchedEntityData.defineId(StandInAbnormalityEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<Float> SCALE =
			SynchedEntityData.defineId(StandInAbnormalityEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Component> ARCHIVE_NAME =
			SynchedEntityData.defineId(StandInAbnormalityEntity.class, EntityDataSerializers.COMPONENT);
	private @Nullable ResourceKey<AbnormalityDefinition> definitionKey;

	public StandInAbnormalityEntity(EntityType<? extends StandInAbnormalityEntity> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(APPEARANCE, "minecraft:pig");
		builder.define(SCALE, 1F);
		builder.define(ARCHIVE_NAME, Component.translatable(ContainmentUiTranslationKeys.UNKNOWN));
	}

	public void bindDefinition(ResourceKey<AbnormalityDefinition> key, AbnormalityDefinition definition) {
		definitionKey = key;
		entityData.set(APPEARANCE, definition.appearance().orElse(Identifier.withDefaultNamespace("pig")).toString());
		entityData.set(SCALE, definition.appearanceScale());
		setInvulnerable(!definition.canBreach());
	}

	public @Nullable ResourceKey<AbnormalityDefinition> definitionKey() {
		return definitionKey;
	}

	public Identifier appearance() {
		return Identifier.parse(entityData.get(APPEARANCE));
	}

	public float appearanceScale() {
		return entityData.get(SCALE);
	}

	public void sendArchiveName(ServerPlayer viewer, Component name) {
		viewer.connection.send(new ClientboundSetEntityDataPacket(getId(),
				List.of(SynchedEntityData.DataValue.create(ARCHIVE_NAME, name))));
	}

	@Override
	public Component getDisplayName() {
		return entityData.get(ARCHIVE_NAME);
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (!(player instanceof ServerPlayer worker)) {
			return super.mobInteract(player, hand);
		}
		var ledger = FacilitySavedData.get(worker.level().getServer());
		var specimenId = ledger.findSpecimenByEntity(getUUID()).orElse(null);
		var facilityId = ledger.findSpecimenFacility(specimenId).orElse(null);
		if (ledger.facility(facilityId).filter(facility -> facility.shiftActive()
				&& facility.supervisor().equals(worker.getUUID())).isEmpty()) {
			return InteractionResult.PASS;
		}
		var specimen = ledger.specimen(facilityId, specimenId).orElse(null);
		return specimen != null && ledger.definition(specimen).flatMap(AbnormalityDefinition::toolBehavior)
				.filter(tool -> tool.use(worker, facilityId, specimenId, specimen)).isPresent()
				? InteractionResult.SUCCESS : InteractionResult.PASS;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.storeNullable("definition", ResourceKey.codec(LcRegistrieKeys.ABNORMALITY), definitionKey);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		definitionKey = input.read("definition", ResourceKey.codec(LcRegistrieKeys.ABNORMALITY)).orElse(null);
	}
}
