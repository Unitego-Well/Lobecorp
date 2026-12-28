package org.unitego.lobecorp.world.entity.bench;

import net.minecraft.world.item.CrossbowItem;
import com.zhongbai233.bench.api.BenchMetricDescriptor;
import com.zhongbai233.bench.api.MetricDirection;
import com.zhongbai233.bench.api.neoforge.server.BenchServerContext;
import com.zhongbai233.bench.api.neoforge.server.BenchServerScenario;
import com.zhongbai233.bench.api.neoforge.server.BenchStepResult;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.item.ItemOperations;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.registry.world.virtualentity.VirtualEntityTypes;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.entity.skill.effect.weapon.ParadiseSpikeEffect;
import org.unitego.lobecorp.world.entity.skill.weapon.AimedWeaponSkill;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.item.component.VirtueRequirements;
import org.unitego.lobecorp.world.item.component.WeaponDamageTypes;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.MeleeAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.item.operation.IItemOperations;
import org.unitego.lobecorp.world.item.operation.ItemOperation;
import org.unitego.lobecorp.world.item.operation.ItemOperationPhase;
import org.unitego.lobecorp.world.virtualentity.DynamicVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.StaticVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class WeaponVirtualEntityScenario implements BenchServerScenario {
	public static final String ID = "lobecorp.weapon-virtual-entities";
	private final List<IEgoWeapon> weapons = new ArrayList<>();
	private final List<VirtualEntity> owned = new ArrayList<>();
	private FakePlayer player;
	private ItemStack originalMain;
	private ItemStack originalOff;
	private int index;
	private int ticks;
	private int skillEntries;
	private int nativeEntries;
	private long sequence;
	private static final BenchMetricDescriptor VERIFIED = new BenchMetricDescriptor(
			"lobecorp.weapon_virtual.verified", "count", MetricDirection.NEUTRAL);

	@Override
	public void setup(BenchServerContext context) {
		var level = context.level();
		player = FakePlayerFactory.getMinecraft(level);
		EntitySkillUtil.clearTemporaryState(player);
		originalMain = player.getMainHandItem().copy();
		originalOff = player.getOffhandItem().copy();
		player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		player.setPos(.5, 80, .5);
		checkDelayedSpike(level);
		for (var holder : EgoWeaponItems.BUILDERS.keySet()) {
			if (!(IEgoWeapon.provider(holder.get()) instanceof IEgoWeapon weapon) || weapon.attackSkill() == null) {
				throw new AssertionError("Unregistered weapon skill");
			}
			weapons.add(weapon);
		}
		if (weapons.isEmpty()) {
			throw new AssertionError("武器注册表为空");
		}
		var removed = new int[1];
		var staticEntity = new StaticVirtualEntity(VirtualEntityTypes.STATIC.get(), level) {
			@Override
			protected void onRemoved() {
				removed[0]++;
			}
		};
		VirtualEntities.add(staticEntity);
		staticEntity.remove();
		staticEntity.remove();
		if (removed[0] != 1) {
			throw new AssertionError("Removal is not idempotent");
		}
		var dynamic = new DynamicVirtualEntity(VirtualEntityTypes.DYNAMIC.get(), level);
		dynamic.setPosition(player.position());
		dynamic.setVelocity(new Vec3(.25, 0, 0));
		dynamic.setLifetime(4);
		owned.add(VirtualEntities.add(dynamic));
	}

	private void checkDelayedSpike(ServerLevel level) {
		var weapon = EgoWeaponItems.PARADISE_LOST.get();
		var original = weapon.getDefaultInstance();
		ItemOperations.assignSourceIdentity(original);
		var identity = original.get(LcDataComponents.WEAPON_SOURCE_ID);
		original.set(LcDataComponents.WEAPON_DAMAGE_TYPES, new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED));
		var owner = Objects.requireNonNull(EntityType.PIG.create(level, EntitySpawnReason.COMMAND));
		var target = Objects.requireNonNull(EntityType.PIG.create(level, EntitySpawnReason.COMMAND));
		owner.setPos(1.5, 80, 2.5);
		target.setPos(6.5, 80, 2.5);
		owner.setItemInHand(InteractionHand.MAIN_HAND, original);
		var spike = new ParadiseSpikeEffect(level, owner, IEgoWeapon.require(weapon), target.position(), 1, original, List.of(LcDamageType.PHYSICS));
		try {
			if (!level.addFreshEntity(owner) || !level.addFreshEntity(target)) {
				throw new AssertionError("无法生成尖刺来源和目标");
			}

			VirtualEntities.add(spike);
			spike.applySnapshot(spike.transform(), level.getGameTime() - 7, 10);
			var changed = new WeaponDamageTypes(List.of(LcDamageType.SPIRIT), WeaponDamageTypes.Selection.FIXED);
			original.set(LcDataComponents.WEAPON_DAMAGE_TYPES, changed);
			var replacement = weapon.getDefaultInstance();
			replacement.set(LcDataComponents.WEAPON_DAMAGE_TYPES, changed);
			ItemOperations.assignSourceIdentity(replacement);
			owner.setItemInHand(InteractionHand.MAIN_HAND, replacement);
			spike.tick();
			HitboxManager.tick(level);
			var damage = target.getLastDamageSource();
			var attack = damage == null ? null : damage.lobecorp$getEquipmentAttack();
			if (attack == null || !attack.plan().channels().equals(List.of(LcDamageType.PHYSICS))
					|| !Objects.equals(identity, attack.stack().get(LcDataComponents.WEAPON_SOURCE_ID))
					|| !attack.stack().get(LcDataComponents.WEAPON_DAMAGE_TYPES).channels().equals(attack.plan().channels())) {
				throw new AssertionError("第八刻的尖刺应保留发射时的伤害通道和来源栈");
			}
		} finally {
			spike.remove();
			target.discard();
			owner.discard();
		}
	}

	@Override
	public BenchStepResult stabilize(BenchServerContext context) {
		return BenchStepResult.COMPLETE;
	}

	@Override
	public BenchStepResult warmup(BenchServerContext context) {
		return BenchStepResult.COMPLETE;
	}

	@Override
	public BenchStepResult measure(BenchServerContext context) {
		if (index >= weapons.size()) {
			return BenchStepResult.COMPLETE;
		}
		var weapon = weapons.get(index);
		if (ticks == 0) {
			var stack = weapon.asItem().getDefaultInstance();
			stack.set(LcDataComponents.VIRTUE_REQUIREMENTS, VirtueRequirements.NONE);
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			ItemOperations.refreshSources(player);
			int before = player.getData(LcAttachmentTypes.ACTIVE_ENTITY_SKILLS).active.size();
			var hand = InteractionHand.MAIN_HAND;
			var operation = AimedWeaponSkill.usesAimControls(stack) ? ItemOperation.USE : ItemOperation.ATTACK;
			var controls = (IItemOperations) weapon;
			if (weapon.asItem() instanceof CrossbowItem crossbow) {
				player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.ARROW, 64));
				crossbow.use(context.level(), player, hand);
				crossbow.onUseTick(context.level(), player, stack, 0);
				crossbow.releaseUsing(stack, context.level(), player, 0);
				nativeEntries++;
			} else if (controls.operation(stack, operation, hand) == null && weapon.attackDefinition() instanceof MeleeAttackDefinition) {
				if (EntitySkillUtil.getSkills(player).stream().noneMatch(skill -> skill.definition() == weapon.attackSkill())) {
					throw new AssertionError("原版近战入口未授予已装备条目：" + weapon);
				}

				nativeEntries++;
			} else {
				long request = ++sequence;
				var expected = operation == ItemOperation.USE ? weapon.equipment().aimSkill().get() : weapon.attackSkill();
				ItemOperations.receive(player, hand, operation, ItemOperationPhase.PRESS, request);
				if (!EntitySkillUtil.isCasting(player, expected) && !EntitySkillUtil.isOnCooldown(player, expected)) {
					throw new AssertionError("Weapon skill rejected: " + weapon);
				}
				ItemOperations.receive(player, hand, operation, ItemOperationPhase.RELEASE, request);
				skillEntries++;
				if (player.getData(LcAttachmentTypes.ACTIVE_ENTITY_SKILLS).active.size() < before) {
					throw new AssertionError("Unexpected runtime replacement");
				}
			}
		}
		ItemOperations.tick(player);
		EntitySkillUtil.tick(player);
		if (++ticks >= Math.max(5, weapon.cadence().interval(player, InteractionHand.MAIN_HAND) + 3)) {
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			ItemOperations.refreshSources(player);
			if (!EntitySkillUtil.getActiveSkills(player).isEmpty()) {
				throw new AssertionError("Source switch left an active skill");
			}
			ticks = 0;
			index++;
			context.metrics().record(VERIFIED, index);
		}
		return BenchStepResult.CONTINUE;
	}

	@Override
	public void verify(BenchServerContext context) {
		if (index != weapons.size() || skillEntries + nativeEntries != index) {
			throw new AssertionError("武器入口检查不完整：" + index + "/" + weapons.size());
		}
		if (!owned.getFirst().isRemoved()) {
			throw new AssertionError("Virtual entity did not expire");
		}
		Lobecorp.LOGGER.info("Weapon virtual entity scenario complete: {} registered weapons, {} skill entries, {} vanilla entries", index, skillEntries, nativeEntries);
	}

	@Override
	public void teardown(BenchServerContext context) {
		if (player != null) {
			EntitySkillUtil.clearRuntimeState(player);
			player.setItemInHand(InteractionHand.MAIN_HAND, originalMain);
			player.setItemInHand(InteractionHand.OFF_HAND, originalOff);
			player.removeData(LcAttachmentTypes.ITEM_OPERATIONS);
		}
		owned.forEach(VirtualEntity::remove);
	}
}
