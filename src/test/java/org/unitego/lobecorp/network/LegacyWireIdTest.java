package org.unitego.lobecorp.network;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.animation.player.LcAnimationTermination;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.virtue.VirtueRating;
import org.unitego.lobecorp.network.tc.ConductorEntityDataSyncPayload;
import org.unitego.lobecorp.network.tc.HitboxCreatePayload;
import org.unitego.lobecorp.network.tc.animation.LcAnimationRemovePayload;
import org.unitego.lobecorp.network.tc.damage.DamageParticlePayload;
import org.unitego.lobecorp.util.serialization.EnumStreamCodecUtil.Mapping;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatredBeamAnimation.Phase;
import org.unitego.lobecorp.world.entity.ordeal.indigo.SweeperVariant;
import org.unitego.lobecorp.world.entity.projectile.MagicStarProjectile.StarSize;
import org.unitego.lobecorp.world.entity.projectile.MagicStarProjectile.StarVariant;
import org.unitego.lobecorp.world.hitbox.HitboxPurpose;
import org.unitego.lobecorp.world.hitbox.geometry.SphereSize;

import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class LegacyWireIdTest {
	@Test
	public void particleChannelsKeepLegacyBytesAndRejectInvalidIds() {
		var prefix = "13 6d696e6563726166743a6f766572776f726c64 00112233445566778899aabbccddeeff "
				+ "00 11 6d696e6563726166743a67656e65726963 "
				+ "0000000000000000 0000000000000000 0000000000000000 3f800000 41a00000 01 ";
		var legacyChannels = List.of("ffffffff0f", "00", "01", "02", "03");
		for (int index = 0; index < legacyChannels.size(); index++) {
			int channel = index - 1;
			assertFixture(prefix + legacyChannels.get(index) + " 00", DamageParticlePayload.STREAM_CODEC,
					payload -> assertEquals(channel, payload.damageChannel()));
		}
		for (var invalid : List.of("04", "feffffff0f")) {
			var bytes = HexFormat.of().parseHex((prefix + invalid + " 00").replace(" ", ""));
			var input = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(bytes), RegistryAccess.EMPTY);
			try {
				assertThrows(DecoderException.class, () -> DamageParticlePayload.STREAM_CODEC.decode(input));
			} finally {
				input.release();
			}
		}
	}

	@Test
	public void protocol64PayloadFixturesDecodeAndEncodeByteForByte() {
		var uuid = UUID.fromString("00112233-4455-6677-8899-aabbccddeeff");
		assertFixture("ac02 00112233445566778899aabbccddeeff 02", ConductorEntityDataSyncPayload.STREAM_CODEC, payload -> {
			assertEquals(300, payload.entityId());
			assertEquals(uuid, payload.entityUuid());
			assertEquals(ConductorEntityDataSyncPayload.ChangeType.REMOVE_UNIT, payload.changeType());
		});
		assertFixture("00112233445566778899aabbccddeeff 04", LcAnimationRemovePayload.STREAM_CODEC, payload -> {
			assertEquals(uuid, payload.instanceId());
			assertEquals(LcAnimationTermination.UNTRACKED, payload.reason());
		});
		assertFixture("13 6d696e6563726166743a6f766572776f726c64 07 00 3ff0000000000000 "
						+ "0000000000000000 0000000000000000 0000000000000000 "
						+ "0000000000000000 0000000000000000 0000000000000000 02 01 05 00",
				HitboxCreatePayload.STREAM_CODEC, payload -> {
					assertEquals(Level.OVERWORLD, payload.dimension());
					assertEquals(7, payload.snapshot().id());
					assertEquals(new SphereSize(1.0), payload.snapshot().size());
					assertEquals(HitboxPurpose.MELEE, payload.snapshot().purpose());
					assertEquals(5, payload.snapshot().remainingTicks());
				});
	}

	@Test
	public void sharedProtocolTablesUseTheLegacyNumericOrder() {
		assertIds(LcWireEnums.HAND, "MAIN_HAND OFF_HAND");
		assertIds(LcWireEnums.ARM, "LEFT RIGHT");
		assertIds(LcWireEnums.ITEM_DISPLAY, "NONE THIRD_PERSON_LEFT_HAND THIRD_PERSON_RIGHT_HAND FIRST_PERSON_LEFT_HAND FIRST_PERSON_RIGHT_HAND HEAD GUI GROUND FIXED ON_SHELF");
		assertIds(LcWireEnums.CONDUCTOR_ACTION, "SNAPSHOT CREATE_TEAM ASSIGN RELEASE SET_MODE MOVE ATTACK HOSTILITY FORCE_LOAD CAST SET_COLOR SET_ATTACK_MODE STOP ATTACK_POINT SET_COMBAT_BEHAVIOR AIM END_MANUAL_CONTROL");
		assertIds(LcWireEnums.TARGET_SELECTION, "NONE ENTITY POSITION");
		assertIds(LcWireEnums.CONDUCTOR_CHANGE, "FULL UNIT REMOVE_UNIT ABILITIES");
		assertIds(LcWireEnums.CONDUCTOR_FIELD, "TEAM BEHAVIOR ACTIVITY ATTACK ORDER TARGET DESTINATION ORIGIN COMMANDED_SKILL MOVE_RESULT MOVEMENT_SPEED");
		assertIds(LcWireEnums.BEHAVIOR_STATE, "PATROL IDLE GUARD STANDBY");
		assertIds(LcWireEnums.COMBAT_BEHAVIOR, "ACTIVE PASSIVE NEUTRAL");
		assertIds(LcWireEnums.FORMATION, "SCATTERED FORMATION UNIFORM");
		assertIds(LcWireEnums.ATTACK_STATE, "AUTO MANUAL");
		assertIds(LcWireEnums.ORDER, "NONE MOVE ATTACK ATTACK_POINT RETURN CLEANUP REASSEMBLE");
		assertIds(LcWireEnums.MOVE_RESULT, "NONE ARRIVED UNREACHABLE CANCELED");
		assertIds(LcWireEnums.ITEM_OPERATION, "ATTACK USE");
		assertIds(LcWireEnums.ITEM_PHASE, "PRESS SHORT_PRESS LONG_PRESS REPEAT RELEASE CANCEL KEEP_ALIVE");
		assertIds(LcWireEnums.ITEM_RESULT, "RECEIVED ACCEPTED WAITING REJECTED INVALIDATED");
		assertIds(LcWireEnums.WORK, "INSTINCT INSIGHT ATTACHMENT REPRESSION");
		assertIds(LcWireEnums.WORK_PHASE, "QUEUED ACTIVE COMPLETED LEFT CANCELLED DIED SHIFT_ENDED");
		assertIds(LcWireEnums.STATION, "TERMINAL CONTROL_CONSOLE RESEARCH_BENCH SPECIAL_ARCHIVE");
		assertIds(LcWireEnums.STATION_TAB, "OVERVIEW EXTRACTION");
		assertIds(LcWireEnums.RIFT_PHASE, "OPEN CANCEL TRANSFER");
		assertIds(LcWireEnums.HITBOX_PURPOSE, "DAMAGE DETECTION MELEE");
		assertIds(LcWireEnums.HITBOX_SHAPE, "SPHERE CYLINDER BOX SECTOR_CYLINDER CONE ELLIPSOID RING_CYLINDER BOX_RING_CYLINDER");
		assertIds(LcWireEnums.SKILL_CALLBACK, "WINDUP_START ACTIVATE END RECOVERY_END CANCEL ENTER_RECOVERY SNAPSHOT");
		assertIds(LcWireEnums.SKILL_STATE, "WINDUP ACTIVE RECOVERY");
		assertIds(LcWireEnums.VIRTUAL_HOST, "LEVEL CHUNK BLOCK ENTITY PARENT");
		assertIds(LcWireEnums.ANCHOR, "WORLD ENTITY ANIMATION");
		assertIds(LcWireEnums.TERMINATION, "NONE FINISHED STOPPED UNAVAILABLE UNTRACKED WORLD_CLEAR");
		assertIds(LcWireEnums.ROOT_AXIS, "X Y Z");
		assertIds(LcWireEnums.ANIMATION_CHANNEL, "TRANSLATION ROTATION SCALE");
		assertIds(LcWireEnums.TRANSITION, "OVERLAP SEQUENTIAL");
		assertIds(LcWireEnums.ROTATION, "NORMAL SHORTEST_PATH");
		assertIds(LcWireEnums.BLEND, "ADDITIVE OVERRIDE MASK");
	}

	@Test
	public void legacyNbtIntegersKeepTheirValuesAndFallbacks() {
		var tag = new CompoundTag();
		var colors = List.of(LcDamageType.PHYSICS, LcDamageType.SPIRIT, LcDamageType.EROSION, LcDamageType.THE_SOUL);
		var sizes = List.of(StarSize.TINY, StarSize.SMALL, StarSize.MEDIUM, StarSize.LARGE);
		var stars = List.of(StarVariant.A, StarVariant.B, StarVariant.C, StarVariant.D);
		var sweepers = List.of(SweeperVariant.A, SweeperVariant.B, SweeperVariant.C, SweeperVariant.D);
		for (int id = 0; id < 4; id++) {
			tag.putInt("channel", id);
			tag.putInt("StarSize", id);
			tag.putInt("StarVariant", id);
			tag.putInt("Variant", id);
			assertEquals(colors.get(id), LcDamageType.byClampedLegacyId(tag.getIntOr("channel", -1)));
			assertEquals(sizes.get(id), StarSize.byId(tag.getIntOr("StarSize", -1)));
			assertEquals(stars.get(id), StarVariant.byId(tag.getIntOr("StarVariant", -1)));
			assertEquals(sweepers.get(id), SweeperVariant.byStoredId(tag.getIntOr("Variant", -1)));
			assertEquals(id, colors.get(id).wireId());
			assertEquals(1 << id, colors.get(id).filterMask());
			assertEquals(id, sizes.get(id).wireId());
			assertEquals(id, stars.get(id).wireId());
			assertEquals(id, sweepers.get(id).wireId());
		}

		assertNull(LcDamageType.byWireId(-1));
		assertNull(LcDamageType.byWireId(4));
		assertEquals(LcDamageType.PHYSICS, LcDamageType.byClampedLegacyId(-1));
		assertEquals(LcDamageType.THE_SOUL, LcDamageType.byClampedLegacyId(5));
		assertEquals(StarSize.TINY, StarSize.byId(-1));
		assertEquals(StarSize.LARGE, StarSize.byId(5));
		assertEquals(StarVariant.A, StarVariant.byId(-1));
		assertEquals(StarVariant.D, StarVariant.byId(5));
		assertEquals(SweeperVariant.D, SweeperVariant.byStoredId(-1));
		assertEquals(SweeperVariant.B, SweeperVariant.byStoredId(5));
		assertEquals(List.of(0, 1, 2), List.of(Phase.CHARGE.wireId(), Phase.OUTPUT.wireId(), Phase.RECOVERY.wireId()));
		var ratings = List.of(VirtueRating.I, VirtueRating.II, VirtueRating.III, VirtueRating.IV, VirtueRating.V, VirtueRating.EX);
		for (int id = 1; id <= 6; id++) {
			assertEquals(ratings.get(id - 1), VirtueRating.byWireId(id));
			assertEquals(id, ratings.get(id - 1).wireId());
		}
	}

	private static <T extends Enum<T>> void assertIds(Mapping<T> mapping, String order) {
		var names = order.split(" ");
		for (int id = 0; id < names.length; id++) {
			var value = mapping.requireId(id);
			assertEquals(names[id], value.name());
			assertEquals(id, mapping.id(value));
		}
		assertThrows(DecoderException.class, () -> mapping.requireId(-1));
		assertThrows(DecoderException.class, () -> mapping.requireId(names.length));
	}

	private static <T> void assertFixture(String hex, StreamCodec<RegistryFriendlyByteBuf, T> codec, Consumer<T> check) {
		byte[] expected = HexFormat.of().parseHex(hex.replace(" ", ""));
		var input = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(expected), RegistryAccess.EMPTY);
		var output = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		try {
			T value = codec.decode(input);
			assertEquals(0, input.readableBytes());
			check.accept(value);
			codec.encode(output, value);
			var actual = new byte[output.readableBytes()];
			output.readBytes(actual);
			assertArrayEquals(expected, actual);
		} finally {
			input.release();
			output.release();
		}
	}
}
