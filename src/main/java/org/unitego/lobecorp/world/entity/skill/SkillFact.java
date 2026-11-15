package org.unitego.lobecorp.world.entity.skill;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public record SkillFact(String kind, @Nullable Entity target, Vec3 position) {
}
