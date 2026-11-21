package org.unitego.lobecorp.world.entity.bench;

import com.zhongbai233.bench.api.BenchMetricDescriptor;
import com.zhongbai233.bench.api.MetricDirection;
import com.zhongbai233.bench.api.neoforge.server.BenchServerContext;
import com.zhongbai233.bench.api.neoforge.server.BenchServerScenario;
import com.zhongbai233.bench.api.neoforge.server.BenchStepResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.item.ItemOperations;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.registry.world.virtualentity.VirtualEntityTypes;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.item.component.VirtueRequirements;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.NativeCrossbowAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponItem;
import org.unitego.lobecorp.world.item.operation.ItemOperation;
import org.unitego.lobecorp.world.item.operation.ItemOperationPhase;
import org.unitego.lobecorp.world.virtualentity.DynamicVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.StaticVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;

import java.util.ArrayList;
import java.util.List;

public class WeaponVirtualEntityScenario implements BenchServerScenario {
	public static final String ID = "lobecorp.weapon-virtual-entities";
	private final List<EgoWeaponItem> weapons = new ArrayList<>();
	private final List<VirtualEntity> owned = new ArrayList<>();
	private FakePlayer player;
	private ItemStack originalMain;
	private ItemStack originalOff;
	private int index;
	private int ticks;
	private int started;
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
		for (var holder : EgoWeaponItems.REGISTER.getEntries()) {
			if (!(holder.get() instanceof EgoWeaponItem weapon) || weapon.attackSkill() == null) {
				throw new AssertionError("Unregistered weapon skill");
			}
			weapons.add(weapon);
		}
		if (weapons.size() != 68) {
			throw new AssertionError("Expected 68 weapons, got " + weapons.size());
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
			var stack = weapon.getDefaultInstance();
			stack.set(LcDataComponents.VIRTUE_REQUIREMENTS, VirtueRequirements.NONE);
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			ItemOperations.refreshSources(player);
			int before = player.getData(LcAttachmentTypes.ACTIVE_ENTITY_SKILLS).active.size();
			if (weapon.attackDefinition() instanceof NativeCrossbowAttackDefinition) {
				player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.ARROW, 64));
				weapon.use(context.level(), player, InteractionHand.MAIN_HAND);
				weapon.onUseTick(context.level(), player, stack, 0);
				weapon.releaseUsing(stack, context.level(), player, 0);
			} else {
				long request = ++sequence;
				ItemOperations.receive(player, InteractionHand.MAIN_HAND, ItemOperation.ATTACK, ItemOperationPhase.PRESS, request);
				if (!EntitySkillUtil.isCasting(player, weapon.attackSkill())
						&& !EntitySkillUtil.isOnCooldown(player, weapon.attackSkill())) {
					throw new AssertionError("Weapon skill rejected: " + weapon);
				}
				ItemOperations.receive(player, InteractionHand.MAIN_HAND, ItemOperation.ATTACK, ItemOperationPhase.RELEASE, request);
				started++;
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
		if (index != 68 || started != 65) {
			throw new AssertionError("Incomplete weapon migration: " + index + "/" + started);
		}
		if (!owned.getFirst().isRemoved()) {
			throw new AssertionError("Virtual entity did not expire");
		}
		Lobecorp.LOGGER.info("武器虚拟实体无头场景完成：68 件登记、65 次技能触发、3 件弩入口调用、到期与重复移除检查");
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
