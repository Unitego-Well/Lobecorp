package org.unitego.lobecorp.world.item.equipment.weapon;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.SingletonGeoAnimatable;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.egoequipment.WeaponCatalog;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.entity.skill.SkillControls;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.client.item.weapon.EgoWeaponRenderProvider;
import org.unitego.lobecorp.registry.translation.WeaponHintTranslationKeys;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.util.entity.DangerLevelUtil;
import org.unitego.lobecorp.util.entity.combat.HandAttackAttributeUtil;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.util.entity.skill.WeaponSkillUtil;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.entity.skill.weapon.AimedWeaponSkill;
import org.unitego.lobecorp.world.item.component.*;
import org.unitego.lobecorp.world.item.component.weapon.*;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponAttackPlan;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.NativeCrossbowAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.MeleeAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.RangedAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.SkillAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.WeaponAttackDefinition;
import org.unitego.lobecorp.world.item.operation.IItemOperations;
import org.unitego.lobecorp.world.item.operation.ItemOperation;
import org.unitego.lobecorp.world.item.operation.ItemOperationBinding;
import org.unitego.lobecorp.world.item.operation.ItemOperationHint;
import org.unitego.lobecorp.world.item.operation.ItemOperationPhase;
import org.unitego.lobecorp.world.item.operation.ItemSkillTrigger;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class EgoWeaponItem extends Item implements GeoItem, IItemOperations, IEgoWeapon {
	private static final ItemOperationBinding SHOOT = new ItemOperationBinding(true, 0, 1, 0);
	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private final List<IWeaponComponent> components;
	private WeaponAttackDefinition attackDefinition;
	private Supplier<? extends IEntitySkill<Player>> attackSkill;
	private Supplier<? extends IEntitySkill<Player>> aimSkill;
	private Map<ItemOperation, ItemOperationBinding> triggers = Map.of();
	private Map<Trigger, SkillBinding> triggeredSkills = Map.of();
	private EgoWeaponDefinition definition;

	public EgoWeaponItem(Properties properties, List<IWeaponComponent> components) {
		super(properties.stacksTo(1).fireResistant());
		this.components = List.copyOf(components);
		SingletonGeoAnimatable.registerSyncedAnimatable(this);
	}

	@Override
	public EgoWeaponDefinition equipment() {
		return definition;
	}

	public <T extends IWeaponComponent> Optional<T> component(Class<T> type) {
		return components.stream().filter(type::isInstance).map(type::cast).findFirst();
	}

	public <T extends IWeaponComponent> List<T> components(Class<T> type) {
		return components.stream().filter(type::isInstance).map(type::cast).toList();
	}

	public WeaponAttackDefinition attackDefinition() {
		return attackDefinition;
	}

	public AttackCadenceComponent cadence() {
		return component(AttackCadenceComponent.class).orElseThrow();
	}

	public IEntitySkill<Player> attackSkill() {
		return attackDefinition instanceof SkillAttackDefinition custom ? custom.normal() : attackSkill.get();
	}

	public List<IEntitySkill<Player>> extraSkills() {
		var skills = new ArrayList<IEntitySkill<Player>>();
		triggeredSkills.values().forEach(binding -> skills.add(binding.skill().get()));
		if (attackDefinition instanceof SkillAttackDefinition custom) {
			skills.add(custom.special());
		}
		if (attackDefinition instanceof RangedAttackDefinition ranged && ranged.aiming()) {
			skills.add(aimSkill.get());
		}
		return List.copyOf(skills);
	}

	@Override
	public ItemOperationBinding operation(ItemOperation operation, InteractionHand hand) {
		if (!attackDefinition().allows(hand)) {
			return null;
		}
		var controls = component(IWeaponOperations.class);
		if (controls.isPresent()) {
			return hand == InteractionHand.MAIN_HAND ? controls.get().binding(operation) : null;
		}

		if (aimSkill.get().logic() instanceof AimedWeaponSkill && operation == ItemOperation.ATTACK) {
			return ItemOperationBinding.CLICK;
		}
		if (triggers.containsKey(operation)) {
			return triggers.get(operation);
		}
		if (operation == ItemOperation.USE && (attackDefinition() instanceof SkillAttackDefinition
				|| attackDefinition() instanceof RangedAttackDefinition ranged && ranged.aiming() && ranged.allows(hand))) {
			return ItemOperationBinding.CLICK;
		}
		if (operation != ItemOperation.ATTACK
				|| attackDefinition() instanceof NativeCrossbowAttackDefinition
				|| attackDefinition() instanceof MeleeAttackDefinition) {
			return null;
		}
		if (attackDefinition() instanceof RangedAttackDefinition ranged) {
			return ranged.allows(hand) ? SHOOT : null;
		}
		return hand == InteractionHand.MAIN_HAND
				? attackDefinition() instanceof SkillAttackDefinition ? ItemOperationBinding.COMBO : ItemOperationBinding.CLICK : null;
	}

	@Override
	public boolean repeatsOnHold(ItemOperation operation) {
		if (component(IWeaponOperations.class).isPresent()) {
			return false;
		}
		return operation != ItemOperation.USE || !(attackDefinition instanceof RangedAttackDefinition ranged && ranged.aiming());
	}

	@Override
	public boolean buffersRelease() {
		return component(IWeaponOperations.class).isPresent();
	}

	@Override
	public ItemOperationBinding operation(ItemStack stack, ItemOperation operation, InteractionHand hand) {
		var dynamic = dynamicBinding(stack, operation, hand);
		return dynamic == null ? operation(operation, hand) : dynamic;
	}

	public static ItemOperationBinding dynamicBinding(ItemStack stack, ItemOperation operation, InteractionHand hand) {
		if (hand == InteractionHand.MAIN_HAND) {
			var dynamic = stack.getOrDefault(LcDataComponents.ITEM_SKILLS, ItemSkills.EMPTY).entries()
					.flatMap(entry -> entry.triggers().stream()).filter(trigger -> trigger.operation() == operation)
					.findFirst();
			if (dynamic.isPresent()) {
				return dynamic.get().timing();
			}
		}
		return null;
	}

	@Override
	public List<ItemOperationHint> hints(Player player, InteractionHand hand) {
		if (aimSkill.get().logic() instanceof AimedWeaponSkill) {
			return List.of(
					new ItemOperationHint(ItemOperation.USE, ItemOperationPhase.PRESS,
							Component.translatable(WeaponHintTranslationKeys.AIM), true),
					new ItemOperationHint(ItemOperation.ATTACK, ItemOperationPhase.PRESS,
							Component.translatable(WeaponHintTranslationKeys.SHOOT), true, ItemOperation.USE, null));
		}

		return IItemOperations.super.hints(player, hand).stream().map(this::describeHint).toList();
	}

	private ItemOperationHint describeHint(ItemOperationHint hint) {
		var binding = triggeredSkills.get(new Trigger(hint.operation(), hint.phase()));
		if (binding != null) {
			return new ItemOperationHint(hint.operation(), hint.phase(), hint.label(), hint.available(), null, binding.skill().get());
		}

		if (attackDefinition instanceof SkillAttackDefinition custom) {
			boolean attack = hint.operation() == ItemOperation.ATTACK;
			var skill = attack ? custom.normal() : custom.special();
			var label = Component.translatable(attack ? WeaponHintTranslationKeys.PRIMARY : WeaponHintTranslationKeys.SECONDARY);
			return new ItemOperationHint(hint.operation(), hint.phase(), label, hint.available(), null, skill);
		}

		if (hint.operation() == ItemOperation.USE && attackDefinition instanceof RangedAttackDefinition ranged && ranged.aiming()) {
			return new ItemOperationHint(hint.operation(), hint.phase(), Component.translatable(WeaponHintTranslationKeys.AIM), hint.available());
		}

		return hint;
	}

	@Override
	public boolean onOperation(Player player, InteractionHand hand,
	                           ItemOperation operation, ItemOperationPhase phase, long heldTicks) {
		if (phase != ItemOperationPhase.CANCEL && !ItemHands.canUse(player, hand)) {
			return false;
		}

		if (aimSkill.get().logic() instanceof AimedWeaponSkill aim) {
			if (!aim.acceptsInput(player, hand)) {
				return true;
			}
			if (operation == ItemOperation.ATTACK) {
				return phase != ItemOperationPhase.PRESS || WeaponSkillUtil.controlEntry(player, this, hand, ItemSkills.AIM, aim.fireControl());
			}
			if (operation == ItemOperation.USE && (phase == ItemOperationPhase.RELEASE || phase == ItemOperationPhase.CANCEL)) {
				player.stopUsingItem();
				return WeaponSkillUtil.controlEntry(player, this, hand, ItemSkills.AIM, aim.lowerControl());
			}
		}
		var dynamic = dynamicOperation(this, player, hand, operation, phase);
		if (dynamic != null) {
			return dynamic;
		}
		var controls = component(IWeaponOperations.class);
		if (controls.isPresent()) {
			return controls.get().perform(this, player, hand, operation, phase);
		}
		var selected = triggeredSkills.get(new Trigger(operation, phase));
		if (selected != null) {
			return selected.control() == null
					? WeaponSkillUtil.cast(player, this, hand, selected.skill().get())
					: WeaponSkillUtil.control(player, this, hand, selected.skill().get(), selected.control());
		}
		if (triggers.containsKey(operation)) {
			return true;
		}
		if (operation == ItemOperation.USE) {
			if (attackDefinition() instanceof SkillAttackDefinition) {
				return phase != ItemOperationPhase.PRESS || WeaponSkillUtil.castEntry(player, this, hand, ItemSkills.SECONDARY);
			}
			if (attackDefinition() instanceof RangedAttackDefinition ranged && ranged.aiming()) {
				if (phase == ItemOperationPhase.PRESS) {
					player.startUsingItem(hand);
					if (!WeaponSkillUtil.castEntry(player, this, hand, ItemSkills.AIM)) {
						player.stopUsingItem();
						return false;
					}
				} else if (phase == ItemOperationPhase.RELEASE || phase == ItemOperationPhase.CANCEL) {
					player.stopUsingItem();
					WeaponSkillUtil.controlEntry(player, this, hand, ItemSkills.AIM,
							SkillControls.CANCEL);
				}
				return true;
			}
		}
		if (phase == ItemOperationPhase.RELEASE || phase == ItemOperationPhase.CANCEL) {
			return true;
		}
		if (attackDefinition() instanceof MeleeAttackDefinition) {
			return false;
		}
		if (!canUse(player, player.getItemInHand(hand))) {
			return false;
		}
		if (attackDefinition() instanceof RangedAttackDefinition ranged && ranged.aiming() && player.isUsingItem()) {
			var state = player.getData(LcAttachmentTypes.WEAPON_USE);
			var charge = state.get(hand);
			if (charge.isEmpty() || !charge.get().ready(player.level().getGameTime())) {
				return false;
			}
		}
		return WeaponSkillUtil.castEntry(player, this, hand, ItemSkills.PRIMARY);
	}

	public static Boolean dynamicOperation(IEgoWeapon weapon, Player player, InteractionHand hand,
	                                       ItemOperation operation, ItemOperationPhase phase) {
		record Match(ItemSkillEntry entry, ItemSkillTrigger trigger, @Nullable EntitySkillRuntime<?> runtime) {
		}
		var input = player.getData(LcAttachmentTypes.ITEM_OPERATIONS);
		var rules = input.inputRules == null
				? player.getItemInHand(hand).getOrDefault(LcDataComponents.ITEM_SKILLS, ItemSkills.EMPTY) : input.inputRules;
		var entries = rules.entries().filter(entry -> !entry.triggers().isEmpty()
				&& (input.pinnedEntry == null || input.pinnedEntry.equals(entry))).toList();
		if (entries.isEmpty()) {
			return null;
		}

		var runtimes = EntitySkillUtil.getActiveSkills(player).stream().filter(active -> active.weaponSource() != null
				&& active.weaponSource().weapon() == weapon && active.weaponSource().hand() == hand).toList();
		List<EntitySkillRuntime<?>> candidates = runtimes.isEmpty() ? Collections.singletonList(null) : runtimes;
		Match selected = null;
		for (var entry : entries) {
			for (var trigger : entry.triggers()) {
				if (trigger.operation() != operation || trigger.gesture() != phase) {
					continue;
				}

				for (var runtime : candidates) {
					if (input.pinnedRuntimeId != 0 && (runtime == null || runtime.id() != input.pinnedRuntimeId)
							|| !trigger.matchesContext(player, runtime)) {
						continue;
					}

					if (selected != null) {
						return false;
					}

					selected = new Match(entry, trigger, runtime);
				}
			}
		}

		if (selected == null) {
			return null;
		}

		var runtime = selected.runtime();
		input.requestedEntry = selected.entry();
		input.requestedRuntimeId = runtime == null ? 0 : runtime.id();
		if (!selected.trigger().matches(player, runtime)) {
			return false;
		}
		if (selected.trigger().control().isPresent()) {
			return runtime != null && runtime.control(selected.trigger().control().get());
		}
		var previousPin = input.pinnedEntry;
		input.pinnedEntry = selected.entry();
		try {
			return WeaponSkillUtil.castEntry(player, weapon, hand, selected.entry().id());
		} finally {
			input.pinnedEntry = previousPin;
		}
	}

	public ItemStack heldStack(LivingEntity owner) {
		if (owner.getMainHandItem().getItem() == this) {
			return owner.getMainHandItem();
		}
		if (owner.getOffhandItem().getItem() == this) {
			return owner.getOffhandItem();
		}
		return getDefaultInstance();
	}

	public boolean canUse(LivingEntity owner, ItemStack stack) {
		var requirements = stack.get(LcDataComponents.VIRTUE_REQUIREMENTS.get());
		return requirements != null && requirements.canUse(owner) && stack.has(LcDataComponents.WEAPON_DAMAGE_TYPES.get());
	}

	public boolean canUse(LivingEntity owner) {
		return canUse(owner, heldStack(owner));
	}

	public WeaponAttackPlan plan(LivingEntity owner, float damage, ItemStack stack) {
		var types = stack.get(LcDataComponents.WEAPON_DAMAGE_TYPES.get());
		var channels = types == null ? List.<LcDamageType>of() : types.select(owner.getRandom());
		return component(IWeaponPattern.class).orElseThrow().plan(owner, damage, channels);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (component(IWeaponOperations.class).isPresent()) {
			return InteractionResult.PASS;
		}
		if (!ItemHands.canUse(player, hand) || !canUse(player, player.getItemInHand(hand))) {
			return InteractionResult.FAIL;
		}
		if (attackDefinition() instanceof SkillAttackDefinition) {
			if (!level.isClientSide()) {
				return WeaponSkillUtil.castEntry(player, this, hand, ItemSkills.SECONDARY)
						? InteractionResult.CONSUME : InteractionResult.FAIL;
			}
			return InteractionResult.CONSUME;
		}
		if (attackDefinition() instanceof RangedAttackDefinition ranged && ranged.aiming() && ranged.allows(hand)) {
			player.startUsingItem(hand);
			if (!level.isClientSide()) {
				if (!WeaponSkillUtil.castEntry(player, this, hand, ItemSkills.AIM)) {
					player.stopUsingItem();
					return InteractionResult.FAIL;
				}
			}
			return InteractionResult.CONSUME;
		}
		return InteractionResult.PASS;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity user) {
		return Integer.MAX_VALUE;
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return ItemUseAnimation.NONE;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (context.getPlayer() != null && !canUse(context.getPlayer(), context.getItemInHand())) {
			return InteractionResult.FAIL;
		}
		return component(ToolActionComponent.class).map(component -> component.useOn(context)).orElse(InteractionResult.PASS);
	}

	@Override
	public boolean canPerformAction(ItemInstance stack, ItemAbility ability) {
		if (attackDefinition() instanceof NativeCrossbowAttackDefinition) {
			return Items.CROSSBOW.canPerformAction(stack, ability);
		}
		return component(ToolActionComponent.class).filter(component -> component.canPerformAction(stack, ability)).isPresent();
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
	}

	@Override
	public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
		consumer.accept(EgoWeaponRenderProvider.create(this));
	}

	public static class Builder {
		private final String id;
		private final DeferredHolder<IEntitySkill<?>, ? extends IEntitySkill<Player>> registeredSkill;
		private final DeferredHolder<IEntitySkill<?>, ? extends IEntitySkill<Player>> registeredAim;
		private DangerLevel level;
		private @Nullable String descriptionKey;
		private float damage = Float.NaN;
		private double speed = Double.NaN;
		private VirtueRequirements requirements;
		private WeaponDamageTypes types;
		private final List<IWeaponComponent> components = new ArrayList<>();
		private WeaponAttackDefinition attack;
		private final Map<ItemOperation, ItemOperationBinding> triggers = new EnumMap<>(ItemOperation.class);
		private final Map<Trigger, SkillBinding> triggeredSkills = new HashMap<>();
		private final List<String> pending = new ArrayList<>();

		public Builder(WeaponCatalog definition,
		               DeferredHolder<IEntitySkill<?>, ? extends IEntitySkill<Player>> attackSkill,
		               DeferredHolder<IEntitySkill<?>, ? extends IEntitySkill<Player>> aimSkill) {
			this(definition.path(), attackSkill, aimSkill);
			level = DangerLevel.valueOf(definition.grade().name());
			damage = (float) definition.damage();
			speed = definition.speed();
		}

		public Builder(String id,
		               DeferredHolder<IEntitySkill<?>, ? extends IEntitySkill<Player>> attackSkill,
		               DeferredHolder<IEntitySkill<?>, ? extends IEntitySkill<Player>> aimSkill) {
			this.id = id;
			this.registeredSkill = Objects.requireNonNull(attackSkill);
			this.registeredAim = Objects.requireNonNull(aimSkill);
		}

		public String id() {
			return id;
		}

		public Builder description(String key) {
			descriptionKey = key;
			return this;
		}

		public Builder level(DangerLevel value) {
			level = value;
			return this;
		}

		public Builder damage(float value) {
			damage = value;
			return this;
		}

		public Builder speed(double value) {
			speed = value;
			return this;
		}

		public Builder requirements(VirtueRequirements value) {
			requirements = value;
			return this;
		}

		public Builder damageTypes(WeaponDamageTypes value) {
			types = value;
			return this;
		}

		public Builder component(IWeaponComponent value) {
			components.add(value);
			return this;
		}

		public Builder attack(WeaponAttackDefinition definition) {
			if (attack != null) {
				throw new IllegalStateException("Duplicate attack definition");
			}
			attack = definition;
			return this;
		}

		public Builder trigger(ItemOperation operation, ItemOperationPhase phase, ItemOperationBinding timing,
		                       Supplier<? extends IEntitySkill<Player>> skill) {
			if (phase == ItemOperationPhase.CANCEL) {
				throw new IllegalArgumentException("Cancel cannot start a skill");
			}
			var previous = triggers.putIfAbsent(operation, timing);
			if (previous != null && !previous.equals(timing)) {
				throw new IllegalArgumentException("Inconsistent operation timing");
			}
			triggeredSkills.put(new Trigger(operation, phase), new SkillBinding(skill, null));
			return this;
		}

		public Builder control(ItemOperation operation, ItemOperationPhase phase, ItemOperationBinding timing,
		                       Supplier<? extends IEntitySkill<Player>> skill, Identifier action) {
			var previous = triggers.putIfAbsent(operation, timing);
			if (previous != null && !previous.equals(timing)) {
				throw new IllegalArgumentException("Inconsistent operation timing");
			}
			triggeredSkills.put(new Trigger(operation, phase), new SkillBinding(skill, action));
			return this;
		}

		public Builder pending(String key) {
			pending.add(key);
			return this;
		}

		public Function<Properties, EgoWeaponItem> factory() {
			return factory(EgoWeaponItem::new);
		}

		public Function<Properties, EgoCrossbowItem> crossbowFactory() {
			return assemble((properties, _) -> new EgoCrossbowItem(properties), EgoCrossbowItem::configure);
		}

		public Function<Properties, EgoWeaponItem> factory(
				BiFunction<Properties, List<IWeaponComponent>, ? extends EgoWeaponItem> constructor) {
			return assemble(constructor, (item, data) -> {
				item.definition = data;
				item.attackSkill = data.attackSkill();
				item.aimSkill = data.aimSkill();
				item.attackDefinition = data.attack();
				item.triggers = data.triggers();
				item.triggeredSkills = data.triggeredSkills();
			});
		}

		private <T extends Item> Function<Properties, T> assemble(
				BiFunction<Properties, List<IWeaponComponent>, ? extends T> constructor,
				BiConsumer<T, EgoWeaponDefinition> configure) {
			if (level == null || requirements == null || types == null || !Float.isFinite(damage) || damage < 0
					|| !Double.isFinite(speed) || speed <= 0) {
				throw new IllegalStateException("Incomplete weapon: " + id);
			}
			if (attack == null || components.stream().filter(IWeaponPattern.class::isInstance).count() != 1
					|| components.stream().filter(TargetFilterComponent.class::isInstance).count() != 1) {
				throw new IllegalStateException("Weapon must declare one attack, pattern and target filter: " + id);
			}
			var delivery = attack;
			var assembled = new ArrayList<>(components);
			assembled.add(new AttackCadenceComponent(speed, delivery.remote()));
			var immutable = List.copyOf(assembled);
			var savedLevel = level;
			var savedRequirements = requirements;
			var savedTypes = types;
			var savedPending = new EquipmentPending(pending);
			var savedTriggers = Map.copyOf(triggers);
			var savedTriggeredSkills = Map.copyOf(triggeredSkills);
			Supplier<ItemSkills> savedSkills = () -> {
				var innate = new ArrayList<ItemSkillEntry>();
				if (delivery instanceof SkillAttackDefinition custom) {
					innate.add(ItemSkillEntry.preset(ItemSkills.PRIMARY, custom.normalId()));
					innate.add(ItemSkillEntry.preset(ItemSkills.SECONDARY, custom.specialId()));
				} else {
					innate.add(ItemSkillEntry.preset(ItemSkills.PRIMARY, registeredSkill.getId()));
				}
				if (delivery instanceof RangedAttackDefinition ranged && ranged.aiming()) {
					innate.add(ItemSkillEntry.preset(ItemSkills.AIM, registeredAim.getId()));
				}
				for (var trigger : savedTriggeredSkills.entrySet()) {
					var key = trigger.getKey();
					var skillId = SkillAttackDefinition.identifier(trigger.getValue().skill());
					if (innate.stream().noneMatch(entry -> entry.logic().equals(skillId))) {
						innate.add(ItemSkillEntry.preset(Lobecorp.id(key.operation().name().toLowerCase(Locale.ROOT)
								+ "_" + key.phase().name().toLowerCase(Locale.ROOT)), skillId));
					}
				}
				return new ItemSkills(innate, List.of());
			};
			float savedDamage = damage;
			double savedSpeed = speed;
			var savedDescription = descriptionKey;
			return properties -> {
				if (savedDescription != null) {
					properties.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable(savedDescription))));
				}
				var tool = immutable.stream().filter(ToolActionComponent.class::isInstance)
						.map(ToolActionComponent.class::cast).findFirst();
				if (tool.isPresent()) {
					properties = tool.get().configure(properties);
				}
				var attributes = ItemAttributeModifiers.builder();
				addAttackAttributes(attributes, InteractionHand.MAIN_HAND, EquipmentSlotGroup.MAINHAND, savedDamage, savedSpeed);
				if (delivery.allows(InteractionHand.OFF_HAND)) {
					addAttackAttributes(attributes, InteractionHand.OFF_HAND, EquipmentSlotGroup.OFFHAND, savedDamage, savedSpeed);
				}
				if (!delivery.remote()) {
					attributes.add(Attributes.ENTITY_INTERACTION_RANGE,
							new AttributeModifier(Lobecorp.id("ego_weapon_range"), delivery.range() - 3,
									AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
				}
				var item = constructor.apply(DangerLevelUtil.withLevel(properties, savedLevel)
						.component(LcDataComponents.VIRTUE_REQUIREMENTS.get(), savedRequirements)
						.component(LcDataComponents.WEAPON_DAMAGE_TYPES.get(), savedTypes)
						.component(LcDataComponents.EQUIPMENT_PENDING.get(), savedPending)
						.component(LcDataComponents.ITEM_SKILLS.get(), savedSkills.get())
						.attributes(attributes.build()), immutable);
				configure.accept(item, new EgoWeaponDefinition(immutable, delivery, registeredSkill,
						registeredAim, savedTriggers, savedTriggeredSkills));
				return item;
			};
		}

		private static void addAttackAttributes(ItemAttributeModifiers.Builder attributes, InteractionHand hand,
		                                        EquipmentSlotGroup slot, float damage, double speed) {
			attributes.add(HandAttackAttributeUtil.damageAttribute(hand),
					new AttributeModifier(BASE_ATTACK_DAMAGE_ID, damage, AttributeModifier.Operation.ADD_VALUE), slot);
			attributes.add(HandAttackAttributeUtil.speedAttribute(hand),
					new AttributeModifier(BASE_ATTACK_SPEED_ID, speed - 4, AttributeModifier.Operation.ADD_VALUE), slot);
		}
	}

	public record Trigger(ItemOperation operation, ItemOperationPhase phase) {
	}

	public record SkillBinding(Supplier<? extends IEntitySkill<Player>> skill, @Nullable Identifier control) {
	}
}
