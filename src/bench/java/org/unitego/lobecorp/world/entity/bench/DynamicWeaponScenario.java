package org.unitego.lobecorp.world.entity.bench;

import com.mojang.serialization.JsonOps;
import com.zhongbai233.bench.api.BenchMetricDescriptor;
import com.zhongbai233.bench.api.MetricDirection;
import com.zhongbai233.bench.api.neoforge.server.BenchServerContext;
import com.zhongbai233.bench.api.neoforge.server.BenchServerScenario;
import com.zhongbai233.bench.api.neoforge.server.BenchStepResult;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.item.ItemOperations;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.network.ts.item.ItemOperationPayload;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.entity.skill.SuspendedBellSkills;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.registry.world.item.TestItems;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.util.entity.skill.WeaponSkillUtil;
import org.unitego.lobecorp.world.entity.skill.EntitySkillCooldownClock;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.entity.skill.SkillParameters;
import org.unitego.lobecorp.world.entity.skill.weapon.AimedWeaponSkill;
import org.unitego.lobecorp.world.entity.skill.weapon.SuspendedBellParameters;
import org.unitego.lobecorp.world.entity.skill.weapon.SuspendedBellMotion;
import org.unitego.lobecorp.world.entity.skill.weapon.SuspendedBellSkill;
import org.unitego.lobecorp.world.item.component.ItemSkillEntry;
import org.unitego.lobecorp.world.item.component.ItemSkills;
import org.unitego.lobecorp.world.item.component.VirtueRequirements;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoCrossbowItem;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponItem;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.item.equipment.weapon.SuspendedBellItem;
import org.unitego.lobecorp.world.item.operation.ItemOperation;
import org.unitego.lobecorp.world.item.operation.ItemOperationBinding;
import org.unitego.lobecorp.world.item.operation.ItemOperationPhase;
import org.unitego.lobecorp.world.item.operation.ItemOperationState;
import org.unitego.lobecorp.world.item.operation.ItemSkillTrigger;
import org.unitego.lobecorp.world.virtualentity.SuspendedBellHead;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class DynamicWeaponScenario implements BenchServerScenario {
	public static final String ID = "lobecorp.dynamic-weapon-skills";
	private static final BenchMetricDescriptor VERIFIED = new BenchMetricDescriptor(
			"lobecorp.dynamic_weapon.verified", "count", MetricDirection.NEUTRAL);
	private FakePlayer player;
	private ItemStack originalMain;
	private ItemStack originalOff;
	private int step;
	private int ticks;
	private long input;
	private long press;
	private int checks;
	private SuspendedBellHead head;
	private final List<IEgoWeapon> weapons = new ArrayList<>();
	private int weaponIndex;
	private int weaponTicks;
	private int normalStarted;
	private int nativeStarted;

	@Override
	public void setup(BenchServerContext context) {
		player = FakePlayerFactory.getMinecraft(context.level());
		originalMain = player.getMainHandItem().copy();
		originalOff = player.getOffhandItem().copy();
		player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		player.setPos(.5, 80, .5);
		player.setYRot(0);
		player.setXRot(0);
		player.setOnGround(true);
		EntitySkillUtil.clearTemporaryState(player);
		registrationAndPersistence();
		checkSourceIdentity();
		checkWeaponEntries();
		equip(TestItems.SUSPENDED_BELL.get().getDefaultInstance());
	}

	private void checkSourceIdentity() {
		var stack = EgoWeaponItems.SODA.get().getDefaultInstance();
		var source = new ItemOperationState.Source(stack, 2);
		var other = stack.copy();
		ItemOperations.assignSourceIdentity(other);
		require(!source.refresh(other, 2), "待分配身份时不接受同槽同型替换");
		ItemOperations.assignSourceIdentity(stack);
		var copy = stack.copy();
		require(source.refresh(copy, 2) && source.identity != null, "原栈取得身份后，同槽同步副本可接续首次输入");
		require(source.refresh(stack, 2), "已确认身份的同槽副本保留会话");
		require(!source.refresh(copy, 3) && !source.refresh(other, 2), "换槽或同型异身份结束会话");
	}

	private void checkWeaponEntries() {
		var weapon = EgoWeaponItems.SODA.get();
		var stack = weapon.getDefaultInstance();
		var entries = stack.getOrDefault(LcDataComponents.ITEM_SKILLS, ItemSkills.EMPTY);
		var primary = entries.find(ItemSkills.PRIMARY).orElseThrow();
		var alias = ItemSkillEntry.preset(Lobecorp.id("bench_alias"), primary.logic());
		stack.set(LcDataComponents.ITEM_SKILLS, entries.editInnate(existing -> {
			var reordered = new ArrayList<>(existing);
			reordered.addFirst(alias);
			return reordered;
		}));
		stack.set(LcDataComponents.VIRTUE_REQUIREMENTS, VirtueRequirements.NONE);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.setItemInHand(InteractionHand.OFF_HAND, stack);
		require(EntitySkillUtil.getSkills(player).stream().noneMatch(skill -> skill.definition() == weapon.attackSkill()),
				"主手专用武器放副手不授予技能");
		player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		equip(stack);
		require(WeaponSkillUtil.cast(player, weapon, InteractionHand.MAIN_HAND, weapon.attackSkill()), "静态绑定可以施放");
		require(player.getData(LcAttachmentTypes.ITEM_OPERATIONS).requestedEntry.equals(primary),
				"同逻辑别名排在第一项也不会取代静态绑定");
		EntitySkillUtil.clearTemporaryState(player);
	}

	private void registrationAndPersistence() {
		require(!EgoWeaponItems.REGISTER.getEntries().isEmpty(), "武器注册表含有可验证的装备");
		require(!ProjectileWeaponItem.class.isAssignableFrom(EgoWeaponItem.class), "generic weapon inheritance");
		long crossbows = EgoWeaponItems.REGISTER.getEntries().stream().filter(holder ->
				holder.get() instanceof EgoCrossbowItem).count();
		require(crossbows == 3, "native crossbow inheritance");
		for (var holder : EgoWeaponItems.REGISTER.getEntries()) {
			var weapon = (IEgoWeapon) holder.get();
			var component = holder.get().getDefaultInstance().get(LcDataComponents.ITEM_SKILLS);
			require(component != null && component.entries().allMatch(entry ->
					entry.resolve(holder.getId()).isPresent()), "weapon default bindings: " + holder.getId());
			weapons.add(weapon);
		}
		var skills = SuspendedBellItem.skills();
		var json = ItemSkills.CODEC.encodeStart(JsonOps.INSTANCE, skills).getOrThrow();
		require(ItemSkills.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow().equals(skills), "component roundtrip");
		var test = ItemSkillEntry.preset(Lobecorp.id("test"), SuspendedBellSkills.ACTION.getId());
		var installed = skills.withRegular(test);
		var first = installed.find(test.id()).orElseThrow();
		var reinstalled = installed.withoutRegular(test.id()).withRegular(test).find(test.id()).orElseThrow();
		require(!first.installation().equals(reinstalled.installation()), "installation identity");
		var clock = new EntitySkillCooldownClock();
		var key = Lobecorp.id("test_cooldown");
		var remaining = clock.advance(Map.of(key, 10L), 1, 1);
		require(remaining.get(key) == 9, "cooldown first tick");
		require(clock.advance(remaining, 1, 1).get(key) == 9, "cooldown once per tick");
		require(clock.advance(remaining, 100, 1).get(key) == 8, "cooldown no unloaded catchup");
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
		player.tickCount++;
		EntitySkillUtil.tick(player);
		ItemOperations.tick(player);
		ticks++;
		switch (step) {
			case 0 -> {
				gesture(ItemOperation.ATTACK, ItemOperationPhase.SHORT_PRESS);
				require(motion().equals("a1"), "first click");
				next();
			}
			case 1 -> {
				if (ticks >= 7) {
					gesture(ItemOperation.ATTACK, ItemOperationPhase.SHORT_PRESS);
					require(motion().equals("a2"), "second click");
					next();
				}
			}
			case 2 -> {
				gesture(ItemOperation.USE, ItemOperationPhase.SHORT_PRESS);
				require(motion().equals("ground_cast"), "windup replacement");
				next();
			}
			case 3 -> {
				head = SuspendedBellHead.find(player, InteractionHand.MAIN_HAND);
				if (head != null) {
					equip(EgoWeaponItems.PENITENCE.get().getDefaultInstance());
					require(EntitySkillUtil.getActiveSkills(player).isEmpty(), "switch cancels held action");
					require(!head.isRemoved(), "released head survives switch");
					next();
				} else {
					require(ticks < 12, "head release deadline");
				}
			}
			case 4 -> {
				dynamicCache();
				next();
			}
			case 5 -> {
				EntitySkillUtil.clearRuntimeState(player);
				equip(TestItems.SUSPENDED_BELL.get().getDefaultInstance());
				press++;
				send(ItemOperation.ATTACK, ItemOperationPhase.PRESS);
				ItemOperations.tick(player);
				next();
			}
			case 6 -> {
				if (ticks >= 10) {
					require(EntitySkillUtil.getActiveSkills(player).isEmpty(), "server does not classify long press");
					send(ItemOperation.ATTACK, ItemOperationPhase.LONG_PRESS);
					ItemOperations.tick(player);
					require(motion().equals("charge"), "client long gesture");
					var charged = EntitySkillUtil.getActiveSkills(player).getFirst();
					send(ItemOperation.ATTACK, ItemOperationPhase.SHORT_PRESS);
					ItemOperations.tick(player);
					require(EntitySkillUtil.getActiveSkills(player).contains(charged) && motion().equals("charge"),
							"同一次长按不会再被作为短按处理");
					send(ItemOperation.ATTACK, ItemOperationPhase.RELEASE);
					ItemOperations.tick(player);
					require(motion().equals("a1"), "release controls current action");
					next();
				}
			}
			case 7 -> {
				cooldownAcrossSwitch();
				next();
			}
			case 8 -> {
				if (weaponIndex >= weapons.size()) {
					next();
				} else {
					weapon(context);
				}
			}
			case 9 -> {
				EntitySkillUtil.clearRuntimeState(player);
				equip(TestItems.SUSPENDED_BELL.get().getDefaultInstance());
				player.setOnGround(false);
				gesture(ItemOperation.ATTACK, ItemOperationPhase.SHORT_PRESS);
				require(motion().equals("air_swing"), "airborne short attack");
				EntitySkillUtil.clearRuntimeState(player);
				require(WeaponSkillUtil.castEntry(player, (IEgoWeapon) player.getMainHandItem().getItem(),
						InteractionHand.MAIN_HAND, Lobecorp.id("bell/dive")), "airborne dive start");
				var dive = EntitySkillUtil.getActiveSkills(player).getFirst();
				require(dive.control(SuspendedBellSkill.RELEASE), "dive release control");
				require(motion().equals("throw") && player.getDeltaMovement().y >= -.2,
						"release aborts dive without landing impact");
				require(SuspendedBellHead.find(player, InteractionHand.MAIN_HAND) != null, "downward independent head");
				player.setOnGround(true);
				next();
			}
			default -> {
				context.metrics().record(VERIFIED, checks);
				return BenchStepResult.COMPLETE;
			}
		}
		context.metrics().record(VERIFIED, checks);
		return BenchStepResult.CONTINUE;
	}

	private void dynamicCache() {
		var weapon = (IEgoWeapon) player.getMainHandItem().getItem();
		var scope = BuiltInRegistries.ITEM.getKey(weapon.asItem());
		var first = ItemSkillEntry.preset(Lobecorp.id("first"), SuspendedBellSkills.ACTION.getId())
				.configure(new SuspendedBellParameters(new SkillParameters(4, 10, 6, 0), SuspendedBellMotion.A1, 3));
		var follow = ItemSkillEntry.preset(Lobecorp.id("follow"), SuspendedBellSkills.ACTION.getId())
				.configure(new SuspendedBellParameters(new SkillParameters(1, 4, 2, 0), SuspendedBellMotion.A2, 3))
				.withTriggers(List.of(new ItemSkillTrigger(ItemOperation.USE, ItemOperationPhase.PRESS,
						new ItemOperationBinding(true, 0, 0, 10), Optional.of(first.id()),
						Optional.of(EntitySkillRuntime.SkillState.RECOVERY), 0, 100,
						Optional.empty(), Optional.empty(), -90, 90, Optional.empty())));
		var stack = player.getMainHandItem();
		stack.set(LcDataComponents.ITEM_SKILLS, stack.get(LcDataComponents.ITEM_SKILLS).withRegular(first).withRegular(follow));
		require(WeaponSkillUtil.castEntry(player, weapon, InteractionHand.MAIN_HAND, first.id()), "dynamic skill start");
		gesture(ItemOperation.USE, ItemOperationPhase.PRESS);
		var source = player.getData(LcAttachmentTypes.ITEM_OPERATIONS).sources().get(InteractionHand.MAIN_HAND);
		require(source.buffered != null, "window buffer");
		stack.set(LcDataComponents.ITEM_SKILLS, stack.get(LcDataComponents.ITEM_SKILLS).withRegular(
				ItemSkillEntry.preset(Lobecorp.id("unrelated"), SuspendedBellSkills.ACTION.getId())));
		ItemOperations.tick(player);
		require(source.buffered != null, "unrelated edit retains buffer");
		var currentFollow = stack.get(LcDataComponents.ITEM_SKILLS).find(follow.id()).orElseThrow();
		stack.set(LcDataComponents.ITEM_SKILLS, stack.get(LcDataComponents.ITEM_SKILLS)
				.withRegular(currentFollow.configure(new SuspendedBellParameters(new SkillParameters(1, 5, 2, 0), SuspendedBellMotion.A2, 3))));
		ItemOperations.tick(player);
		require(source.buffered == null, "target edit invalidates buffer");
		require(!EntitySkillUtil.getActiveSkills(player).isEmpty(), "edit does not cancel current action");
		require(first.resolve(scope).orElseThrow().cooldownKey().equals(
						first.configure(new SuspendedBellParameters(new SkillParameters(4, 12, 6, 2), SuspendedBellMotion.A1, 4)).resolve(scope).orElseThrow().cooldownKey()),
				"parameter edit retains cooldown identity");
	}

	private void cooldownAcrossSwitch() {
		EntitySkillUtil.clearRuntimeState(player);
		var stack = player.getMainHandItem();
		var weapon = (IEgoWeapon) stack.getItem();
		var entry = stack.get(LcDataComponents.ITEM_SKILLS).find(Lobecorp.id("bell/c1")).orElseThrow();
		require(WeaponSkillUtil.castEntry(player, weapon, InteractionHand.MAIN_HAND, entry.id()), "cooldown skill start");
		var definition = entry.resolve(BuiltInRegistries.ITEM.getKey(stack.getItem())).orElseThrow();
		int cooldown = EntitySkillUtil.cooldownTicks(player, definition);
		require(cooldown == 12, "cooldown recorded");
		equip(TestItems.SUSPENDED_BELL.get().getDefaultInstance());
		require(EntitySkillUtil.getActiveSkills(player).isEmpty(), "same-type stack switch cancels");
		require(EntitySkillUtil.cooldownTicks(player, definition) == cooldown, "switch retains cooldown");
		require(WeaponSkillUtil.castEntry(player, (IEgoWeapon) player.getMainHandItem().getItem(),
				InteractionHand.MAIN_HAND, Lobecorp.id("bell/a1")), "start before same-tick slot swap");
		int selected = player.getInventory().getSelectedSlot();
		player.getInventory().setSelectedSlot((selected + 1) % 9);
		player.getInventory().setSelectedSlot(selected);
		ItemOperations.refreshSources(player);
		require(EntitySkillUtil.getActiveSkills(player).isEmpty(), "same-tick away and back cancels");
	}

	private void weapon(BenchServerContext context) {
		var weapon = weapons.get(weaponIndex);
		if (weaponTicks == 0) {
			equip(weapon.asItem().getDefaultInstance());
			if (weapon instanceof EgoCrossbowItem crossbow) {
				player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.ARROW, 64));
				crossbow.use(context.level(), player, InteractionHand.MAIN_HAND);
				crossbow.onUseTick(context.level(), player, player.getMainHandItem(), 0);
				crossbow.releaseUsing(player.getMainHandItem(), context.level(), player, 0);
				require(CrossbowItem.isCharged(player.getMainHandItem()), "native crossbow charges");
				nativeStarted++;
			} else {
				var entry = AimedWeaponSkill.usesAimControls(player.getMainHandItem()) ? ItemSkills.AIM : ItemSkills.PRIMARY;
				require(WeaponSkillUtil.castEntry(player, weapon, InteractionHand.MAIN_HAND, entry),
						"weapon starts: " + BuiltInRegistries.ITEM.getKey(weapon.asItem()));
				normalStarted++;
			}
		}
		if (++weaponTicks >= Math.max(5, weapon.cadence().interval(player, InteractionHand.MAIN_HAND) + 3)) {
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			ItemOperations.refreshSources(player);
			require(EntitySkillUtil.getActiveSkills(player).isEmpty(), "weapon switch clears runtime");
			weaponIndex++;
			weaponTicks = 0;
		}
	}

	private void gesture(ItemOperation operation, ItemOperationPhase gesture) {
		press++;
		send(operation, ItemOperationPhase.PRESS);
		if (gesture != ItemOperationPhase.PRESS) {
			send(operation, gesture);
		}
		send(operation, ItemOperationPhase.RELEASE);
		ItemOperations.tick(player);
	}

	private void send(ItemOperation operation, ItemOperationPhase phase) {
		ItemOperations.enqueue(player, new ItemOperationPayload(InteractionHand.MAIN_HAND, operation, phase,
				press, ++input, player.getMainHandItem().get(LcDataComponents.WEAPON_SOURCE_ID),
				player.getInventory().getSelectedSlot(), false, false, 0, 0));
	}

	private String motion() {
		return EntitySkillUtil.getActiveSkills(player).stream().findFirst()
				.map(runtime -> SuspendedBellSkill.motion(runtime).getSerializedName()).orElse("");
	}

	private void equip(ItemStack stack) {
		stack.set(LcDataComponents.VIRTUE_REQUIREMENTS, VirtueRequirements.NONE);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		ItemOperations.refreshSources(player);
	}

	private void next() {
		step++;
		ticks = 0;
	}

	private void require(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
		checks++;
	}

	@Override
	public void verify(BenchServerContext context) {
		require(step == 10 && checks >= 24 && weaponIndex == weapons.size()
				&& normalStarted + nativeStarted == weapons.size() && nativeStarted == 3,
				"scenario completion");
		Lobecorp.LOGGER.info("Headless dynamic weapon scenario complete: {} checks", checks);
	}

	@Override
	public void teardown(BenchServerContext context) {
		if (player != null) {
			EntitySkillUtil.clearTemporaryState(player);
			player.setItemInHand(InteractionHand.MAIN_HAND, originalMain);
			player.setItemInHand(InteractionHand.OFF_HAND, originalOff);
			player.removeData(LcAttachmentTypes.ITEM_OPERATIONS);
		}
		VirtualEntities.data(context.level()).entities().values().stream()
				.filter(entity -> entity instanceof SuspendedBellHead && entity.source() == player)
				.toList().forEach(VirtualEntity::remove);
	}
}
