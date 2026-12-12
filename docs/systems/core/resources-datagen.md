# 资源、翻译与数据生成

## 强制 DataGen 边界与手写白名单

目录、语言、标签、配方、战利品、维度、伤害类型、Curios 和常规物品定义等结构化运行 JSON，以 Java 强类型声明为真源，由 `runData` 生成到 `src/generated/resources`。`ResourceDataGenPolicyTest` 检查 `src/main/resources`，禁止新增手写结构化运行 JSON。根目录 `lang/` 是语言生成输入。

模型、动画、着色器、特效、贴图、音频及加载器和 Mixin 元数据可以继续保留为源码资源。后处理着色器声明位于 `assets/lobecorp/post_effect/`，`assets/minecraft/atlases/particles.json` 是客户端图集拼接声明。痕迹载体的无序配方由 `LcRecipeGenerator` 生成，沿用原有材料、产出和配方解锁行为。

## 玩家骨架与贴图归位（2026-11-15）

公共玩家骨架统一为 `data/lobecorp/geckolib/models/entity/player/player.geo.json`；庄严哀悼、爱与恨、魔弹等玩家动画各自独立位于 `data/lobecorp/geckolib/animations/entity/player/`，不再从 `equipment/player_animator_proxy`、决死之心或脑啡肽私有模型读取公共骨架。模型中的 `lobecorp:player` 保存客户端映射和服务端逻辑挂点，完整说明见[玩家动画](../animation/player-animation.md)。

通用图标、GUI、粒子与状态效果归 `assets/lobecorp/textures/`，按用途划分；GeckoLib 专用模型贴图归 `assets/lobecorp/geckolib/textures/`。装备图标保留 `textures/item/weapon/`、`textures/item/armor/`，HUD 保留 `textures/gui/sprites/equipment/hud_bar/`，蝴蝶粒子保留 `textures/particle/equipment/solemn_lament/`，同内容旧副本在校验 SHA256 后移除。其余旧 `textures/equipment/` 资源按 `entity`、`gui/sprites/equipment`、`particle/equipment` 等用途归位。

`example/attachment_draw` 与 `example/item_pose` 的白模和动画仍供现有命令与物品附着流程使用，不因目录名而删除。Photon 材质 NBT、特效工程及包继续保留各自资源地址，未按内容相同直接去重。

## 音效与其余结构化资源统一 DataGen（2026-11-10）

范围：上一轮盘点的声音定义、伤害类型、伤害标签、实体技能标签与粒子描述；原21份手写JSON已由生成源接管并移除，输出仅通过Data任务写入 `src/generated/resources`。维护依据：本轮用户明确授权及当前NeoForge源码、实际生成结果。

| 内容 | 生成源 | 生成输出 |
|---|---|---|
| 声音定义 | [SoundGenerator](../../../src/main/java/org/unitego/lobecorp/generator/SoundGenerator.java) | `assets/lobecorp/sounds.json`，14个事件、26个OGG变体、52条引用 |
| 伤害类型 | [LcDamageTypes](../../../src/main/java/org/unitego/lobecorp/registry/world/damage/LcDamageTypes.java)的bootstrap与[DamageTypeGenerator](../../../src/main/java/org/unitego/lobecorp/generator/DamageTypeGenerator.java) | `data/lobecorp/damage_type/magic_star.json` |
| 伤害标签 | [DamageTypeTagGenerator](../../../src/main/java/org/unitego/lobecorp/generator/tag/DamageTypeTagGenerator.java) | 原四种分类标签，以及 `can_hurt_allies`、原版命名空间的 `is_projectile`／`bypasses_cooldown` 共7份 |
| 实体技能标签 | [EntitySkillTagGenerator](../../../src/main/java/org/unitego/lobecorp/generator/tag/EntitySkillTagGenerator.java) | `data/lobecorp/tags/lobecorp/entity_skill/` 共11份 |
| 粒子描述 | [ParticleGenerator](../../../src/main/java/org/unitego/lobecorp/generator/ParticleGenerator.java) | 原5份描述及5份女皇描述，共10份 |

ModGenerator先创建伤害类型Provider，再将其getRegistryProvider交给依赖动态伤害类型的标签生成器，避免新声明尚未进入lookup而导致成员校验失败。技能是模组静态注册表；EntitySkillTagGenerator将已注册的LcRegistries.ENTITY_SKILL实例并入查找集合，以实际注册项校验标签成员，不跳过校验或把必需成员改为可选。标签直接引用既有技能holder的资源键，保持成员、引用标签和顺序。

技能标签的旧目录 `data/lobecorp/tags/entity_skill/` 缺少自定义注册表的命名空间层级。当前NeoForge的Registries.tagsDirPath通过CommonHooks.prefixNamespace形成 `tags/lobecorp/entity_skill`，TagLoader按同一路径加载；原手写路径与此契约不一致。本次采用原生Provider的默认目录，不覆盖路径迁就旧目录，也不保留双份兼容副本。标签ID及内容保持原样；运行时标签加载与技能分类效果尚未进游戏验收。

LcDamageTypes.MAGIC_STAR成为生成源和投射物共同使用的伤害类型键；LcDamageTypeTags.CAN_HURT_ALLIES成为生成器与战斗规则共同使用的标签键。magic_star保持message_id=magic、scaling=never和exhaustion=0；伤害标签保持原命名空间、成员与默认replace=false。

LcSoundEvents与SweeperSoundEvents的运行时延迟注册和翻译登记保留；深夜清扫七项继续按客户端资源ID播放，不新增SoundEvent注册。声音Provider只生成描述，保持原ID、变体顺序、衰减距离及不配置subtitle的行为。五份女皇粒子描述保留纹理及顺序；HORDE_CLEANUP使用registerSpecial，无需精灵描述，不计入漏生成。

验证：主/Bench编译、IDEA错误检查、IDEA Data、processResources及jar通过；21份生成JSON与迁移前原件逐项比较一致（缺省replace按false比较），手写副本已移除。产物逐项核对21个目标各出现一次、字节与生成文件一致，无旧技能目录或重复归档路径。Data同时依据当前工作区声明刷新中英文语言输出，未手工编辑生成文件。游戏、听觉和视觉验收未执行。修改记录见[记录](../../records/changes.md)。

中英文语言输出、两件刷怪蛋的物品定义/模型及实体类型标签继续使用既有生成入口；手动翻译输入属于生成输入。动画、几何模型、纹理、OGG、Photon工程及运行定义仍按创作或编辑器导出流程维护。配方、战利品表和方块状态未发现现存手写运行JSON，本次不新增空Provider。

## 翻译键递归发现（2026-11-10）

`ModGenerator` 在创建中英文 Provider 前调用 `TranslationRegistry.init()`。它从 NeoForge 的本模组类扫描结果中选择翻译包及子包中名称以 `TranslationKeys` 结尾的类型，按完整类名排序后用模组类加载器初始化。

初始化仍由常量声明调用 TranslationRegistry.register，文案继续经过 LangHandler 的 DataGen 门禁；没有新增客户端启动时的包扫描、反射字段写入或第二份文案来源。类型加载失败保留类名及原异常，生成输出只通过 Data 任务更新。

> 2026-11-10 导航核对：本页旧源码类名按历史保留，当前可定位入口为 [TranslationRegistry](../../../src/main/java/org/unitego/lobecorp/registry/translation/TranslationRegistry.java)；类型翻译登记规则见[Java 与包规范](../../standards/development/java-and-packages.md)。未执行业务或运行验收。

## 2026-10-28 动态模型翻译核对

PhotonModelOutputConfig 的 14 个 Configurable 标签由 TranslationKeys.PHOTON_MODEL_TEXT 触发 PhotonModelTextUtil.register，再由 registerEmitter 拼接 PREFIX 登记中英文。本批 Data 的 src/generated/resources/assets/lobecorp/lang/en_us.json 与 zh_cn.json 已逐键确认全部存在；IDEA 静态缺键提示不等于运行时缺译。

没有向根 lang/ 重复写条目，没有直接修改生成文件或关闭翻译检查。手动语言输入与实际生成路径仍按本页原有边界区分。

核对日期：2026-10-24（本次仅静态复核命名规则、导航、构建资源目录与手动翻译路径公式）。本文记录生成源与资源边界；其他阶段的运行结果见 [修改记录](../../records/changes.md)。

## 输入与输出

| 路径/入口                                                                                                                                                                                      | 作用与修改边界                                                       |
|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------|
| src/main/resources                                                                                                                                                                             | 手写运行资源、Mixin 配置、元数据、纹理、模型、动画与特效资源         |
| src/generated/resources                                                                                                                                                                        | Data 输出，已接入 main resources；只读，不手写修改                   |
| resources/ldlib2                                                                                                                                                                               | 编辑器导出/参考资源；是否进入发行包以实际资源引用与构建配置为准      |
| lang/en_us.json、lang/zh_cn.json                                                                                                                                                               | 仓库手动翻译文件，不自动等同于运行时语言资源                         |
| [ModGenerator](../../../src/main/java/org/unitego/lobecorp/generator/ModGenerator.java)                                                                                                           | GatherData统一添加语言、声音、粒子、物品模型、伤害类型及实体/伤害/技能标签Provider |
| [TranslationRegistry](../../../src/main/java/org/unitego/lobecorp/registry/translation/TranslationRegistry.java)、[LangHandler](../../../src/main/java/org/unitego/lobecorp/registry/translation/LangHandler.java) | 翻译键与分语言登记表 |
| [BasicLangGenerator](../../../src/main/java/org/unitego/lobecorp/generator/lang/BasicLangGenerator.java)                                                                                          | 手动条目合并与 LangSet 输出                                          |
| `AbnormalityCatalogGenerator` | 输出 `data/lobecorp/catalog/abnormalities.json` |
| `LcRecipeGenerator` | 输出 `data/lobecorp/recipe/anomaly_trace_carrier.json` |
| [ParticleGenerator](../../../src/main/java/org/unitego/lobecorp/generator/ParticleGenerator.java)、[ItemModelProvider](../../../src/main/java/org/unitego/lobecorp/generator/model/ItemModelProvider.java) | 粒子描述与物品模型生成 |

装备名称与专属说明在所属物品或套装的注册声明中提供。共享的普通攻击和瞄准说明由 `ItemTooltipTranslationKeys` 各登记一次，技能引用对应常量。

`LangHandler.LangSet` 在每个命名空间和语言内按登记键保存文案。字符串按键本身区分。物品、方块、实体类型、状态效果、属性和声音的现有注册入口均传入延迟持有者，同一注册表里指向同一项的两个持有者共享一个键。标签由注册表和标签 ID 共同标识。各入口允许同键重报相同文案，文案冲突时抛出异常并保留先登记的值。[登记实现](../../../src/main/java/org/unitego/lobecorp/registry/translation/LangHandler.java) · [类型化键回归测试](../../../src/test/java/org/unitego/lobecorp/registry/translation/LangSetTest.java)

API 也接受普通 `Supplier`。登记阶段使用传入键的相等语义，保留延迟解析。两个独立的供值函数若最终产生同一个翻译键，这个重键由 Data 的语言 Provider 在生成时报告。Java 25 独立运行的 8 项类型化登记测试覆盖六类延迟供值、两个未绑定持有者指向同一项、同名标签的注册表与语言边界。它们与原有 6 项语言回归全部通过。

原有 66 条武器说明、63 条套装说明和 23 条饰品说明在 `TranslationRegistry.register(key, english, chinese)` 的两个语言参数中传入了同一段中文。修订直接补译英文参数。逐键对照原登记确认 152 个键及中文原文一致，英译保留全部 14 处数字和百分比。这批文案没有格式占位符。手写翻译的占位符、换行和无效条目处理由[语言生成回归测试](../../../src/test/java/org/unitego/lobecorp/generator/lang/BasicLangGeneratorTest.java)覆盖。

另有 29 条饰品说明原本已有英文，却把收容工作缺口笼统写成武器、护甲或系统不可用。依中文原义逐键修订后，24 条对应已接入的收容工作成功率与速度属性（由 `CurioPendingTranslationKeys.registerWorkAttributes` 登记），5 条对应已通过 `WorkEffectComponent` 接入收容工作系统的工作成功率加成（其中 `BEAR_PAWS` 由 `CurioPendingTranslationKeys.BEAR_PAWS_WORK` 登记，其余 4 条内联登记）。每条沿用原物品的翻译键、说明序号和中文；这批与上述 152 条分别核算。

粒子生成源覆盖 Slash、Blood、短烟及五种女皇精灵描述。`HORDE_CLEANUP` 使用特殊 Provider，不依赖精灵描述 JSON。

## 装备图标缺口

Data 为每个装备 GUI 模型生成 `layer0` 纹理引用。武器和饰品使用完整物品 ID，护甲使用部位物品 ID。内置 PNG 或资源包可以按同一地址提供贴图。穿戴和手持 Geo 纹理使用模型的 UV 展开，不能当作平面图标。

2026-11-25 将注册声明、模型输出和同路径 PNG 交叉核对，得到以下内置资源库存。旧项目两个装备模块中的同用途图标都已有对应文件。

| 模型类别 | 平面模型 | 已有图标 | 缺少图标 |
|---|---:|---:|---:|
| 武器（含测试武器悬钟和赤瞳太刀狩猎变体） | 71 | 42 | 29 |
| 护甲（63 套，每套三件） | 189 | 6 | 183 |
| 饰品 | 72 | 12 | 60 |
| 合计 | 332 | 60 | 272 |

在仓库根目录用 PowerShell 执行以下代码，可从最近一次 Data 输出列出缺少原图的目标路径。注册或模型生成规则变动后，先刷新 Data 输出，再复算清单。

```powershell
$source = 'src/main/resources'
$generated = 'src/generated/resources'
foreach ($category in 'weapon', 'armor', 'curio') {
    $models = Get-ChildItem -LiteralPath "$generated/assets/lobecorp/models/item/$category" -Filter '*.json' -File -ErrorAction Stop
    foreach ($model in $models) {
        $layer = (Get-Content -LiteralPath $model.FullName -Raw -Encoding UTF8 | ConvertFrom-Json).textures.layer0
        if ($layer -like 'lobecorp:*') {
            $texture = 'assets/lobecorp/textures/' + $layer.Substring('lobecorp:'.Length) + '.png'
            if (!(Test-Path -LiteralPath "$source/$texture" -PathType Leaf) -and !(Test-Path -LiteralPath "$generated/$texture" -PathType Leaf)) {
                "$source/$texture"
            }
        }
    }
}
```

## 文件命名与运行定义

游戏资源的目录名与文件名只能使用英文，扩展名及格式要求保留；用户提供中文名称时，先确认英文形态，再创建或重命名。项目所有工作区统一遵守，不据此批量改名无关存量资源。开发代码文件名使用英文；特效对象、命名动画与自定义变量的内部标识符仍仅使用小写字母和 `_`。


文件名、显示名称与运行定义分别核对。参考资源、手动语言输入和编辑器导出是否进入游戏，以实际构建资源目录、注册或读取入口及资源 ID 为准，不能只凭文件存在判断。修改前核对已有引用与生成源，生成输出保持只读。

历史制作记录中“激光法术”对应 `laser_spell`，“激光”对应 `laser`，工程文件分别为 `laser_spell.fxproj`、`laser.fxproj`。工程文件保留用于编辑，跨工程的特效调用使用 `.fx`／`.mfx` 运行定义，不以 `.fxproj`／`.mfxproj` 作为运行依赖。修改工程后通过原生导出器更新对应定义，保持资源 ID、子动画 UUID、模型及材质依赖一致；历史命名不表示这些资产已在当前 dev 保留。

## 开发环境源码资源直读（2026-10-15）

本节补回旧编辑器与MCP文档已引用的开发约定；2026-10-25仅通过当前[DevelopmentResourceUtil](../../../src/main/java/org/unitego/lobecorp/util/resource/DevelopmentResourceUtil.java)、对应Mixin与构建配置静态复核，没有执行游戏或打包验收。

- 仅 `Platform.isDevEnv()` 为真时尝试源码目录；默认从游戏目录解析 `../../src/main/resources`。自定义运行目录可通过 `lobecorp.developmentResources` 指定包含 assets 的资源根。默认候选不存在时保留原目录；显式配置但缺少 assets 时抛出配置错误，不悄悄选取其他工作区。
- LDLib2资产目录与资源包根分别转到源码的 assets 和资源根，Photon包目录转到 fxpacks。发行环境不启用上述源码覆盖；旧 run/ldlib2 内容作为单独客户端资源包保留，不因此搬迁或覆盖旧文件。
- EditorLayoutStore、EditorProjectStore、ResourceTabLayoutStore、DialogSizeStore 和 UIDebuggerWindowState 的本机状态仍使用游戏目录下 ldlib2/assets，不保存到手写源码资源。路径转换与MCP工作区沿现有资源入口处理，旧run资产和包根仅追加为兼容读取根并去重，不另建一套MCP路径来源。
- 源码直读不等于工程源或FXPack已被排除在发行包外。是否进入产物以当前构建规则和实际JAR为准，本轮没有相应产物验证；不据旧开发说明宣称打包边界已通过，也不在文档整理中调整构建配置。

## 服务端模型与动画内容

新的服务端动画内容仓库读取 `data/<namespace>/geckolib/models/<path>.geo.json` 与 `data/<namespace>/geckolib/animations/<path>.animation.json`，对应 ID 为 `<namespace>:<path>`。模组内置默认内容位于相同 data 路径，外部数据包按标准优先级覆盖；完整 GeoJSON 与动画 JSON 按内容版本同步，运行中实例保留开始时的版本，只有显式 `editContent` 修改本实例。

现有 `assets/<namespace>/geckolib/models`、`assets/<namespace>/geckolib/animations` 与纹理资源不迁移。本地相同 ID 的模型／动画可覆盖客户端视觉，不改变服务端位置和命中；纹理仍由客户端资源提供，不加入新增内容传输。仓库、代码包装、独立显示登记与重载边界见[服务端动画、根运动与空间附着](../animation/animation-runtime.md)。本轮未新增对应 Data Provider，不直接写 generated 输出。

独立接入示例使用 ID `lobecorp:example/attachment_draw`，新增三份手写输入：

- [完整模型](../../../src/main/resources/data/lobecorp/geckolib/models/example/attachment_draw.geo.json)：`data/lobecorp/geckolib/models/example/attachment_draw.geo.json`。
- [服务端动画](../../../src/main/resources/data/lobecorp/geckolib/animations/example/attachment_draw.animation.json)：`data/lobecorp/geckolib/animations/example/attachment_draw.animation.json`。
- [客户端动画覆盖](../../../src/main/resources/assets/lobecorp/geckolib/animations/example/attachment_draw.animation.json)：`assets/lobecorp/geckolib/animations/example/attachment_draw.animation.json`。

示例没有同名 assets 模型，客户端直接使用同步模型，并复用原版白混凝土纹理。两份动画均长 6 秒，客户端版本只增加 2.25 秒手部抬高并加倍头部摆动频率，保留 1.5／3 秒交接端点和根运动消费契约；数据包仍可覆盖服务端同 ID 底稿。以上文件不是 Data 输出，未新增纹理传输或 Provider；示例资源契约见 [LcAnimationDemo](../../../src/main/java/org/unitego/lobecorp/animation/demo/LcAnimationDemo.java)，命令与代码包装见[动画接口](../animation/animation-runtime.md)，物品显示与清理见[显式登记独立模型与物品显示](../animation/animation-runtime.md#显式登记独立模型与物品显示)。

## Photon 内置资源

2026-10-23 将本工作区 `run/client/ldlib2/assets/lobecorp` 的正式 Photon 资源迁入 `src/main/resources/assets/lobecorp`：新增 81 个 `.fx`、`.fxproj`、着色图与材质 NBT；37 个既有贴图／着色器内容完全相同，直接复用。资源 ID 与文件字节保持不变，编辑工程与运行定义一并保留。测试命名空间、`g1_resource_acceptance_20261021` 输入输出和 LDLib2 共享元数据不迁入。

迁移前后 118 项文件核对一致。游戏资源加载、视觉及性能验收仍待执行。

## 手动语言合并的实际路径

[英文](../../../lang/en_us.json)与[简体中文](../../../lang/zh_cn.json)是持续维护的手写输入。`BasicLangGenerator` 从 Data 的输出目录向上找到含 `settings.gradle.kts` 的工程根，读取其 `lang/<locale>.json`。标准输出 `src/generated/resources` 对应仓库根 `lang`。输出放在工程外时，通过 Data JVM 属性 `-Dlobecorp.manualLangDirectory=<语言目录>` 指定同一份输入。

文件使用 UTF-8。每份文件须为一个 JSON 对象，值为字符串，键在该文件内唯一。读取器验证整份文件后才交给语言 Provider；格式错误、非字符串值或重键都会中止该次生成并指出文件。缺少某种语言的手写文件时，仍输出该语言的注册文案。与注册声明共用的键由声明维护，Provider 会拒绝手写输入与登记表的重复键。

## 修改前检查

先确认资源是否由 Provider 生成、是否被运行时注册/API 引用、资源 ID 是否集中定义。修改翻译键应改 TranslationKeys、LangHandler
或对应生成源，再通过 IDEA Data 重生成并检查 Git 结果。用户提供 JSON、NBT、第三方和生成输出不执行自动格式化。

Mixin 类迁移需要保持 lobecorp.mixins.json 的客户端分组、注入目标与相对类名有效；资源名称、NBT 字段和协议不能因包整理改变。Photon
与模型资源分别见 [编辑器](../photon/photon-editor.md)、[粒子渲染](../client/particle-rendering.md)、[动画](../animation/animation.md)。

## 当前边界

只读取受版本管理的输入及生成入口，不读取运行世界、日志凭据或环境秘密。本次不新增 Provider，也不手工改写生成目录。修改后登记实际编译/Data
退出状态和生成差异，不能沿用旧一轮成功结果。

## 开发环境源码资源直读（2026-10-15）

[DevelopmentResourceUtil](../../../src/main/java/org/unitego/lobecorp/util/resource/DevelopmentResourceUtil.java) 仅在 Platform.isDevEnv() 为 true 且源码 assets 目录存在时启用。标准 Client／Data 的 run/client／run/data 工作目录向上两级定位 src/main/resources；自定义运行目录可通过 JVM 属性 lobecorp.developmentResources 指定包含 assets 的源码资源根目录。显式配置不存在时抛出异常；发行环境不读取该属性或源码目录。

- LDLib2 可编辑根目录为 src/main/resources/assets；原生 CustomResourcePack 的 ldlib2 挂载根指向 src/main/resources，使 GUI、纹理、模型和 Photon 定义走同一资源管理器。
- Photon 的开发用 FXPack 目录为 src/main/resources/fxpacks，仍使用原生发现、挂载、导出和缓存；本机 fxpack_cache 仍在 run。
- FilePath 将源码资产保存为相对游戏目录的 ./../../src/main/resources/assets/...；正式运行定义使用 file(assets/...)，依赖通过资源 ID 读取。没有旧 tutorial 工程格式或旧路径回退分支。
- EditorLayoutStore、EditorProjectStore、ResourceTabLayoutStore、UIDebuggerWindowState、DialogSizeStore 的本机状态仍指向 run 下的 ldlib2 目录，不能随 getAssetsDir 的开发重定向写进源码。

### 开发目录分类

开发环境的 AssetBrowser 与原生打开／保存文件弹窗提供 `run`、`src/main/resources` 两个独立目录入口。资源管理器初次使用原生 ldlib2 默认根时切到源码根；选择 run 后只浏览 run/client，选择 src 后只浏览源码资源目录，不将两边条目混入同一树。显式指定工作区外的目录保持原生行为。保存弹窗切换入口时保留文件名，并复用原生导航更新树根、选中项与确认操作。

`DevelopmentResourceUiUtil` 只在开发源码目录有效时增加选择器；发行环境不增加入口，也不改变默认打开、保存和资源浏览行为。原生 AssetBrowser 构造器直接使用 gamePath/ldlib2，未经过 getAssetsDir；仅重定向 getAssetsDir 无法让资源管理器显示 src，这是此前遗漏的入口。

开发资源管理器在源码包之前额外挂载 run/client/ldlib2，保留 run 中资源的运行时读取；相同资源 ID 由源码目录优先。Photon MCP 的允许目录同步包含源码 assets／fxpacks 与 run/client/ldlib2/assets、run/client/photon/fxpacks，相对路径仍默认基于源码 assets。Photon 原生 run 包目录为 photon/fxpacks，不是 ldlib2/fxpacks。本机状态目录不变，不增加每帧文件扫描或复制同步。

本次通过 IDEA／IDEA Debug 调用原生 NBT 和 Photon API 迁移 54 份文件，并复用 17 张字节完全相同的女皇纹理；额外生成 queen_star_beam 的正式定义和依赖包。当前目录与使用入口见 [女皇星束资源](../effects/queen-star-beam.md)。仅移除教程特效的废弃版本、旧导出、旧备份及迁移后副本；用户工程、独立参考特效和本机编辑器状态保留。根 resources/ 的历史参考输入未纳入这次 run 迁移。

`sourceSets.main.resources` 排除 `**/*.fxproj`、`**/*.mfxproj`、`**/*.zip`、`**/*.bbmodel`。工程文件保留在源码目录供编辑。10 个原有 `.fxpack` 已迁入[测试资源目录](../../../src/test/resources/fxpacks)，供 Photon 回归测试读取。开发环境可继续在 `src/main/resources/fxpacks` 保存新导出的包。发行 `jar` 任务排除资源根的 `fxpacks/**`，并收录 `assets` 下的散装 `.fx`、`.mfx`、材质、着色器图和纹理。配置见 [Gradle 构建脚本](../../../build.gradle.kts)。

维护要点：不能仅替换 getAssetsDir，也要同步资源包根、相对路径和本机状态存储。模型的 asset／assetJson 是 UTF-8 字节数组，仅扫描 NBT 字符串会漏掉模型内部引用；迁移必须同时更新结构化材质依赖与内嵌 JSON，并用原生 NBT 回读核对。资源新增后如需新命名空间／新包发现，沿原生资源重载生命周期处理，不在每帧扫描磁盘。

### 源资源包装与原始文件同目录（2026-10-16）

能明确对应原始 PNG、模型或着色器文件的包装资源，与原文件放在同一目录，按实际引用确定位置。新增同类包装沿用此规则，原始资源 ID 保持稳定；迁移时备份原文件，并同步资源目录 provider、工程中的路径和内嵌 asset／assetJson 引用。

当前 14 份女皇纹理材质包装均位于 assets/lobecorp/textures/particle/the_queen_of_hatred，与各自 PNG 并排；原有 13 份之外新增 laser_tail.material.nbt，对应同目录 laser_tail.png。例如 [particle.material.nbt](../../../src/main/resources/assets/lobecorp/textures/particle/the_queen_of_hatred/particle.material.nbt) 对应同目录 particle.png。counterattack 的 OBJ、lcmodel.json 和 mfxproj 原已同目录。ShaderGraph 是原始图资产，material.meta.nbt 是资源管理器配置；这两类按各自用途保存。

本轮只读检查 64 份当前源资产后，确认实际改动为 13 份包装移动、五个工程的九处材质路径，以及 material.meta.nbt 的两个 provider 目录。保留原包装字节、PNG 内容、显示名称和用户工程其他数据，使用原生 NBT 按原压缩格式保存并回读；运行定义与依赖包继续由原生导出器生成。备份见迁移记录（历史引用，当前工作区缺失：`../../backups/queen-arcana-star-sprites-20261016-012856/README.md`）。
