package org.unitego.lobecorp.world.virtualentity;

import java.util.Objects;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.attachment.ILcAttachmentAnchor;
import org.unitego.lobecorp.attachment.ILcTransformTarget;
import org.unitego.lobecorp.attachment.LcAttachmentBinding;
import org.unitego.lobecorp.attachment.LcAttachments;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.seedoflight.api.transform.LcTransform;

public abstract class VirtualEntity implements ILcTransformTarget {
	private static final LcTransform IDENTITY = LcTransform.identity();
	private final VirtualEntityType<?> type;
	private final Level level;
	private long id;
	private long createdGameTime;
	private long revision;
	private long stateRevision;
	private long appearanceRevision;
	private int lifetime = -1;
	private boolean removed;
	private boolean added;
	private boolean started;
	private boolean mirror;
	private boolean worldRendered = true;
	private LcTransform transform = IDENTITY;
	private Vec3 position = Vec3.ZERO;
	private Vec3 previousPosition = Vec3.ZERO;
	private @Nullable LcTransform previousTransform;
	private long poseTick = Long.MIN_VALUE;
	private long relocation;
	private int sourceId = -1;
	private @Nullable Entity source;
	private @Nullable EntitySkillRuntime<?> skill;
	private IVirtualEntityHost host;
	private @Nullable LcTransform localTransform;
	private @Nullable UUID animation;
	private @Nullable Identifier texture;
	private @Nullable UUID modelTarget;

	protected VirtualEntity(VirtualEntityType<?> type, Level level) {
		this.type = type;
		this.level = level;
		host = IVirtualEntityHost.chunk(level);
	}

	public IVirtualEntityHost host() {
		return host;
	}

	public @Nullable LcTransform localTransform() {
		return localTransform;
	}

	public void mount(IVirtualEntityHost next) {
		if (next.level() != level || isRemoved()) {
			throw new IllegalArgumentException("Invalid virtual entity host");
		}

		for (var parent = next.parent(); parent != null; parent = parent.host().parent()) {
			if (parent == this) {
				throw new IllegalArgumentException("Cyclic virtual entity mount");
			}
		}

		if (added) {
			var data = VirtualEntities.data(level);
			data.unindex(this);
			host = next;
			data.index(this);
		} else {
			host = next;
		}
		markDirty();
	}

	public void mount(VirtualEntity parent, LcTransform offset) {
		if (!parent.isAvailable()) {
			throw new IllegalArgumentException("Unavailable virtual entity parent");
		}

		mount(IVirtualEntityHost.parent(parent));
		localTransform = offset;
		updateMountTransform();
	}

	public LcAttachmentBinding attachTo(ILcAttachmentAnchor anchor) {
		var binding = LcAttachments.bind(this, anchor);
		if (!binding.isReleased()) {
			setModelTarget(binding.id());
		}
		return binding;
	}

	public void updateMountTransform() {
		var parent = host.parent();
		if (parent != null && localTransform != null) {
			parent.updateMountTransform();
			applyTransform(parent.transform().compose(localTransform));
		}
	}

	public void applyMountSnapshot(IVirtualEntityHost value, @Nullable LcTransform offset) {
		host = value;
		localTransform = offset;
	}

	public @Nullable UUID modelTarget() {
		return modelTarget;
	}

	public boolean worldRendered() {
		return worldRendered;
	}

	public void setWorldRendered(boolean value) {
		if (worldRendered != value) {
			worldRendered = value;
			markDirty();
		}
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

	public long stateRevision() {
		return stateRevision;
	}

	public long appearanceRevision() {
		return appearanceRevision;
	}

	public Vec3 position() {
		return position;
	}

	public void setPosition(Vec3 position) {
		if (!position.equals(this.position)) {
			advancePosition(position);
			relocation++;
			resetPose();
			markDirty();
		}
	}

	public long relocation() {
		return relocation;
	}

	public void acceptRelocation(long value) {
		if (relocation != value) {
			relocation = value;
			resetPose();
		}
	}

	protected void advancePosition(Vec3 position) {
		if (!position().equals(position)) {
			beginPoseTick();
			this.position = position;
			revision++;
			VirtualEntities.moved(this);
		}
	}

	@Override
	public LcTransform transform() {
		return position.equals(transform.position()) ? transform
				: new LcTransform(position, transform.rotation(), transform.scale());
	}

	@Override
	public void applyTransform(LcTransform value) {
		if (transform().equals(value)) {
			return;
		}

		beginPoseTick();
		transform = value;
		position = value.position();
		revision++;
		VirtualEntities.moved(this);
	}

	public LcTransform renderTransform(float partialTick) {
		var parent = host.parent();
		if (parent != null && localTransform != null) {
			return parent.renderTransform(partialTick).compose(localTransform);
		}

		if (previousTransform != null && previousTransform != transform) {
			return new LcTransform(previousPosition, previousTransform.rotation(), previousTransform.scale())
					.interpolate(transform(), partialTick);
		}
		return previousPosition.equals(position) ? transform()
				: new LcTransform(previousPosition.lerp(position, partialTick), transform.rotation(), transform.scale());
	}

	public void markDirty() {
		revision++;
		stateRevision++;
	}

	public void beginPoseTick() {
		long now = level.getGameTime();
		if (poseTick != now) {
			poseTick = now;
			resetPose();
		}
	}

	public void resetPose() {
		previousPosition = position;
		previousTransform = transform;
	}

	public Vec3 previousPosition() {
		return previousPosition;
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
		return source != null || sourceId < 0 ? source : level.getEntity(sourceId);
	}

	public void applySourceId(int value) {
		sourceId = value;
	}

	public void setSource(@Nullable Entity value) {
		if (source != value) {
			source = value;
			markDirty();
		}
	}

	public @Nullable EntitySkillRuntime<?> boundSkillRuntime() {
		return skill;
	}

	public void bindSkill(@Nullable EntitySkillRuntime<?> runtime) {
		skill = runtime;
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
		if (Objects.equals(animation, animationId) && Objects.equals(texture, textureId)) {
			return;
		}

		animation = animationId;
		texture = textureId;
		appearanceRevision++;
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
	}

	public void added() {
		if (added && !removed && !started) {
			started = true;
			onAdded();
		}
	}

	public void applyPoseSnapshot(LcTransform value) {
		beginPoseTick();
		transform = value;
		position = value.position();
	}

	public void applySnapshot(LcTransform value, long createdAt, int ticks) {
		applyPoseSnapshot(value);
		createdGameTime = createdAt;
		lifetime = ticks;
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
