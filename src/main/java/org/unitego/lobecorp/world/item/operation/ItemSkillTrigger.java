package org.unitego.lobecorp.world.item.operation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.registry.LcCodecs;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;

import java.util.Optional;

public record ItemSkillTrigger(ItemOperation operation, ItemOperationPhase gesture, ItemOperationBinding timing,
                               Optional<Identifier> from, Optional<EntitySkillRuntime.SkillState> window,
                               int firstTick, int lastTick, Optional<Boolean> airborne, Optional<Boolean> sneaking,
                               float minimumPitch, float maximumPitch, Optional<Identifier> control) {
	public static final Codec<ItemSkillTrigger> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			LcCodecs.enumCodec(ItemOperation.class).fieldOf("operation").forGetter(ItemSkillTrigger::operation),
			LcCodecs.enumCodec(ItemOperationPhase.class).fieldOf("gesture").forGetter(ItemSkillTrigger::gesture),
			ItemOperationBinding.CODEC.fieldOf("timing").forGetter(ItemSkillTrigger::timing),
			Identifier.CODEC.optionalFieldOf("from").forGetter(ItemSkillTrigger::from),
			LcCodecs.enumCodec(EntitySkillRuntime.SkillState.class).optionalFieldOf("window").forGetter(ItemSkillTrigger::window),
			Codec.intRange(0, Integer.MAX_VALUE).fieldOf("first_tick").forGetter(ItemSkillTrigger::firstTick),
			Codec.intRange(0, Integer.MAX_VALUE).fieldOf("last_tick").forGetter(ItemSkillTrigger::lastTick),
			Codec.BOOL.optionalFieldOf("airborne").forGetter(ItemSkillTrigger::airborne),
			Codec.BOOL.optionalFieldOf("sneaking").forGetter(ItemSkillTrigger::sneaking),
			Codec.floatRange(-90, 90).fieldOf("minimum_pitch").forGetter(ItemSkillTrigger::minimumPitch),
			Codec.floatRange(-90, 90).fieldOf("maximum_pitch").forGetter(ItemSkillTrigger::maximumPitch),
			Identifier.CODEC.optionalFieldOf("control").forGetter(ItemSkillTrigger::control)
	).apply(instance, ItemSkillTrigger::new));

	public ItemSkillTrigger {
		if (firstTick < 0 || lastTick < firstTick || !Float.isFinite(minimumPitch)
				|| !Float.isFinite(maximumPitch) || minimumPitch > maximumPitch
				|| gesture == ItemOperationPhase.CANCEL || gesture == ItemOperationPhase.KEEP_ALIVE) {
			throw new IllegalArgumentException("Invalid item skill trigger");
		}
	}

	public boolean matches(Player player, EntitySkillRuntime<?> runtime) {
		return matchesContext(player, runtime) && (runtime == null
				|| window.filter(value -> value != runtime.state()).isEmpty()
				&& runtime.elapsedTicks() >= firstTick && runtime.elapsedTicks() <= lastTick);
	}

	public boolean matchesContext(Player player, EntitySkillRuntime<?> runtime) {
		var input = player.getData(LcAttachmentTypes.ITEM_OPERATIONS);
		if (airborne.filter(value -> value == player.onGround()).isPresent()
				|| sneaking.filter(value -> value != input.shift).isPresent()
				|| input.pitch < minimumPitch || input.pitch > maximumPitch) {
			return false;
		}
		if (from.isPresent() && (runtime == null || !(runtime.skill() instanceof ConfiguredSkill<?> configured)
				|| configured.entry() == null || !from.get().equals(configured.entry().id()))) {
			return false;
		}
		if (runtime == null) {
			return from.isEmpty() && window.isEmpty() && control.isEmpty();
		}
		return from.isPresent() || window.isPresent();
	}
}
