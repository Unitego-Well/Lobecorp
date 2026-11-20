package org.unitego.lobecorp.world.item.equipment.weapon.attack;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.entity.skill.ISkillAction;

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

	public boolean owns(ISkillAction<?> skill) {
		return normal.get().logic() == skill || special.get().logic() == skill;
	}

	public IEntitySkill<Player> normal() {
		return normal.get();
	}

	public Identifier normalId() {
		return identifier(normal);
	}

	public Identifier specialId() {
		return identifier(special);
	}

	public static Identifier identifier(Supplier<? extends IEntitySkill<?>> skill) {
		return skill instanceof DeferredHolder<?, ?> holder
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
