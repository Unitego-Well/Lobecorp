package org.unitego.lobecorp.world.entity;

import com.mojang.datafixers.util.Pair;
import io.netty.buffer.Unpooled;
import net.minecraft.core.Holder;
import net.minecraft.core.IdMap;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.AdditionalAnswers.delegatesTo;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

public class CorpseAppearanceTest {
	@Test
	void standardTrackingDataAndEquipmentRoundTripIndependentlyOfRevivalStorage() {
		var identity = UUID.randomUUID();
		var values = List.<SynchedEntityData.DataValue<?>>of(new SynchedEntityData.DataValue<>(
				17, EntityDataSerializers.BYTE, (byte) 14));
		var pumpkin = Holder.direct(Items.CARVED_PUMPKIN, DataComponentMap.EMPTY);
		var equipment = new ClientboundSetEquipmentPacket(0, List.of(Pair.of(EquipmentSlot.HEAD, new ItemStack(pumpkin))));
		var registries = registriesWithComponents(pumpkin);
		var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
		try {
			new CorpseAppearance(EntityType.ZOMBIE, identity, new ClientboundSetEntityDataPacket(0, values),
					equipment, 1.5F, new byte[]{2, 3}).write(buffer);
			var decoded = CorpseAppearance.read(buffer);
			assertSame(EntityType.ZOMBIE, decoded.type());
			assertEquals(identity, decoded.uuid());
			assertEquals(values, decoded.data().packedItems());
			assertEquals(EquipmentSlot.HEAD, decoded.equipment().getSlots().getFirst().getFirst());
			assertTrue(decoded.equipment().getSlots().getFirst().getSecond().is(Items.CARVED_PUMPKIN));
			assertEquals(1.5F, decoded.scale());
			assertArrayEquals(new byte[]{2, 3}, decoded.spawnData());
			assertFalse(buffer.isReadable());
		} finally {
			buffer.release();
		}
	}

	@SuppressWarnings("unchecked")
	private static RegistryAccess registriesWithComponents(Holder<Item> pumpkin) {
		var builtin = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
		var registries = mock(RegistryAccess.class, delegatesTo(builtin));
		Registry<Item> items = mock(Registry.class, delegatesTo(BuiltInRegistries.ITEM));
		IdMap<Holder<Item>> holders = mock(IdMap.class, delegatesTo(BuiltInRegistries.ITEM.asHolderIdMap()));
		doReturn(pumpkin).when(holders).byIdOrThrow(BuiltInRegistries.ITEM.getId(pumpkin.value()));
		doReturn(holders).when(items).asHolderIdMap();
		doReturn(items).when(registries).lookupOrThrow(Registries.ITEM);
		return registries;
	}
}
