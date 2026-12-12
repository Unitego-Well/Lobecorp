package org.unitego.lobecorp.world.entity.skill;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.world.item.component.ItemSkillEntry;
import java.util.Optional;

public class ConfiguredSkill<T extends LivingEntity> implements IEntitySkill<T> {
	private final ISkillAction<T> logic;
	private final IEntitySkill<T> definition;
	private final SkillSettings settings;
	private final @Nullable ItemSkillEntry entry;
	private final SkillParameters parameters;
	private final ISkillConfiguration configuration;
	private final Identifier scope;

	public ConfiguredSkill(IEntitySkill<T> logic, ItemSkillEntry entry) {
		this(logic, entry, logic.id());
	}

	public ConfiguredSkill(IEntitySkill<T> logic, ItemSkillEntry entry, Identifier scope) {
		this.logic = logic.logic();
		this.definition = logic.definition();
		this.settings = SkillSettings.of(logic);
		this.entry = entry;
		var timing = entry.parameters().map(ISkillConfiguration::timing).orElseGet(() -> SkillParameters.of(logic));
		this.configuration = configuration(this.logic, timing, entry.parameters().orElse(null));
		this.parameters = configuration.timing();
		this.scope = scope;
	}

	public ConfiguredSkill(ISkillAction<T> logic, SkillSettings settings) {
		this.logic = logic;
		this.definition = this;
		this.settings = settings;
		this.entry = null;
		this.configuration = configuration(logic, settings.parameters(), null);
		this.parameters = configuration.timing();
		this.scope = settings.id();
	}

	private static ISkillConfiguration configuration(ISkillAction<?> logic, SkillParameters timing, @Nullable ISkillConfiguration configured) {
		if (configured != null) {
			if (logic instanceof IConfigurableSkill<?> configurable
					? !configurable.configurationType().isInstance(configured) : !(configured instanceof SkillParameters)) {
				throw new IllegalArgumentException("Skill configuration type mismatch");
			}
			return configured;
		}
		return logic instanceof IConfigurableSkill<?> configurable ? configurable.defaultConfiguration(timing) : timing;
	}

	public SkillSettings settings() {
		return settings;
	}

	@Override
	public @Nullable String descriptionKey() {
		return settings.descriptionKey();
	}

	public SkillParameters parameters() {
		return parameters;
	}

	public <C extends ISkillConfiguration> Optional<C> configuration(Class<C> type) {
		return type.isInstance(configuration) ? Optional.of(type.cast(configuration)) : Optional.empty();
	}

	@Override
	public IEntitySkill<T> definition() {
		return definition;
	}

	@Override
	public ISkillAction<T> logic() {
		return logic;
	}

	public @Nullable ItemSkillEntry entry() {
		return entry;
	}

	public void emit(EntitySkillRuntime<?> runtime, SkillFact fact) {
		apply(runtime, fact);
	}

	public boolean apply(EntitySkillRuntime<?> runtime, SkillFact fact) {
		boolean applied = false;
		var effects = entry == null || entry.inheritEffects() ? settings.effects() : entry.effects();
		for (var effect : effects) {
			if (effect.event().equals(fact.kind())) {
				applied |= effect.type().get().apply(runtime, fact, effect.amount());
			}
		}
		return applied;
	}

	@Override
	public Identifier id() {
		return settings.id();
	}

	@Override
	public Identifier cooldownKey() {
		return entry == null ? id() : entry.cooldownGroup().orElseGet(() ->
				Identifier.fromNamespaceAndPath(scope.getNamespace(),
						"item/" + scope.getPath() + "/skill/" + id().getNamespace() + "/" + id().getPath()));
	}

	@Override
	public EntitySkillGroup group() {
		return settings.group().get();
	}

	@Override
	public boolean mutuallyExclusive() {
		return settings.mutuallyExclusive();
	}

	@Override
	public boolean interruptsSkills() {
		return settings.interrupts();
	}

	@Override
	public boolean isBasicAttack() {
		return logic.isBasicAttack();
	}

	@Override
	public int windupTicks() {
		return parameters.windup();
	}

	@Override
	public int durationTicks() {
		return parameters.duration();
	}

	@Override
	public int recoveryTicks() {
		return parameters.recovery();
	}

	@Override
	public int cooldownTicks() {
		return parameters.cooldown();
	}

	@Override
	public boolean locksNavigation() {
		return settings.locksNavigation();
	}

	@Override
	public boolean locksMovement() {
		return settings.locksMovement();
	}

	@Override
	public boolean canUse(T entity, EntitySkillRuntime<T> runtime) {
		return logic.canUse(entity, runtime);
	}

	@Override
	public boolean prepareAim(T entity, EntitySkillRuntime<T> runtime) {
		return logic.prepareAim(entity, runtime);
	}

	@Override
	public boolean canBeCancelled(T entity, EntitySkillRuntime<T> runtime) {
		return logic.canBeCancelled(entity, runtime);
	}

	@Override
	public boolean canInterruptDuringWindup(T entity, EntitySkillRuntime<T> runtime) {
		return logic.canInterruptDuringWindup(entity, runtime);
	}

	@Override
	public boolean interruptibleDuringWindup() {
		return logic.interruptibleDuringWindup();
	}

	@Override
	public boolean canBeOverridden(T entity, EntitySkillRuntime<T> runtime, IEntitySkill<?> replacement) {
		return settings.overridable() && logic.canBeOverridden(entity, runtime, replacement);
	}

	@Override
	public boolean isInterruptibleBySkill(T entity, EntitySkillRuntime<T> runtime) {
		return settings.interruptible().contains(runtime.state()) || logic.isInterruptibleBySkill(entity, runtime);
	}

	@Override
	public boolean onControl(T entity, EntitySkillRuntime<T> runtime, Identifier action) {
		return logic.onControl(entity, runtime, action);
	}

	@Override
	public void onWindupStart(T entity, EntitySkillRuntime<T> runtime) {
		logic.onWindupStart(entity, runtime);
	}

	@Override
	public void onWindupTick(T entity, EntitySkillRuntime<T> runtime) {
		logic.onWindupTick(entity, runtime);
	}

	@Override
	public void onActivate(T entity, EntitySkillRuntime<T> runtime) {
		logic.onActivate(entity, runtime);
	}

	@Override
	public void onTick(T entity, EntitySkillRuntime<T> runtime) {
		logic.onTick(entity, runtime);
	}

	@Override
	public double timeScale(T entity, EntitySkillRuntime<T> runtime) {
		return logic.timeScale(entity, runtime);
	}

	@Override
	public void onEnd(T entity, EntitySkillRuntime<T> runtime) {
		logic.onEnd(entity, runtime);
	}

	@Override
	public void onRecoveryEnd(T entity, EntitySkillRuntime<T> runtime) {
		logic.onRecoveryEnd(entity, runtime);
		if (settings.completionCooldown() != null) {
			runtime.setCooldownTicks(settings.completionCooldown().applyAsInt(runtime));
		}
	}

	@Override
	public void onCancel(T entity, EntitySkillRuntime<T> runtime) {
		logic.onCancel(entity, runtime);
		if (settings.cancellationCooldown() >= 0) {
			runtime.setCooldownTicks(settings.cancellationCooldown());
		}
	}

	@Override
	public boolean equals(Object other) {
		return this == other || entry != null && other instanceof ConfiguredSkill<?> configured
				&& definition == configured.definition && scope.equals(configured.scope) && entry.equals(configured.entry);
	}

	@Override
	public int hashCode() {
		return entry == null ? System.identityHashCode(this) : entry.hashCode();
	}
}
