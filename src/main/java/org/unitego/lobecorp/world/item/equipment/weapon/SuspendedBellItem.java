package org.unitego.lobecorp.world.item.equipment.weapon;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.translation.WeaponHintTranslationKeys;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.entity.skill.SuspendedBellSkills;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.util.entity.skill.WeaponSkillUtil;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.entity.skill.SkillEffectEntry;
import org.unitego.lobecorp.world.entity.skill.SkillParameters;
import org.unitego.lobecorp.world.entity.skill.equipment.SuspendedBellSkill;
import org.unitego.lobecorp.world.item.component.ItemSkillEntry;
import org.unitego.lobecorp.world.item.component.ItemSkills;
import org.unitego.lobecorp.world.item.component.equipment.IWeaponComponent;
import org.unitego.lobecorp.world.item.operation.ItemOperation;
import org.unitego.lobecorp.world.item.operation.ItemOperationBinding;
import org.unitego.lobecorp.world.item.operation.ItemOperationHint;
import org.unitego.lobecorp.world.item.operation.ItemOperationPhase;
import org.unitego.lobecorp.world.virtualentity.SuspendedBellHead;

import java.util.ArrayList;
import java.util.List;

public class SuspendedBellItem extends EgoWeaponItem {
	private static final ItemOperationBinding INPUT = new ItemOperationBinding(false, 8, 0, 6);

	public SuspendedBellItem(Properties properties, List<IWeaponComponent> components) {
		super(properties.component(LcDataComponents.ITEM_SKILLS, skills()), components);
	}

	public static ItemSkills skills() {
		return new ItemSkills(List.of(
				entry("a1", 3, 8, 6, 0, 3, 6),
				entry("a2", 5, 10, 8, 0, 3, 8),
				entry("c1", 2, 8, 8, 12, 4, 10),
				entry("ground_cast", 1, 6, 5, 0, 4, 6),
				entry("throw", 3, 6, 5, 0, 4, 6),
				entry("recall", 0, 4, 4, 0, 3, 0),
				entry("charge", 0, -1, 6, 0, 4, 10),
				entry("air_swing", 2, 8, 4, 0, 3, 6),
				entry("kick", 1, 6, 4, 0, 2, 4),
				entry("dive", 0, 30, 6, 10, 4, 12),
				entry("brace", 0, -1, 4, 0, 3, 0)
		), List.of());
	}

	private static ItemSkillEntry entry(String action, int windup, int duration, int recovery,
	                                    int cooldown, double range, double amount) {
		return ItemSkillEntry.preset(Lobecorp.id("bell/" + action), Lobecorp.id("suspended_bell"))
				.configure(new SkillParameters(windup, duration, recovery, cooldown, action, range))
				.withCooldownGroup(Lobecorp.id("suspended_bell/" + action))
				.withEffects(List.of(
						new SkillEffectEntry("contact", Lobecorp.id("bell_damage"), amount),
						new SkillEffectEntry("throw", Lobecorp.id("bell_link"), amount),
						new SkillEffectEntry("recall", Lobecorp.id("bell_link"), 0),
						new SkillEffectEntry("pull", Lobecorp.id("bell_link"), 0),
						new SkillEffectEntry("fall", Lobecorp.id("bell_link"), 0),
						new SkillEffectEntry("throw_down", Lobecorp.id("bell_link"), amount),
						new SkillEffectEntry("abort_fall", Lobecorp.id("bell_link"), 0),
						new SkillEffectEntry("swing", Lobecorp.id("bell_link"), 0),
						new SkillEffectEntry("land", Lobecorp.id("bell_link"), amount)));
	}

	@Override
	public ItemOperationBinding operation(ItemOperation operation, InteractionHand hand) {
		return hand == InteractionHand.MAIN_HAND ? INPUT : null;
	}

	@Override
	public List<ItemOperationHint> hints(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) {
			return List.of();
		}
		var hints = new ArrayList<ItemOperationHint>();
		var active = EntitySkillUtil.getActiveSkills(player).stream()
				.filter(runtime -> runtime.skill().definition() == SuspendedBellSkills.ACTION.get()).findFirst().orElse(null);
		String motion = active == null ? "" : SuspendedBellSkill.motion(active);
		var head = SuspendedBellHead.find(player, hand);
		boolean ready = active == null || active.isInterruptibleBySkill();
		String attack = head != null ? player.onGround() ? "recall" : "kick"
				: motion.equals("a1") ? "a2" : player.onGround() ? "a1" : "air_swing";
		hints.add(hint(ItemOperation.ATTACK, ItemOperationPhase.SHORT_PRESS, attack, ready));
		hints.add(hint(ItemOperation.ATTACK, ItemOperationPhase.LONG_PRESS, "charge", ready));
		String alternate = motion.equals("a2")
				? active.state() == EntitySkillRuntime.SkillState.WINDUP ? "ground_cast"
				: active.isSuccessful() ? "c1"
				: active.state() == EntitySkillRuntime.SkillState.ACTIVE ? "fold" : "throw"
				: head == null ? "throw" : "recall";
		hints.add(hint(ItemOperation.USE, ItemOperationPhase.SHORT_PRESS, alternate,
				ready || alternate.equals("fold") && active.activeTicks() < 3));
		hints.add(hint(ItemOperation.USE, ItemOperationPhase.LONG_PRESS, "brace", ready && head != null && head.anchored()));
		if (motion.equals("brace")) {
			hints.add(new ItemOperationHint(ItemOperation.USE, ItemOperationPhase.RELEASE,
					Component.translatable(WeaponHintTranslationKeys.DIVE_CONDITION), head != null && head.anchored()));
		} else if (motion.equals("charge")) {
			hints.add(hint(ItemOperation.ATTACK, ItemOperationPhase.RELEASE,
					player.isShiftKeyDown() ? "spin" : "a1", true));
		}
		return List.copyOf(hints);
	}

	private static ItemOperationHint hint(ItemOperation operation, ItemOperationPhase phase, String action, boolean ready) {
		return new ItemOperationHint(operation, phase, Component.translatable(WeaponHintTranslationKeys.ACTIONS.get(action)), ready);
	}

	@Override
	public boolean onOperation(Player player, InteractionHand hand, ItemOperation operation,
	                           ItemOperationPhase phase, long heldTicks) {
		var active = EntitySkillUtil.getActiveSkills(player).stream()
				.filter(runtime -> runtime.skill().definition() == SuspendedBellSkills.ACTION.get()
						&& runtime.weaponSource() != null && runtime.weaponSource().hand() == hand)
				.findFirst().orElse(null);
		if (phase == ItemOperationPhase.CANCEL) {
			WeaponSkillUtil.cancelSource(player, hand);
			return true;
		}
		if (phase == ItemOperationPhase.RELEASE) {
			return active == null || active.control(SuspendedBellSkill.RELEASE);
		}
		if (phase == ItemOperationPhase.LONG_PRESS) {
			boolean dive = operation == ItemOperation.ATTACK && !player.onGround()
					&& player.getData(LcAttachmentTypes.ITEM_OPERATIONS).pitch > 45;
			return WeaponSkillUtil.castEntry(player, this, hand,
					Lobecorp.id(dive ? "bell/dive" : operation == ItemOperation.ATTACK ? "bell/charge" : "bell/brace"));
		}
		if (phase != ItemOperationPhase.SHORT_PRESS) {
			return true;
		}
		if (operation == ItemOperation.ATTACK) {
			if (SuspendedBellHead.find(player, hand) != null) {
				return WeaponSkillUtil.castEntry(player, this, hand,
						Lobecorp.id(player.onGround() ? "bell/recall" : "bell/kick"));
			}
			if (!player.onGround() && active == null) {
				return WeaponSkillUtil.castEntry(player, this, hand, Lobecorp.id("bell/air_swing"));
			}
			if (active == null) {
				return WeaponSkillUtil.castEntry(player, this, hand, Lobecorp.id("bell/a1"));
			}
			return SuspendedBellSkill.motion(active).equals("a1")
					&& WeaponSkillUtil.castEntry(player, this, hand, Lobecorp.id("bell/a2"));
		}
		if (active != null && SuspendedBellSkill.motion(active).equals("a2")) {
			if (active.state() == EntitySkillRuntime.SkillState.WINDUP) {
				return WeaponSkillUtil.castEntry(player, this, hand, Lobecorp.id("bell/ground_cast"));
			}
			if (active.isSuccessful()) {
				return WeaponSkillUtil.castEntry(player, this, hand, Lobecorp.id("bell/c1"));
			}
			if (active.state() == EntitySkillRuntime.SkillState.ACTIVE) {
				return active.control(SuspendedBellSkill.FOLD);
			}
		}
		String action = SuspendedBellHead.find(player, hand) != null ? "bell/recall"
				: player.onGround() && player.getData(LcAttachmentTypes.ITEM_OPERATIONS).pitch > 45
				? "bell/ground_cast" : "bell/throw";
		return WeaponSkillUtil.castEntry(player, this, hand, Lobecorp.id(action));
	}
}
