package org.unitego.lobecorp.world.entity.skill;

public interface ISkillEffect {
	boolean apply(EntitySkillRuntime<?> runtime, SkillFact fact, double amount);
}
