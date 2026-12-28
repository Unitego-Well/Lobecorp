package org.unitego.lobecorp.world.entity.damage;

import net.neoforged.neoforge.common.NeoForge;
import org.unitego.seedoflight.api.combat.CombatAttachments.Balances;
import com.google.gson.JsonParser;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.seedoflight.SeedOfLight;
import org.unitego.lobecorp.network.tc.damage.DamageParticlePayload;
import org.unitego.lobecorp.particle.damage.DamageParticles;
import net.minecraft.nbt.CompoundTag;
import org.unitego.seedoflight.api.combat.CombatAttachments;
import org.unitego.seedoflight.api.combat.CombatShields;
import org.unitego.seedoflight.api.containment.WorkRisk.Channel;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.registry.world.tag.LcDamageTypeTags;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.util.entity.damage.LcShieldUtil;
import org.unitego.lobecorp.util.item.EgoCurioUtil;
import org.unitego.lobecorp.util.item.equipment.EgoArmorSuitUtil;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

public class SingleColorDamageTest {
	@Test
	public void thirdPartyColorsShareOnePriorityWithoutChangingRawTags() {
		var source = source();
		for (var color : LcDamageType.values()) {
			source.lobecorp$addLcDamageType(color);
		}

		assertEquals(Set.of(LcDamageType.THE_SOUL), source.lobecorp$getLcDamageTypes());
		assertTrue(source.lobecorp$getAllTags().contains(LcDamageType.EROSION.getTag()));
		assertEquals(LcDamageType.THE_SOUL, LcDamageContext.create(source).color());
		source.lobecorp$removeLcDamageType(LcDamageType.THE_SOUL);
		assertEquals(LcDamageType.EROSION, LcDamageType.resolveExplicit(source));
		source.lobecorp$removeLcDamageType(LcDamageType.EROSION);
		assertEquals(LcDamageType.SPIRIT, LcDamageType.resolveExplicit(source));
		source.lobecorp$removeLcDamageType(LcDamageType.SPIRIT);
		assertEquals(LcDamageType.PHYSICS, LcDamageType.resolveExplicit(source));
	}

	@Test
	public void implicitRedIsDistinctFromUntypedAndExplicitRed() {
		var source = source();
		assertNull(LcDamageType.resolveExplicit(source));
		assertEquals(LcDamageType.PHYSICS, LcDamageType.resolve(source));
		assertTrue(LcDamageContext.create(source).implicitPhysics());
		source.lobecorp$add(DamageTypeTags.BYPASSES_ARMOR);
		assertNull(LcDamageType.resolve(source));
		assertNull(LcDamageContext.create(source));
		source.lobecorp$add(Tags.DamageTypes.IS_PHYSICAL);
		assertTrue(LcDamageContext.create(source).implicitPhysics());
		source.lobecorp$addLcDamageType(LcDamageType.PHYSICS);
		assertFalse(LcDamageContext.create(source).implicitPhysics());
		assertFalse(source.is(DamageTypeTags.BYPASSES_ARMOR));
	}

	@Test
	public void blackBypassesArmorAndStillBlocksWhileWhiteAndBlueDoNot() {
		var target = mock(LivingEntity.class);
		var source = source();
		source.lobecorp$addLcDamageType(LcDamageType.SPIRIT);
		source.lobecorp$addLcDamageType(LcDamageType.EROSION);
		assertTrue(source.is(DamageTypeTags.BYPASSES_ARMOR));
		assertFalse(source.is(DamageTypeTags.BYPASSES_RESISTANCE));
		assertTrue(block(target, source));
		source.lobecorp$removeLcDamageType(LcDamageType.EROSION);
		assertTrue(source.is(DamageTypeTags.BYPASSES_ARMOR));
		assertFalse(block(target, source));
		source.lobecorp$addLcDamageType(LcDamageType.THE_SOUL);
		assertTrue(source.is(DamageTypeTags.BYPASSES_ARMOR));
		assertFalse(block(target, source));
	}

	@Test
	public void registeredGenericReplacementsKeepShieldBypassWithoutRedArmorBypass() throws IOException {
		var target = mock(LivingEntity.class);
		var shieldBypass = generatedTag("bypasses_shield");
		var armorBypass = generatedTag("bypasses_armor");
		assertTrue(shieldBypass.contains(LcDamageTypes.CONTINUOUS_DAMAGE.identifier().toString()));
		assertFalse(armorBypass.contains(LcDamageTypes.CONTINUOUS_DAMAGE.identifier().toString()));

		for (var color : LcDamageType.values()) {
			var oldSource = taggedSource(DamageTypes.GENERIC, color);
			oldSource.lobecorp$add(DamageTypeTags.BYPASSES_SHIELD);
			for (var family : List.of(LcDamageTypes.CONTINUOUS, LcDamageTypes.UNOWNED_WORK_RETALIATION)) {
				var key = family.key(color);
				var id = key.identifier().toString();
				var registered = taggedSource(key, color);
				if (shieldBypass.contains(id)) {
					registered.lobecorp$add(DamageTypeTags.BYPASSES_SHIELD);
				}
				if (armorBypass.contains(id)) {
					registered.lobecorp$add(DamageTypeTags.BYPASSES_ARMOR);
				}

				assertTrue(registered.is(DamageTypeTags.BYPASSES_SHIELD), id);
				assertEquals(block(target, oldSource), block(target, registered), id);
				assertEquals(color != LcDamageType.PHYSICS, registered.is(DamageTypeTags.BYPASSES_ARMOR), id);
				if (color == LcDamageType.PHYSICS) {
					assertFalse(armorBypass.contains(id), id);
				}
			}
		}
	}

	private static DamageSource taggedSource(ResourceKey<DamageType> key, LcDamageType color) {
		var holder = mock(Holder.Reference.class);
		when(holder.value()).thenReturn(new DamageType("single_color_test", 0));
		when(holder.is(key)).thenReturn(true);
		@SuppressWarnings("unchecked")
		Holder<DamageType> typedHolder = holder;
		var source = new DamageSource(typedHolder);
		source.lobecorp$addLcDamageType(color);
		return source;
	}

	private static Set<String> generatedTag(String tag) throws IOException {
		var path = "/data/minecraft/tags/damage_type/" + tag + ".json";
		var values = new HashSet<String>();
		var stream = Objects.requireNonNull(SeedOfLight.class.getResourceAsStream(path), path);
		try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
			for (var value : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("values")) {
				values.add(value.getAsString());
			}
		}
		return values;
	}

	@Test
	public void untypedShieldSpendsTheFinalPreAmount() {
		var target = mock(LivingEntity.class);
		when(target.level()).thenReturn(mock(ServerLevel.class));
		when(target.hasEffect(LcShieldUtil.effect(LcDamageType.PHYSICS))).thenReturn(true);
		var initial = new CompoundTag();
		CombatShields.write(initial, Channel.PHYSICS, 10, 10);
		when(target.hasData(CombatAttachments.SHIELDS)).thenReturn(true);
		when(target.getExistingDataOrNull(CombatAttachments.SHIELDS)).thenReturn(initial);
		when(target.getData(CombatAttachments.SHIELDS)).thenReturn(initial);
		var source = source();
		source.lobecorp$add(DamageTypeTags.BYPASSES_ARMOR);
		var container = new DamageContainer(source, 15);
		var lateListenerEvent = new LivingDamageEvent.Pre(target, container);
		lateListenerEvent.setNewDamage(3);
		assertEquals(3, LcDamageUtil.afterDamagePre(target, container, 3));
		NeoForge.EVENT_BUS.post(lateListenerEvent);

		assertEquals(0, LcDamageUtil.afterDamagePre(target, container, lateListenerEvent.getNewDamage()));
		assertEquals(0, container.getNewDamage());
		var expected = initial.copy();
		CombatShields.write(expected, Channel.PHYSICS, 7, 10);
		verify(target).setData(CombatAttachments.SHIELDS, expected);
		verify(target, times(1)).setData(eq(CombatAttachments.SHIELDS), any(CompoundTag.class));
	}

	@Test
	public void registeredRedWithUntypedShieldPolicyUsesOtherColorPools() {
		var target = mock(LivingEntity.class);
		var level = mock(ServerLevel.class);
		when(target.level()).thenReturn(level);
		when(target.hasEffect(LcShieldUtil.effect(LcDamageType.SPIRIT))).thenReturn(true);
		var initial = new CompoundTag();
		CombatShields.write(initial, Channel.SPIRIT, 10, 10);
		when(target.getExistingDataOrNull(CombatAttachments.SHIELDS)).thenReturn(initial);
		when(target.getData(CombatAttachments.SHIELDS)).thenReturn(initial);
		var source = source();
		source.lobecorp$addLcDamageType(LcDamageType.PHYSICS);
		source.lobecorp$add(LcDamageTypeTags.UNTYPED_SHIELD);
		var container = new DamageContainer(source, 3);
		LcDamageUtil.incoming(new LivingIncomingDamageEvent(target, container));
		var context = LcDamageUtil.context(container);
		assertEquals(LcDamageType.PHYSICS, context.color());
		assertFalse(context.implicitPhysics());
		try (var armor = mockStatic(EgoArmorSuitUtil.class, withSettings().mockMaker(MockMakers.INLINE))) {
			context.prepare(target, source, 0);
		}

		assertEquals(0, LcDamageUtil.afterDamagePre(target, container, 3));
		var expected = initial.copy();
		CombatShields.write(expected, Channel.SPIRIT, 7, 10);
		verify(target).setData(CombatAttachments.SHIELDS, expected);
	}

	@Test
	public void zeroedDamageShowsZeroWithoutConsumptionAndFullRecoveryShowsNothing() {
		var target = mock(LivingEntity.class);
		var source = source();
		var rationality = mock(AttributeInstance.class);
		when(rationality.getValue()).thenReturn(20D);
		when(target.level()).thenReturn(mock(ServerLevel.class));
		when(target.getAttribute(LcAttributes.MAX_RATIONALITY)).thenReturn(rationality);
		when(target.hasData(LcAttachmentTypes.LC_RESOURCES)).thenReturn(true);
		when(target.getData(LcAttachmentTypes.LC_RESOURCES)).thenReturn(new Balances(20, 0, 20, 0));

		try (var curios = mockStatic(EgoCurioUtil.class, withSettings().mockMaker(MockMakers.INLINE));
		     var particles = mockStatic(DamageParticles.class, withSettings().mockMaker(MockMakers.INLINE))) {
			curios.when(() -> EgoCurioUtil.resourceDamage(target, LcDamageType.SPIRIT, 5)).thenReturn(0F);
			curios.when(() -> EgoCurioUtil.resourceDamage(target, LcDamageType.SPIRIT, -5)).thenReturn(-5F);
			var prevented = LcDamageUtil.applySpiritDamage(target, source, 5);
			assertEquals(0, prevented.requested());
			assertFalse(prevented.consumed());
			particles.verify(() -> DamageParticles.send(target, source, 0, DamageParticlePayload.DAMAGE_SPIRIT, LcDamageType.SPIRIT));

			var recovered = LcDamageUtil.applySpiritDamage(target, source, -5);
			assertEquals(-5, recovered.requested());
			assertEquals(0, recovered.change());
			particles.verifyNoMoreInteractions();
		}
	}

	private static boolean block(LivingEntity target, DamageSource source) {
		var container = new DamageContainer(source, 5);
		LcDamageUtil.incoming(new LivingIncomingDamageEvent(target, container));
		var block = new LivingShieldBlockEvent(target, container, 5, !source.is(DamageTypeTags.BYPASSES_SHIELD));
		LcDamageUtil.shieldBlock(block);
		return block.getBlocked();
	}

	@Test
	public void canceledCompensationDoesNotOpenASettlementContext() {
		var target = mock(LivingEntity.class);
		var source = mock(DamageSource.class);
		when(source.is(LcDamageTypes.SOUL_COMPENSATION)).thenReturn(true);
		var container = new DamageContainer(source, 50);
		var incoming = new LivingIncomingDamageEvent(target, container);
		incoming.setCanceled(true);
		LcDamageUtil.incoming(incoming);
		assertNull(LcDamageUtil.context(container));
	}

	@Test
	public void compensationMeasuresActualHealthSetAfterPhaseInterceptionInItsOwnContainer() {
		var target = mock(LivingEntity.class);
		var parentSource = source();
		parentSource.lobecorp$addLcDamageType(LcDamageType.THE_SOUL);
		var parentContainer = new DamageContainer(parentSource, 20);
		LcDamageUtil.incoming(new LivingIncomingDamageEvent(target, parentContainer));
		var parent = LcDamageUtil.context(parentContainer);
		parent.addHealthLoss(30, 20);

		var childSource = mock(DamageSource.class);
		when(childSource.is(LcDamageTypes.SOUL_COMPENSATION)).thenReturn(true);
		var childContainer = new DamageContainer(childSource, 50);
		LcDamageUtil.incoming(new LivingIncomingDamageEvent(target, childContainer));
		var child = LcDamageUtil.context(childContainer);
		assertEquals(50, LcDamageUtil.afterDamagePre(target, childContainer, 50));
		childContainer.setReduction(DamageContainer.Reduction.ABSORPTION, 10);
		assertEquals(0, childContainer.getReduction(DamageContainer.Reduction.ABSORPTION));
		when(target.lobecorp$getDamageContainer()).thenReturn(childContainer);
		when(target.getHealth()).thenReturn(20F, 1F);
		LcDamageUtil.applyHealthDamage(target, -30, arguments -> {
			target.setHealth(1);
			return null;
		});

		assertEquals(10, parent.healthLoss());
		assertEquals(19, child.healthLoss());
	}

	private static DamageSource source() {
		return new DamageSource(Holder.direct(new DamageType("single_color_test", 0)));
	}
}
