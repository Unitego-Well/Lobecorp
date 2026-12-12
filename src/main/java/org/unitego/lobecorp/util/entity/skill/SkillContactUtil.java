package org.unitego.lobecorp.util.entity.skill;

import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.SkillFact;
import org.unitego.lobecorp.world.hitbox.HitboxEffectContext;

public interface SkillContactUtil {
	static boolean apply(HitboxEffectContext context) {
		return apply(context, "contact");
	}

	static boolean apply(HitboxEffectContext context, String event) {
		var runtime = context.instance().skillRuntime();
		return runtime != null && runtime.skill() instanceof ConfiguredSkill<?> skill
				&& skill.apply(runtime, new SkillFact(event, context.target(), context.position(), context));
	}
}
