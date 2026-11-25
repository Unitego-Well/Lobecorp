package org.unitego.lobecorp.world.horde;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;

@SuppressWarnings("UnnecessaryModifier")
public interface IHordeProfile {
	Identifier id();

	String faction();

	HordeRules defaults();

	/// 平地稳定奔跑的每逻辑刻位移，不包含接敌加速与碰撞。
	double movementSpeed();

	boolean acceptsTarget(HordeTargetContext context, LivingEntity target);

	Mob createParticipant(ServerLevel level, HordeSpawnContext context);

	default boolean recognizesSavedParticipant(EntityType<?> type, @Nullable EntitySpawnReason spawnReason) {
		return false;
	}

	EntityDimensions dimensions();

	boolean startsCombat(IEntitySkill<?> skill);

	HordeVisualDefinition visuals();

	public default int spawnCutoffTicks() {
		return 0;
	}

	public default boolean clearsDebris(HordeInstance instance) {
		return false;
	}

	public default void stopped(MinecraftServer server, HordeInstance instance) {
	}
}
