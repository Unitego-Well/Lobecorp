package org.unitego.lobecorp.api.virtualentity;

import net.minecraft.server.level.ServerLevel;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.virtualentity.SkillVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;

public interface SkillVirtualEntities {
	static <T extends VirtualEntity> T add(T effect) {
		return VirtualEntities.add(effect);
	}

	static boolean remove(SkillVirtualEntity effect) {
		boolean active = !effect.isRemoved();
		effect.remove();
		return active;
	}

	static void removeForSkillRuntime(EntitySkillRuntime<?> runtime) {
		VirtualEntities.removeForSkillRuntime(runtime);
	}

	static void tick(ServerLevel level) {
		VirtualEntities.tick(level);
	}
}
