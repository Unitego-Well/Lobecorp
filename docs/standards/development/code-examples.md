# 代码规范示例

范围：Lobecorp 开发规范的项目源码示例；来源：本仓库现有源码；更新：2026-11-17。按需查阅，规范要求以[开发规范索引](README.md)链接的正文为准。片段仅说明对应写法，不能据此认定整个源文件已符合全部规范；源码变化时以当前源码和规范为准。

## 前置检查与提前返回

对应[方法与代码块](java-and-packages.md#方法与代码块)。[ItemHands](../../../src/main/java/org/unitego/lobecorp/api/item/ItemHands.java) 中先处理空物品，再进入正常路径：

```java
static boolean canEquip(Player player, InteractionHand hand, ItemStack candidate) {
	if (candidate.isEmpty()) {
		return true;
	}

	return hand == InteractionHand.MAIN_HAND
			? type(candidate) != ItemHandType.SINGLE_HAND || player.getOffhandItem().isEmpty()
			: type(candidate) == null && type(player.getMainHandItem()) != ItemHandType.SINGLE_HAND;
}
```

## Java 25 语言与注释

对应[Java 25 语法与注释规范](java-25-language-and-comments.md)。[LcRenderAnchorReference](../../../src/main/java/org/unitego/lobecorp/attachment/LcRenderAnchorReference.java) 使用 `record` 和说明职责边界的 `///` 注释：

```java
/// 渲染提供器只替换客户端视觉来源，不能回写权威世界位置。
public record LcRenderAnchorReference(Identifier provider, UUID sourceId, int entityId, String node) {
}
```

[WeaponUseState](../../../src/main/java/org/unitego/lobecorp/world/item/equipment/WeaponUseState.java) 使用 `switch` 表达式返回对应的手部状态：

```java
public Optional<Charge> get(InteractionHand hand) {
	return switch (hand) {
		case MAIN_HAND -> mainHand;
		case OFF_HAND -> offHand;
	};
}
```

[LcAnimationResources](../../../src/main/java/org/unitego/lobecorp/animation/resource/LcAnimationResources.java) 的 `read` 方法使用 `try (var reader = ...)` 管理本方法打开的读取器。

## 建造者与具名配置

对应[建造者与链式声明](java-and-packages.md#建造者与链式声明)。[EgoWeaponItems](../../../src/main/java/org/unitego/lobecorp/registry/world/item/EgoWeaponItems.java) 中持有动画配置逐项声明：

```java
WeaponHeldAnimations LOVE_AND_HATE_HELD_ANIMATIONS = WeaponHeldAnimations.builder()
		.single(EgoWeaponAnimationDefinitions.LOVE_AND_HATE_IDLE, EgoWeaponAnimationDefinitions.LOVE_AND_HATE_WALK)
		.mirrored(EgoWeaponAnimationDefinitions.LOVE_AND_HATE_IDLE_MIRRORED, EgoWeaponAnimationDefinitions.LOVE_AND_HATE_WALK_MIRRORED)
		.referenceSpeed(0.215)
		.build();
```

## 具名注册与延迟工厂

对应[注册设计与审查](../../../.agents/skills/lobecorp-registration-design/SKILL.md)。[ContinuousDamageTypes](../../../src/main/java/org/unitego/lobecorp/registry/world/damage/ContinuousDamageTypes.java) 使用本类的注册器、具名 `DeferredHolder`、延迟工厂和辅助方法。下列代码为同一接口内的相关声明，长声明换行用于展示：

```java
DeferredRegister<ContinuousDamageType> REGISTER =
		DeferredRegister.create(LcRegistrieKeys.CONTINUOUS_DAMAGE_TYPE, Lobecorp.NAMESPACE);
DeferredHolder<ContinuousDamageType, PeriodicDamageType> PERIODIC =
		register("periodic", () -> new PeriodicDamageType(0, 20));

static void init(IEventBus bus) {
	REGISTER.register(bus);
}

private static <T extends ContinuousDamageType> DeferredHolder<ContinuousDamageType, T> register(
		String name, Supplier<T> factory) {
	return REGISTER.register(name, factory);
}
```

当前项自身的名称可以作为注册参数；其他注册项的引用与解析时机仍按注册设计正文判断。资源 ID、动态注册和序列化边界也按各自用途判断。

## 翻译声明

对应[翻译归属](java-and-packages.md#翻译归属)。[MidnightCleanupTranslationKeys](../../../src/main/java/org/unitego/lobecorp/registry/translation/MidnightCleanupTranslationKeys.java) 将独立业务翻译键和中英文登记在同一声明中：

```java
String BANNER_TITLE = register("horde.lobecorp.banner.title", "The City’s Sweepers", "都市的清道夫");
```

注册项名称翻译的实际登记入口见 [LcEncounters](../../../src/main/java/org/unitego/lobecorp/registry/world/encounter/LcEncounters.java)，与独立业务文案分开管理。

## 包、接口与事件分发

对应[包与职责分类](java-and-packages.md#包与职责分类)、[接口命名](java-and-packages.md#接口命名)和[事件监听规范](../../systems/core/events.md#订阅规则)。

- [IEncounterDefinition](../../../src/main/java/org/unitego/lobecorp/world/encounter/IEncounterDefinition.java) 是领域接口；[EncounterDefinition](../../../src/main/java/org/unitego/lobecorp/world/encounter/EncounterDefinition.java) 是可继承的定义类。
- [Hordes](../../../src/main/java/org/unitego/lobecorp/api/horde/Hordes.java) 位于公共 API 包；[IToClientPayload](../../../src/main/java/org/unitego/lobecorp/network/tc/IToClientPayload.java) 使用既有网络方向接口。
- [LivingEntityEvents](../../../src/main/java/org/unitego/lobecorp/events/LivingEntityEvents.java) 的 `onResourceChange` 在事件入口中调用不同职责的普通处理方法。判断唯一入口时仍需结合总线、发行侧和事件类型。

## 示例的维护边界

示例不替代对应规范或系统契约，不引入新的项目规则。更换示例时核对源码中的实际声明、引用和生命周期；如现有源码尚未完成迁移，明确示例只适用于所展示的局部写法。
