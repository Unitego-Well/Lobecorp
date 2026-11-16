package org.unitego.lobecorp.world.entity.skill;

import com.mojang.serialization.Codec;

public interface IConfigurableSkill<C extends ISkillConfiguration> {
	Class<C> configurationType();

	Codec<C> configurationCodec();

	C defaultConfiguration(SkillParameters timing);
}
