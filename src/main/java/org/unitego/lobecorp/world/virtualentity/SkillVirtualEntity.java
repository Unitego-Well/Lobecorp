package org.unitego.lobecorp.world.virtualentity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;

public abstract class SkillVirtualEntity extends StaticVirtualEntity {
	protected SkillVirtualEntity(VirtualEntityType<?> type, Level level) {
		super(type, level);
	}

	protected SkillVirtualEntity(VirtualEntityType<?> type, ServerLevel level, Vec3 position, int lifetimeTicks,
	                             @Nullable Entity source, boolean removeWhenSourceUnavailable,
	                             @Nullable EntitySkillRuntime<?> runtime, boolean removeWhenSkillRuntimeEnds) {
		super(type, level);
		setPosition(position);
		setLifetime(lifetimeTicks);
		setSource(source);
		if (removeWhenSourceUnavailable && source != null) {
			mount(IVirtualEntityHost.entity(source));
		}
		bindSkill(removeWhenSkillRuntimeEnds ? runtime : null);
	}

	public ServerLevel serverLevel() {
		return (ServerLevel) level();
	}

	@Override
	public boolean needsTick() {
		return true;
	}

	@Override
	public void tick() {
		if (level() instanceof ServerLevel) {
			if (host() instanceof IVirtualEntityHost.EntityHost && source() != null && !source().isAlive()) {
				remove();
				return;
			}

			tickEffect();
		}
	}

	protected abstract void tickEffect();
}
