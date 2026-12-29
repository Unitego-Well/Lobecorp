package org.unitego.lobecorp.world.entity.damage;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageScaling;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.virtualentity.SkillVirtualEntities;
import org.unitego.lobecorp.events.LivingEntityEvents;
import org.unitego.lobecorp.event.damage.LivingResourceChangeEvent;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.util.entity.combat.CombatUtil;
import org.unitego.lobecorp.util.entity.damage.ContinuousDamageUtil;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.util.entity.damage.MultiDamageUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponEffectUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponEventUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.world.entity.damage.continuous.DamageActionType;
import org.unitego.lobecorp.world.entity.damage.continuous.DamageSourceSpec;
import org.unitego.lobecorp.world.entity.skill.effect.weapon.WeaponBurstEffect;
import org.unitego.lobecorp.world.entity.skill.weapon.LoveAndHateAttack;
import org.unitego.lobecorp.world.hitbox.HitboxInstance;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.item.component.WeaponDamageTypes;
import org.unitego.lobecorp.world.item.component.weapon.ChanceAttackComponent;
import org.unitego.lobecorp.world.item.component.weapon.DamageRoll;
import org.unitego.lobecorp.world.item.component.weapon.IWeaponKillComponent;
import org.unitego.lobecorp.world.item.component.weapon.IWeaponPattern;
import org.unitego.lobecorp.world.item.component.weapon.RepeatedAttackComponent;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponAttackPlan;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.WeaponAttackDefinition;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.unitego.lobecorp.network.tc.virtualentity.VirtualEntityStatePayload;
import org.unitego.lobecorp.world.virtualentity.MagicStarVirtualEntity;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

public class MultiDamageDispatchTest {
	private static final List<LcDamageType> COLORS = List.of(
			LcDamageType.PHYSICS, LcDamageType.SPIRIT, LcDamageType.EROSION, LcDamageType.THE_SOUL);

	@Test
	public void managedFourColorAttackUsesIndependentSourcesInDeclaredOrder() {
		var level = mock(ServerLevel.class);
		var target = target(level);
		var template = source();
		var colors = new ArrayList<LcDamageType>();
		var sources = new ArrayList<DamageSource>();
		when(target.hurtServer(same(level), any(DamageSource.class), anyFloat())).thenAnswer(call -> {
			var segment = call.getArgument(1, DamageSource.class);
			assertNotSame(template, segment);
			assertEquals(1, segment.lobecorp$getLcDamageTypes().size());
			assertEquals(7F, call.getArgument(2, Float.class).floatValue());
			boolean additional = !sources.isEmpty();
			assertEquals(additional, segment.lobecorp$isAdditionalDamage());
			assertEquals(additional, segment.is(DamageTypeTags.BYPASSES_COOLDOWN));
			assertEquals(additional, segment.is(DamageTypeTags.NO_KNOCKBACK));
			assertEquals(additional, segment.is(DamageTypeTags.AVOIDS_GUARDIAN_THORNS));
			sources.add(segment);
			colors.add(segment.lobecorp$getLcDamageTypes().iterator().next());
			post(target, segment, 7);
			return additional;
		});

		assertTrue(MultiDamageUtil.dispatch(level, target, template, MultiDamageUtil.parts(COLORS, 7)));
		assertEquals(COLORS, colors);
		assertEquals(4, sources.stream().distinct().count());
		assertTrue(template.lobecorp$getLcDamageTypes().isEmpty());
		assertTrue(sources.stream().allMatch(segment -> segment.lobecorp$getDamageBatch() == null));
	}

	@Test
	public void nativeBurstCarriesScaledPrimaryAndFollowUpToTheNextTick() throws ReflectiveOperationException {
		assertNativeBurstDifficulty(new RepeatedAttackComponent(5), List.of(15F, 15F));
	}

	@Test
	public void moonlightBurstScalesIndependentlyRolledStrikesWhenTheyReachThePlayer() throws ReflectiveOperationException {
		var pattern = new ChanceAttackComponent(0.15F,
				List.of(DamageRoll.fixed(5.5F), DamageRoll.fixed(5.5F), DamageRoll.fixed(10F)), List.of());
		assertNativeBurstDifficulty(pattern, List.of(5.5F, 8.25F, 15F));
	}

	private static void assertNativeBurstDifficulty(IWeaponPattern pattern, List<Float> expected) throws ReflectiveOperationException {
		var level = mock(ServerLevel.class);
		var attacker = target(level);
		var dimensions = Entity.class.getDeclaredField("dimensions");
		dimensions.setAccessible(true);
		dimensions.set(attacker, EntityDimensions.fixed(0.6F, 1.8F));
		var target = mock(Player.class);
		var weaponStack = weaponStack();
		var weapon = (IEgoWeapon) weaponStack.getItem();
		var definition = mock(WeaponAttackDefinition.class);
		var hitbox = mock(HitboxInstance.class);
		var template = new AtomicReference<HitboxTemplate>();
		var burst = new AtomicReference<WeaponBurstEffect>();
		var settled = new ArrayList<Float>();
		var colors = List.of(LcDamageType.PHYSICS, LcDamageType.SPIRIT);
		Holder.Reference<DamageType> type = mock();
		var monsterDamage = new DamageType("burst_test", DamageScaling.WHEN_CAUSED_BY_LIVING_NON_PLAYER, 0);
		when(type.value()).thenReturn(monsterDamage);
		when(type.is(DamageTypes.MOB_ATTACK)).thenReturn(true);
		var primary = new DamageSource(type, attacker, attacker, Vec3.ZERO).lobecorp$forHitbox(Vec3.ZERO, false);
		when(level.getDifficulty()).thenReturn(Difficulty.HARD);
		when(level.getGameTime()).thenReturn(1L, 2L);
		when(attacker.getWeaponItem()).thenReturn(weaponStack);
		when(attacker.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(weaponStack);
		when(attacker.position()).thenReturn(Vec3.ZERO);
		when(attacker.getRandom()).thenReturn(mock(RandomSource.class));
		var registry = registry(level);
		for (var color : colors) {
			var key = LcDamageTypes.SKILL.key(color);
			bind(registry, key, monsterDamage, color);
		}
		when(target.isAlive()).thenReturn(true);
		when(target.level()).thenReturn(level);
		target.setBoundingBox(new AABB(0, 0, 0, 1, 1, 1));
		when(weapon.attackDefinition()).thenReturn(definition);
		when(definition.range()).thenReturn(3D);
		when(weapon.canUse(attacker, weaponStack)).thenReturn(true);
		when(weapon.component(IWeaponPattern.class)).thenReturn(Optional.of(pattern));
		when(weapon.plan(same(attacker), anyFloat(), same(weaponStack))).thenAnswer(call ->
				pattern.plan(attacker, call.getArgument(1, Float.class), colors));
		when(target.hurtServer(same(level), any(DamageSource.class), anyFloat())).thenAnswer(call -> {
			var source = call.getArgument(1, DamageSource.class);
			float amount = call.getArgument(2, Float.class);
			float scaled = MultiDamageUtil.skipsDifficultyScaling(source) ? amount
					: monsterDamage.scaling().getScalingFunction().scaleDamage(source, target, amount, Difficulty.HARD);
			settled.add(scaled);
			post(target, source, scaled);
			return true;
		});
		doAnswer(call -> {
			template.get().effect().apply(null);
			return null;
		}).when(hitbox).activate();
		var settings = withSettings().mockMaker(MockMakers.INLINE);
		try (var hitboxes = mockStatic(HitboxManager.class, settings);
		     var effects = mockStatic(SkillVirtualEntities.class, settings);
		     var weapons = mockStatic(EgoWeaponUtil.class, withSettings().mockMaker(MockMakers.INLINE).defaultAnswer(call ->
				     switch (call.getMethod().getName()) {
					     case "modifiedDamage" -> call.getArgument(3);
					     case "accepts" -> true;
					     case "indiscriminate" -> false;
					     case "hurtRecovery" -> Optional.empty();
					     case "beginCombat" -> null;
					     default -> call.callRealMethod();
				     }))) {
			hitboxes.when(() -> HitboxManager.create(any(HitboxTemplate.class), same(level), any(Vec3.class), anyInt()))
					.thenAnswer(call -> {
						template.set(call.getArgument(0, HitboxTemplate.class));
						return hitbox;
					});
			effects.when(() -> SkillVirtualEntities.add(any(WeaponBurstEffect.class))).thenAnswer(call -> {
				burst.set(call.getArgument(0, WeaponBurstEffect.class));
				return burst.get();
			});
			float scaled = monsterDamage.scaling().getScalingFunction().scaleDamage(primary, target, 10, Difficulty.HARD);
			var incoming = new LivingIncomingDamageEvent(target, new DamageContainer(primary, scaled));
			EgoWeaponEventUtil.incoming(incoming);
			assertEquals(expected.getFirst().floatValue(), incoming.getAmount());
			settled.add(incoming.getAmount());
			EgoWeaponEventUtil.resourceChanged(new LivingResourceChangeEvent(target, LcDamageType.SPIRIT, 20, 5, primary));
			post(target, primary, incoming.getAmount());
			var expectedColors = new ArrayList<Float>();
			expectedColors.addAll(List.of(expected.getFirst(), expected.getFirst()));
			assertEquals(expectedColors, settled);
			for (float amount : expected.subList(1, expected.size())) {
				burst.get().tick();
				expectedColors.addAll(List.of(amount, amount));
				assertEquals(expectedColors, settled);
			}
		}
	}

	@Test
	public void managedPrimaryRejectedBeforePostDoesNotReleaseAdditionalColors() {
		var level = mock(ServerLevel.class);
		var target = target(level);

		assertFalse(MultiDamageUtil.dispatch(level, target, source(), MultiDamageUtil.parts(COLORS, 7)));
		verify(target).hurtServer(same(level), any(DamageSource.class), eq(7F));
	}

	@Test
	public void nativeTargetsConsumeIndependentPlansOnlyWhenPostRuns() {
		var level = mock(ServerLevel.class);
		var template = source();
		var blocked = target(level);
		var rejected = target(level);
		var acceptedSource = template.lobecorp$copyDamageSource();
		var rejectedSource = template.lobecorp$copyDamageSource();
		MultiDamageUtil.color(acceptedSource, LcDamageType.SPIRIT);
		MultiDamageUtil.color(rejectedSource, LcDamageType.PHYSICS);
		var acceptedBatch = new MultiDamageUtil.Batch(level, MultiDamageUtil.parts(List.of(LcDamageType.EROSION), 3));
		var rejectedBatch = new MultiDamageUtil.Batch(level, MultiDamageUtil.parts(List.of(LcDamageType.THE_SOUL), 5));
		acceptedSource.lobecorp$setDamageBatch(acceptedBatch, false);
		rejectedSource.lobecorp$setDamageBatch(rejectedBatch, false);
		var colors = new ArrayList<LcDamageType>();
		when(blocked.hurtServer(same(level), any(DamageSource.class), anyFloat())).thenAnswer(call -> {
			var segment = call.getArgument(1, DamageSource.class);
			assertEquals(3F, call.getArgument(2, Float.class).floatValue());
			assertEquals(2, segment.lobecorp$getDamageBatch().shieldDamage(2));
			assertEquals(0, segment.lobecorp$getDamageBatch().shieldDamage(4));
			colors.add(segment.lobecorp$getLcDamageTypes().iterator().next());
			return true;
		});

		assertEquals(0, acceptedBatch.shieldDamage(0));
		post(blocked, acceptedSource, 0);
		post(blocked, acceptedSource, 0);
		assertTrue(MultiDamageUtil.mergeFollowUp(acceptedSource, false));
		assertFalse(MultiDamageUtil.mergeFollowUp(rejectedSource, false));
		assertEquals(List.of(LcDamageType.EROSION), colors);
		assertTrue(template.lobecorp$getLcDamageTypes().isEmpty());
		assertNull(template.lobecorp$getDamageBatch());
		assertEquals(LcDamageType.THE_SOUL, rejectedBatch.takeRemaining().getFirst().color());
		verify(rejected, never()).hurtServer(any(), any(), anyFloat());
	}

	@Test
	public void nativePlayerFollowUpUsesTheAlreadyScaledAmount() {
		var level = mock(ServerLevel.class);
		var attacker = mock(LivingEntity.class);
		var target = mock(Player.class);
		when(level.getDifficulty()).thenReturn(Difficulty.HARD);
		when(target.level()).thenReturn(level);
		when(target.isAlive()).thenReturn(true);
		var type = new DamageType("monster_damage_test", DamageScaling.WHEN_CAUSED_BY_LIVING_NON_PLAYER, 0);
		var primary = new DamageSource(Holder.direct(type), attacker, attacker, Vec3.ZERO)
				.lobecorp$forHitbox(Vec3.ZERO, false);
		var scaling = type.scaling().getScalingFunction();
		float scaled = scaling.scaleDamage(primary, target, 10, Difficulty.HARD);
		assertEquals(15, scaled);
		assertFalse(MultiDamageUtil.skipsDifficultyScaling(primary));
		primary.lobecorp$setDamageBatch(new MultiDamageUtil.Batch(level,
				MultiDamageUtil.parts(List.of(LcDamageType.SPIRIT), scaled), true), false);
		when(target.hurtServer(same(level), any(DamageSource.class), anyFloat())).thenAnswer(call -> {
			var segment = call.getArgument(1, DamageSource.class);
			float damage = call.getArgument(2, Float.class);
			float finalDamage = MultiDamageUtil.skipsDifficultyScaling(segment)
					? damage : scaling.scaleDamage(segment, target, damage, Difficulty.HARD);
			assertEquals(15, finalDamage);
			return true;
		});

		post(target, primary, scaled);
		verify(target).hurtServer(same(level), any(DamageSource.class), eq(15F));
	}

	@Test
	public void burstDispatchesOneAttackSegmentPerTickAndStopsOnWeaponSwitch() {
		var level = mock(ServerLevel.class);
		var owner = target(level);
		var target = target(level);
		var stack = weaponStack();
		var weapon = (IEgoWeapon) stack.getItem();
		var plan = new WeaponAttackPlan(List.of(2F, 3F, 4F, 5F), COLORS);
		when(owner.position()).thenReturn(Vec3.ZERO);
		when(owner.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(stack);
		when(level.getGameTime()).thenReturn(0L, 1L, 2L);

		try (var strikes = mockStatic(EgoWeaponUtil.class, withSettings().mockMaker(MockMakers.INLINE))) {
			var burst = new WeaponBurstEffect(level, owner, target, weapon, plan, stack, InteractionHand.OFF_HAND);
			burst.tick();
			strikes.verifyNoInteractions();
			burst.tick();
			strikes.verify(() -> EgoWeaponUtil.strike(same(owner), same(target), same(weapon), eq(3F), eq(true),
					eq(COLORS), any(ItemStack.class), eq(false)));
			when(owner.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(ItemStack.EMPTY);
			burst.tick();
			assertTrue(burst.isRemoved());
			strikes.verifyNoMoreInteractions();
		}
	}

	@Test
	public void starAndCompensationRetainTheFiringWeaponAfterThePlayerSwitches() {
		var level = mock(ServerLevel.class);
		var player = mock(Player.class);
		var target = target(level);
		var original = weaponStack();
		var originalWeapon = (IEgoWeapon) original.getItem();
		var replacement = weaponStack();
		var kill = mock(IWeaponKillComponent.class);
		when(originalWeapon.components(IWeaponKillComponent.class)).thenReturn(List.of(kill));
		when(player.level()).thenReturn(level);
		when(player.isAlive()).thenReturn(true);
		when(player.getWeaponItem()).thenReturn(replacement);
		target.setBoundingBox(new AABB(0, 0, 0, 1, 1, 1));
		when(level.clip(any())).thenReturn(BlockHitResult.miss(Vec3.ZERO, Direction.UP, BlockPos.ZERO));
		when(level.getEntitiesOfClass(eq(LivingEntity.class), any(), any())).thenAnswer(call -> new ArrayList<>(List.of(target)));
		var registryAccess = mock(RegistryAccess.class);
		Registry<DamageType> registry = mock();
		Holder.Reference<DamageType> starType = mock();
		Holder.Reference<DamageType> compensationType = mock();
		when(starType.value()).thenReturn(new DamageType("star_test", 0));
		when(compensationType.value()).thenReturn(new DamageType("compensation_test", 0));
		when(level.registryAccess()).thenReturn(registryAccess);
		when(registryAccess.lookupOrThrow(Registries.DAMAGE_TYPE)).thenReturn(registry);
		when(registry.getOrThrow(LcDamageTypes.WEAPON_STAR.key(LcDamageType.THE_SOUL))).thenReturn(starType);
		when(registry.getOrThrow(LcDamageTypes.SOUL_COMPENSATION)).thenReturn(compensationType);
		when(compensationType.is(LcDamageTypes.SOUL_COMPENSATION)).thenReturn(true);
		var hit = new AtomicReference<DamageSource>();
		when(target.hurtServer(same(level), any(DamageSource.class), anyFloat())).thenAnswer(call -> {
			hit.set(call.getArgument(1, DamageSource.class));
			return true;
		});
		var settings = withSettings().mockMaker(MockMakers.INLINE);
		try (var virtuals = mockStatic(SkillVirtualEntities.class, settings);
		     var combat = mockStatic(CombatUtil.class, settings)) {
			combat.when(() -> CombatUtil.canTarget(player, target, false)).thenReturn(true);
			var star = MagicStarVirtualEntity.fireLoveAndHate(level, player, Vec3.ZERO, new Vec3(1, 0, 0),
					7, LcDamageType.THE_SOUL, original);
			var state = VirtualEntityStatePayload.State.of(star, true);
			var mirror = new MagicStarVirtualEntity(star.type(), level);
			var buffer = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(state.additionalState()), registryAccess);
			try {
				mirror.readAdditionalState(buffer);
				assertTrue(mirror.isWeaponStar());
				assertEquals(0.5F, mirror.visualScale());
			} finally {
				buffer.release();
			}
			original.setCount(0);
			star.tick();
			var parent = hit.get();
			assertSame(originalWeapon, parent.lobecorp$getWeaponAttribution().getItem());
			EgoWeaponEffectUtil.killed(player, target, parent);
			LcDamageUtil.applySoulCompensation(level, target, parent, 5);
			var child = hit.get();
			assertTrue(child.is(LcDamageTypes.SOUL_COMPENSATION));
			assertSame(originalWeapon, child.lobecorp$getWeaponAttribution().getItem());
			assertNull(child.lobecorp$getEquipmentAttack());
			EgoWeaponEffectUtil.killed(player, target, child);
			verify(kill, times(2)).killed(player, target);
		}
	}

	@Test
	public void registeredFactoryKeepsRegistryColorsAndHolderIdentityAcrossSegments() {
		var level = mock(ServerLevel.class);
		var target = target(level);
		var owner = target(level);
		var direct = mock(Entity.class);
		var registry = registry(level);
		var firstKey = LcDamageTypes.WEAPON_STAR.key(LcDamageType.PHYSICS);
		var secondKey = LcDamageTypes.WEAPON_STAR.key(LcDamageType.SPIRIT);
		var first = bind(registry, firstKey, new DamageType("magic", 0), LcDamageType.THE_SOUL);
		var second = bind(registry, secondKey, new DamageType("magic", 0), LcDamageType.EROSION);
		var hits = new ArrayList<DamageSource>();
		var contact = new Vec3(1, 2, 3);
		when(target.hurtServer(same(level), any(DamageSource.class), anyFloat())).thenAnswer(call -> {
			var source = call.getArgument(1, DamageSource.class);
			hits.add(source);
			assertSame(owner, source.getEntity());
			assertSame(direct, source.getDirectEntity());
			assertEquals(contact, source.sourcePositionRaw());
			assertTrue(source.lobecorp$getHitboxMelee());
			post(target, source, 4);
			return true;
		});

		assertTrue(MultiDamageUtil.dispatchRegistered(level, target,
				color -> LcDamageTypes.source(level, LcDamageTypes.WEAPON_STAR.key(color), direct, owner)
						.lobecorp$forHitbox(contact, true),
				MultiDamageUtil.parts(List.of(LcDamageType.PHYSICS, LcDamageType.SPIRIT), 4), false));
		assertEquals(List.of(first, second), hits.stream().map(DamageSource::typeHolder).toList());
		assertEquals(List.of(LcDamageType.THE_SOUL, LcDamageType.EROSION), hits.stream().map(LcDamageType::resolveExplicit).toList());
		assertTrue(hits.getLast().is(DamageTypeTags.BYPASSES_COOLDOWN));
	}

	@Test
	public void externalContinuousSpecKeepsItsKeyAndUsesLegacyExplicitColors() {
		var level = mock(ServerLevel.class);
		var target = target(level);
		target.setBoundingBox(new AABB(0, 0, 0, 1, 1, 1));
		var owner = target(level);
		var registry = registry(level);
		var externalKey = ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath("example", "legacy"));
		var external = bind(registry, externalKey, new DamageType("generic", 0), LcDamageType.PHYSICS);
		var colors = new ArrayList<LcDamageType>();
		when(target.hurtServer(same(level), any(DamageSource.class), anyFloat())).thenAnswer(call -> {
			var source = call.getArgument(1, DamageSource.class);
			assertSame(external, source.typeHolder());
			assertSame(owner, source.getEntity());
			assertTrue(ContinuousDamageUtil.isContinuous(source));
			colors.add(LcDamageType.resolveExplicit(source));
			post(target, source, 3);
			return true;
		});
		var legacy = new DamageSourceSpec(externalKey, List.of(LcDamageType.EROSION, LcDamageType.SPIRIT, LcDamageType.EROSION),
				Optional.empty(), false);
		assertTrue(ContinuousDamageUtil.dispatchDamage(level, target, legacy, owner, 3));
		assertEquals(List.of(LcDamageType.EROSION, LcDamageType.SPIRIT), colors);
		colors.clear();
		assertTrue(ContinuousDamageUtil.dispatchDamage(level, target,
				new DamageSourceSpec(externalKey, List.of(), Optional.empty(), false), owner, 3));
		assertEquals(1, colors.size());
		assertNull(colors.getFirst());
	}

	@Test
	public void workRetaliationKeepsSpecimenScalingAndUnownedAttribution() {
		var level = mock(ServerLevel.class);
		var worker = mock(ServerPlayer.class);
		var specimen = target(level);
		when(level.getDifficulty()).thenReturn(Difficulty.HARD);
		when(worker.level()).thenReturn(level);
		when(worker.isAlive()).thenReturn(true);
		worker.setBoundingBox(new AABB(0, 0, 0, 1, 1, 1));
		var registry = registry(level);
		var owned = bind(registry, LcDamageTypes.WORK_RETALIATION.key(LcDamageType.PHYSICS),
				new DamageType("mob", 0.1F), LcDamageType.PHYSICS);
		var unowned = bind(registry, LcDamageTypes.UNOWNED_WORK_RETALIATION.key(LcDamageType.PHYSICS),
				new DamageType("generic", 0), LcDamageType.PHYSICS);
		var results = new ArrayList<Float>();
		when(worker.hurtServer(same(level), any(DamageSource.class), anyFloat())).thenAnswer(call -> {
			var source = call.getArgument(1, DamageSource.class);
			var isOwned = results.isEmpty();
			assertSame(isOwned ? owned : unowned, source.typeHolder());
			assertSame(isOwned ? specimen : null, source.getEntity());
			assertFalse(source.is(DamageTypeTags.BYPASSES_ARMOR));
			results.add(source.type().scaling().getScalingFunction()
					.scaleDamage(source, worker, call.getArgument(2, Float.class), Difficulty.HARD));
			return true;
		});
		var damage = Map.of(LcDamageType.PHYSICS, 10F);
		MultiDamageUtil.dispatchRegistered(level, worker,
				color -> LcDamageTypes.source(level, LcDamageTypes.WORK_RETALIATION.key(color), specimen, specimen), MultiDamageUtil.parts(damage), false);
		MultiDamageUtil.dispatchRegistered(level, worker,
				color -> LcDamageTypes.source(level, LcDamageTypes.UNOWNED_WORK_RETALIATION.key(color), null, null), MultiDamageUtil.parts(damage), false);
		assertEquals(List.of(15F, 10F), results);
	}

	@Test
	public void filtersAmountTableAndExpandsLegacyChannelsInFirstOccurrenceOrder() {
		var table = Map.of(LcDamageType.THE_SOUL, 4F, LcDamageType.EROSION, 3F,
				LcDamageType.SPIRIT, Float.POSITIVE_INFINITY, LcDamageType.PHYSICS, 1F);
		assertEquals(List.of(LcDamageType.PHYSICS, LcDamageType.EROSION, LcDamageType.THE_SOUL),
				MultiDamageUtil.parts(table).stream().map(MultiDamageUtil.Part::color).toList());
		assertTrue(MultiDamageUtil.parts(Map.of(LcDamageType.PHYSICS, 0F,
				LcDamageType.SPIRIT, Float.NaN, LcDamageType.EROSION, -1F)).isEmpty());
		var noColors = new DamageSourceSpec(DamageTypes.GENERIC, List.of(), Optional.empty(), false);
		var one = MultiDamageUtil.parts(noColors.channels(), 6);
		assertEquals(1, one.size());
		assertNull(one.getFirst().color());
		var legacy = new DamageSourceSpec(DamageTypes.GENERIC,
				List.of(LcDamageType.EROSION, LcDamageType.SPIRIT, LcDamageType.EROSION), Optional.empty(), false);
		assertEquals(List.of(LcDamageType.EROSION, LcDamageType.SPIRIT),
				MultiDamageUtil.parts(legacy.channels(), 6).stream().map(MultiDamageUtil.Part::color).toList());
	}

	@Test
	public void starColorUsesOneRollAndRemainsFrozenAfterTheNextSelection() {
		var random = mock(RandomSource.class);
		when(random.nextInt(4)).thenReturn(1, 2);
		var lottery = new WeaponDamageTypes(COLORS, WeaponDamageTypes.Selection.RANDOM);
		var frozen = LoveAndHateAttack.resolveStarColor(lottery, random);
		verify(random).nextInt(4);
		assertEquals(LcDamageType.EROSION, LoveAndHateAttack.resolveStarColor(lottery, random));
		assertEquals(LcDamageType.THE_SOUL, LoveAndHateAttack.resolveStarColor(
				new WeaponDamageTypes(COLORS, WeaponDamageTypes.Selection.SIMULTANEOUS), random));
		assertEquals(LcDamageType.PHYSICS, LoveAndHateAttack.resolveStarColor(
				new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED), random));
		assertEquals(LcDamageType.SPIRIT, frozen);
	}

	@Test
	public void clientUnitsRejectOutOfBoundsAndNormalizeOrdinaryActions() {
		var characters = new DamageActionType(true, true);
		assertEquals(256, ContinuousDamageUtil.clientUnits(characters, 256));
		assertEquals(0, ContinuousDamageUtil.clientUnits(characters, 257));
		assertEquals(0, ContinuousDamageUtil.clientUnits(characters, 0));
		assertEquals(0, ContinuousDamageUtil.clientUnits(characters, -1));
		assertEquals(0, ContinuousDamageUtil.clientUnits(characters, Integer.MAX_VALUE));
		assertEquals(1, ContinuousDamageUtil.clientUnits(new DamageActionType(true, false), 257));
		assertEquals(0, ContinuousDamageUtil.clientUnits(new DamageActionType(false, false), 1));
	}

	private static LivingEntity target(ServerLevel level) {
		var target = mock(LivingEntity.class);
		when(target.level()).thenReturn(level);
		when(target.isAlive()).thenReturn(true);
		return target;
	}

	private static Registry<DamageType> registry(ServerLevel level) {
		var access = mock(RegistryAccess.class);
		Registry<DamageType> registry = mock();
		when(level.registryAccess()).thenReturn(access);
		when(access.lookupOrThrow(Registries.DAMAGE_TYPE)).thenReturn(registry);
		return registry;
	}

	private static Holder.Reference<DamageType> bind(Registry<DamageType> registry, ResourceKey<DamageType> key,
	                                                DamageType type, LcDamageType color) {
		Holder.Reference<DamageType> holder = mock();
		when(holder.value()).thenReturn(type);
		when(holder.is(key)).thenReturn(true);
		when(holder.is(color.getTag())).thenReturn(true);
		when(registry.getOrThrow(key)).thenReturn(holder);
		return holder;
	}

	private static DamageSource source() {
		var template = new DamageSource(Holder.direct(new DamageType("multi_damage_test", 0)));
		var source = template.lobecorp$forHitbox(Vec3.ZERO, true);
		assertFalse(source.is(DamageTypeTags.BYPASSES_COOLDOWN));
		return source;
	}

	private static void post(LivingEntity target, DamageSource source, float amount) {
		LivingEntityEvents.settleDamagePost(new LivingDamageEvent.Post(target, new DamageContainer(source, amount)));
	}

	private static ItemStack weaponStack() {
		var item = mock(Item.class, withSettings().extraInterfaces(IEgoWeapon.class));
		return new ItemStack(Holder.direct(item, DataComponentMap.EMPTY));
	}
}
