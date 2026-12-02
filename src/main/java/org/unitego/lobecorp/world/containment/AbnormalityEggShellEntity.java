package org.unitego.lobecorp.world.containment;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.world.item.LcItems;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.SpecimenState;
import org.unitego.lobecorp.world.item.tool.ContainmentEncapsulatorItem;

import java.util.UUID;

public class AbnormalityEggShellEntity extends Entity implements ItemSupplier {
	private UUID facilityId;
	private UUID specimenId;
	private ResourceKey<AbnormalityDefinition> definition;
	private long expireGameTime;
	private long claimVersion;
	private boolean wild;

	public AbnormalityEggShellEntity(EntityType<? extends AbnormalityEggShellEntity> type, Level level) {
		super(type, level);
		setNoGravity(true);
		setInvulnerable(true);
	}

	public void bind(UUID facilityId, UUID specimenId, ResourceKey<AbnormalityDefinition> definition,
	                 long expireGameTime, boolean wild) {
		this.facilityId = facilityId;
		this.specimenId = specimenId;
		this.definition = definition;
		this.expireGameTime = expireGameTime;
		this.wild = wild;
	}

	public UUID facilityId() {
		return facilityId;
	}

	public UUID specimenId() {
		return specimenId;
	}

	public ResourceKey<AbnormalityDefinition> definition() {
		return definition;
	}

	public boolean wild() {
		return wild;
	}

	public boolean expired(long gameTime) {
		return expireGameTime > 0 && gameTime >= expireGameTime;
	}

	public long claimVersion() {
		return claimVersion;
	}

	public void setClaimVersion(long claimVersion) {
		this.claimVersion = claimVersion;
	}

	@Override
	public ItemStack getItem() {
		return new ItemStack(LcItems.DORMANT_EGG.get());
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
		return player.getItemInHand(hand).getItem() instanceof ContainmentEncapsulatorItem encapsulator
				? encapsulator.encapsulate(player, this)
				: InteractionResult.PASS;
	}

	@Override
	public void tick() {
		super.tick();
		setDeltaMovement(Vec3.ZERO);
		if (!(level() instanceof ServerLevel level)) {
			return;
		}

		var ledger = FacilitySavedData.get(level.getServer());
		var current = ledger.specimen(facilityId, specimenId).orElse(null);
		if (current == null || current.state() != SpecimenState.WILD_EGG_SHELL
				|| claimVersion != 0 && current.claimVersion() != claimVersion
				|| !current.definition().equals(definition) || current.entity().filter(getUUID()::equals).isEmpty()) {
			discard();
			return;
		}

		long gameTime = level.getServer().overworld().getGameTime();
		if (expired(gameTime)) {
			ledger.expireWildShell(facilityId, specimenId, current.claimVersion(), gameTime);
			discard();
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		facilityId = input.read("facility_id", UUIDUtil.CODEC).orElse(null);
		specimenId = input.read("specimen_id", UUIDUtil.CODEC).orElse(null);
		definition = input.read("definition", ResourceKey.codec(LcRegistrieKeys.ABNORMALITY)).orElse(null);
		expireGameTime = input.getLongOr("expire_game_time", 0);
		claimVersion = input.getLongOr("claim_version", 0);
		wild = input.getBooleanOr("wild_source", false);
		setNoGravity(true);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		if (facilityId != null && specimenId != null && definition != null) {
			output.store("facility_id", UUIDUtil.CODEC, facilityId);
			output.store("specimen_id", UUIDUtil.CODEC, specimenId);
			output.store("definition", ResourceKey.codec(LcRegistrieKeys.ABNORMALITY), definition);
		}

		output.putLong("expire_game_time", expireGameTime);
		output.putLong("claim_version", claimVersion);
		output.putBoolean("wild_source", wild);
	}
}
