package org.unitego.lobecorp.world.virtualentity;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.attachment.ILcTransformTarget;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;

import java.util.List;
import java.util.UUID;

public abstract class VirtualEntity implements ILcTransformTarget {
	private static final LcTransform IDENTITY = LcTransform.identity();
	private final VirtualEntityType<?> type;
	private final Level level;
	private long id;
	private long createdGameTime;
	private long revision;
	private int lifetime = -1;
	private boolean removed;
	private boolean added;
	private boolean mirror;
	private LcTransform transform = IDENTITY;
	private Vec3 position = Vec3.ZERO;
	private Vec3 previousPosition = Vec3.ZERO;
	private @Nullable LcTransform previousTransform;
	private @Nullable Entity source;
	private @Nullable EntitySkillRuntime<?> skill;
	private boolean sourceBound;
	private @Nullable UUID animation;
	private @Nullable Identifier texture;
	private @Nullable List<VirtualModelAttachment> attachments;
	private @Nullable UUID modelTarget;

	protected VirtualEntity(VirtualEntityType<?> type, Level level) {
		this.type = type;
		this.level = level;
	}

	public @Nullable UUID modelTarget() {
		return modelTarget;
	}

	public void setModelTarget(@Nullable UUID target) {
		modelTarget = target;
		markDirty();
	}

	public VirtualEntityType<?> type() {
		return type;
	}

	@Override
	public Level level() {
		return level;
	}

	public long id() {
		return id;
	}

	public long revision() {
		return revision;
	}

	public Vec3 position() {
		return position;
	}

	public void setPosition(Vec3 position) {
		if (!position().equals(position)) {
			previousPosition = this.position;
			this.position = position;
			previousTransform = null;
			markDirty();
		}
	}

	@Override
	public LcTransform transform() {
		return position.equals(transform.position()) ? transform
				: new LcTransform(position, transform.rotation(), transform.scale());
	}

	@Override
	public void applyTransform(LcTransform value) {
		previousTransform = transform();
		previousPosition = position;
		transform = value;
		position = value.position();
		markDirty();
	}

	public LcTransform renderTransform(float partialTick) {
		if (previousTransform != null) {
			return previousTransform.interpolate(transform(), partialTick);
		}
		return previousPosition.equals(position) ? transform()
				: new LcTransform(previousPosition.lerp(position, partialTick), transform.rotation(), transform.scale());
	}

	public void markDirty() {
		revision++;
	}

	public int ageTicks() {
		return added ? (int) Math.min(Integer.MAX_VALUE, level.getGameTime() - createdGameTime + 1) : 0;
	}

	public long createdGameTime() {
		return createdGameTime;
	}

	public int lifetimeTicks() {
		return lifetime;
	}

	public void setLifetime(int ticks) {
		if (ticks == 0 || ticks < -1) {
			return;
		}
		lifetime = ticks;
		markDirty();
	}

	public @Nullable Entity source() {
		return source;
	}

	public void setSource(@Nullable Entity value, boolean removeWhenUnavailable) {
		source = value;
		sourceBound = removeWhenUnavailable;
	}

	public @Nullable EntitySkillRuntime<?> boundSkillRuntime() {
		return skill;
	}

	public void bindSkill(@Nullable EntitySkillRuntime<?> runtime) {
		skill = runtime;
	}

	public boolean hasUnavailableBoundSource() {
		return sourceBound && (source == null || source.isRemoved() || !source.isAlive() || source.level() != level);
	}

	public boolean isRemoved() {
		return removed;
	}

	@Override
	public boolean isAvailable() {
		return added && !removed;
	}

	public boolean isMirror() {
		return mirror;
	}

	public @Nullable UUID animation() {
		return animation;
	}

	public @Nullable Identifier texture() {
		return texture;
	}

	public void setModel(@Nullable UUID animationId, @Nullable Identifier textureId) {
		animation = animationId;
		texture = textureId;
		markDirty();
	}

	public List<VirtualModelAttachment> attachments() {
		return attachments == null ? List.of() : attachments;
	}

	public void setAttachments(List<VirtualModelAttachment> models) {
		attachments = models.isEmpty() ? null : List.copyOf(models);
		markDirty();
	}

	public void attach(long runtimeId, boolean clientMirror, long createdAt) {
		if (added || removed) {
			return;
		}
		id = runtimeId;
		mirror = clientMirror;
		createdGameTime = createdAt;
		added = true;
		previousPosition = position;
		previousTransform = null;
		onAdded();
	}

	public void applySnapshot(LcTransform value, long createdAt, int ticks, @Nullable UUID animationId,
	                          @Nullable Identifier textureId) {
		previousTransform = added ? transform() : value;
		previousPosition = added ? position : value.position();
		transform = value;
		position = value.position();
		createdGameTime = createdAt;
		lifetime = ticks;
		animation = animationId;
		texture = textureId;
	}

	public void remove() {
		if (removed) {
			return;
		}
		removed = true;
		try {
			onRemoved();
		} finally {
			VirtualEntities.removed(this);
		}
	}

	public boolean isExpired() {
		return lifetime > 0 && ageTicks() >= lifetime;
	}

	public boolean needsTick() {
		return false;
	}

	public void tick() {
	}

	protected void onAdded() {
	}

	protected void onRemoved() {
	}

	public boolean hasAdditionalState() {
		return false;
	}

	public void writeAdditionalState(RegistryFriendlyByteBuf buffer) {
	}

	public void readAdditionalState(RegistryFriendlyByteBuf buffer) {
	}
}
