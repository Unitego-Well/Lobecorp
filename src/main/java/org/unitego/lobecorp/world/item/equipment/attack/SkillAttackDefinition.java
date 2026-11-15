package org.unitego.lobecorp.world.item.equipment.attack;

import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;

import java.util.function.Supplier;

public class SkillAttackDefinition extends WeaponAttackDefinition {
	private final Supplier<? extends IEntitySkill<Player>> normal;
	private final Supplier<? extends IEntitySkill<Player>> special;

	public SkillAttackDefinition(double range, Supplier<? extends IEntitySkill<Player>> normal,
	                             Supplier<? extends IEntitySkill<Player>> special) {
		super(range);
		this.normal = normal;
		this.special = special;
	}

	public boolean owns(org.unitego.lobecorp.world.entity.skill.ISkillAction<?> skill) {
		return normal.get().logic() == skill || special.get().logic() == skill;
	}

	public IEntitySkill<Player> normal() {
		return normal.get();
	}

	public net.minecraft.resources.Identifier normalId() {
		return identifier(normal);
	}

	public net.minecraft.resources.Identifier specialId() {
		return identifier(special);
	}

	public static net.minecraft.resources.Identifier identifier(Supplier<? extends IEntitySkill<?>> skill) {
		return skill instanceof net.neoforged.neoforge.registries.DeferredHolder<?, ?> holder
				? holder.getId() : skill.get().id();
	}

	public IEntitySkill<Player> special() {
		return special.get();
	}

	@Override
	public boolean remote() {
		return false;
	}

}
