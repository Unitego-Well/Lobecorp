# 多仓库开发与整合依赖

`Lobecorp` 提供正式整合内容，要求同时安装下列五个模块，负责跨模块联动及后巷深夜清扫，并保留集成测试和 Bench。五个业务仓库各自拥有 Gradle Wrapper、NeoForge 入口、Mod 元数据、版本、测试和 Git 历史。仓库名不是游戏内的注册前缀。普通迁跃锚、罐装脑啡肽、迁跃数据组件及裂隙网络统一归 `containment`。共享战斗属性、文本样式与文本粒子归 `seed_of_light`。这些标识没有旧名映射，升级前请备份，旧物品、锚点和属性数据可能丢失。

| 仓库 | Mod ID | 首次迁移提交 | 当前范围 |
|---|---|---|---|
| `SeedOfLight` | `seed_of_light` | `038fefc` | 四色承伤、阵营与战斗记忆、联动事件、可选设施服务、骨架采样、渲染和可选 Photon 后端 |
| `EGO-Abnormalities` | `ego_abnormalities` | `5a93a79` | 85 份档案及实体、68 个常规工作方案、17 个工具方案，训练兔兔和憎恶皇后使用原模型 |
| `EGO-Curios` | `ego_curios` | `a29501d` | 72 件饰品、14 种槽位、工作与治疗效果、条件属性及装备联动 |
| `EGO-Equipment` | `ego_equipment` | `c27f38d` | 69 件武器、24 个主动动作入口、63 套整甲及研发蓝图 |
| `Containment` | `containment` | `c7500d0` | 门组、设施与员工、工作、工具、提取与封存、研究制作、俯视指挥和设施恢复 |

整甲仅使用装备模块提供的 Curios 功能主槽 `ego_equipment_suit`，不迁移旧槽内容。饰品通过光之种的 `QueryActiveSuitEvent` 查询生效套装，由装备模块校验主槽、启用状态和当前美德要求。两者都保留 63 个 `*_suit` ID 和对应蓝图。旧胸甲、护腿和靴子不再注册，升级前请备份旧档。装备栏、背包或容器中的旧物品可能丢失，分件蓝图不会转换成整甲。

## 构建与运行

- JDK 25、Minecraft 26.1.2、NeoForge 26.1.2.130。各项目分别执行 `./gradlew classes test`。独立运行入口为 `runClient` 和 `runServer`，运行目录互不共享。开发机上 Windows 命令使用 `./gradlew.bat`。
- 四个业务项目唯一的内部生产依赖为 `org.unitego:SeedOfLight:0.1.9`，只导入 `org.unitego.seedoflight.api` 下的公共接口。异想体、装备、饰品使用 GeckoLib 5.5.3，装备与饰品另需 Curios 15.0.0。前置对 GeckoLib、Curios、Photon 和 LDLib2 均仅编译期引用；收容客户端需要 GeckoLib，专用服务端不加载模型。Gradle 在同级找不到前置源码时，需先发布前置到可访问的 Maven 仓库，例如本机的 `publishToMavenLocal`。尚未发布远程制品。
- [复合构建](../../settings.gradle.kts)默认纳入已检出的同级工程。整合端在客户端和服务端均声明五个必需依赖，缺项时由 NeoForge 拒绝加载。缺少同级源码时需要提供相应制品。真正的隔离测试在各独立工程内运行。
- `./gradlew verifyModProjects test verifyGeneratedResources verifyBenchSelectionContracts` 校验独立测试、联合测试、旧工程 DataGen 输出及基准场景。`verifyModProjects` 只调度本地已纳入复合构建的工程。五个同级仓库齐全时还执行 `runMigrationAudit` 和 `runVerifyModExports`，分别检查源码归属和历史资源，缺少同级检出时不执行这两项。单独复查可运行 `./gradlew runMigrationAudit runVerifyModExports`。
- 获得游戏验证授权后，执行 `./tools/VerifyIndependentMods.ps1 -Suite Worlds -Offline`。仅此模式会启动独立无头世界，先测前置和收容，再测五模组。测试只验证当前格式的世界重载和组合联动，不提供旧世界导入入口。

- `./tools/VerifyIndependentMods.ps1 -Suite Clients -Offline` 仅在获得客户端授权后运行。前置加收容、五模组各启动一次独立隐藏客户端。使用 `Containment` 的 `src/clientSmoke` 测试模组和原版测试世界入口，不加载旧宿主或用户存档。日志位于收容工程的 `build/client-smoke/<批次>-<组合>/game/logs`。默认 `All` 不包含 `Clients`、`Worlds`、`Photon`。
- `./tools/VerifyIndependentMods.ps1 -Suite Peers -Offline` 单独运行双人专用服回归，不在 `All` 中执行。须先接受 Minecraft EULA 并授权隔离服务器和隐藏客户端。Windows PowerShell 7 下以 `JAVA_HOME` 指定 JDK 25。脚本在收容工程的 `build/server-smoke` 下为最小与完整组合分别准备专用服和两个隐藏客户端，检查仅监听本机、独立班次、员工名单与退出。未使用在线服务或正式存档。
- 原工程仍需兼容没有其他检出的任务工作树。默认构建不解析独立仓库。联合模式从 `SeedOfLight` 加载原战斗数据包内的 Java 类，整合侧排除同包副本；测试也不能声明在该包中。旧事件入口、游戏对象和存档只有一个注册者。

## 当前设施与世界边界

收容模块唯一注册核心方块和方块实体 `containment:containment_core`，员工、工具交互、跨区块门清理和补发均通过收容模块处理。主仓保留主管档案面板、整合自定义代理、裂隙表现、后巷维度及其固定入口。普通迁跃锚由收容模块提供。

现行整合设施账本的键为 `containment:integrated_facilities`，标本活体身份为 `containment:specimen`。收容模块按现行字段核对主管、单位、核心位置、身份和当班进度。账本读回不意味着方块已加载。没有匹配的核心，不能仅凭账本记录重复发放或认领标本。新核心使用收容模块当前的保存格式。

不提供旧 ID 映射。旧 `lobecorp` 核心及其方块实体无法自动加载，迁移中的标本（`RELOCATING`）、旧站点绑定与在途特殊事件也不做跨格式转换。字段样本核对和已有开发档新核心放置、保存、重开验证分别覆盖不同的行为，均不代表旧世界可以自动恢复。

## 整合调用与独立运行

整合项目的 `ModContributions` 固定使用 `IndependentMods`。光之种统一提供战斗数据类型、阵营判定、共享目标、固定防御计算和枪口速度采样。整合端保留等级、套装、模型锚点和受击记忆生命周期。业务仓库通过光之种约定交换事实，不在彼此的类路径中解析内部类。

| 整合调用方 | 光之种公共入口 | 归属 |
|---|---|---|
| `CombatUtil`、`LcDamageContext` | `CombatTargeting`、`CombatResources.mitigate` | 光之种判断盟友、友伤、同组目标及抗性和固定防御。整合项目保留套装、危险等级与受击记忆的原生命周期 |
| `HordeCommand`、`EncounterCommand`、`SweeperAi`、`HordePresenceUtil`、`HordeInstance` | `HordeSamplingUtil`、`HordeFormation` | 共用折点、地面速度、走廊边界和潮头潮尾站程。事件所有权由当前运行路径决定 |
| `SolemnMuzzleParticles` | `MuzzleSpray.velocities` | 共用喷射方向。整合端使用枪口和枪膛定位点，独立装备按射击手和朝向定位 |
| `LcDebugUtil` | `DevelopmentLog.configure` | 合装时复用原命令，独立版由光之种注册 `/lobecorp debug`。技能、动画、附着三类日志只在开发进程生效 |
| 工作奖励、研究蓝图、武器修正 | `WorkCompletedEvent`、`QueryBlueprintsEvent`、`EquipmentDamageEvent` | 收容发起工作，异想体提供方案，饰品和装备按已安装内容响应。整合端负责把旧工作、研发及伤害入口接入这些事件 |

独立收容通过 `CommandSkills.Lookup` 为监守者提供音爆指令，通过 `RemainsRenderer.registerModel` 为清道夫注册专属倒卧网格、贴图和发光遮罩。整合端 `EntityCorpse` 通过 `ModContributions.restingRemains` 调用光之种的静止判定。实体类型、战区保护和重组归属由业务模块维护。指挥令牌、可用性、距离和目标检查留在服务端。


## 数据包和 Java API

这些扩展点由 `org.unitego.seedoflight.api.containment` 提供。Java 默认值每次服务器重载重新收集，不在静态字段持有世界。资源按同 ID 覆盖，不按同种异想体替换其他作者的不同规则。未安装物品不参与随机抽取；缺少产物或任一材料的蓝图不可用。无档案提供者时没有内置档案、礼物或蓝图。

| 扩展点 | 用途 |
|---|---|
| `GatherAbnormalitiesEvent` | 注册带工作产量、礼物和蓝图的 `Profile` |
| `GatherWorkProgramsEvent` | 注册有序研究阶段、工作类型、基础概率和每箱收益；工具型档案不自动产箱 |
| `GatherToolProgramsEvent` | 分别注册工具方案和效果回调。`tool_programs` 数据包覆盖方案，效果只接受约定的工具模式 |
| `WorkRisk`、`WorkIncidentEvent` | 定义反击值、计数和出逃条件。Java 可取消默认反击，实体提供者响应出逃与重新收容 |
| `FacilityRules.Configure` | 配置招募、兑换、提取、回响掉落、能源转化、融毁及冷却。`data/lobecorp/containment/facility_rules/default.json` 优先于 Java 默认规则 |
| `CombatResources.prepare` | 生成一次性 CombatHit。近战使用 applyTo，直接攻击使用 hurt，同一伤害容器进入 Pre 后才扣盾和资源 |
| `WorkModifiersEvent`、`ResourceDamageEvent` | 按会话修正工作速度与成功率，在扣除理智或灵魂前修正数值 |
| `EmployeeEquipmentEvent` | 主管潜行与员工交互时由安装的装备提供者处理整甲交换 |
| `FacilityService.find(server)` | 获取独立设施服务；收容未安装或旧工程在场时返回空，避免重复写账 |
| `GatherWorkRewardsEvent` | 按 ID 注册 `WorkReward` 或 `Handler`；后者可检查工作实体、维度、类型及结算结果，自定义物品栈 |
| `WorkCompletedEvent.post` | 工作成功且结算完成后调用，投递由工作发起方负责，不为中途离开或重复结算发奖 |
| `GatherBlueprintsEvent` | 注册 `ResearchBlueprint`，声明能量、材料、产物、解锁档案阶段 |
| `QueryBlueprintsEvent.lookup` | 获取服务端当前蓝图快照；[研发台展示](../../src/main/java/org/unitego/lobecorp/network/containment/StationRows.java)和[实际制作](../../src/main/java/org/unitego/lobecorp/world/containment/room/FacilityStations.java)共同通过 `availableBlueprints` 查询 |

`data/ego_abnormalities/containment/work_rewards/der_freischutz.json` 替换对应默认工作礼物，`chance` 为零时关闭同 ID 的 Java 规则。`work_type` 可省略。每个池按剩余有效条目的权重抽取一个，`count` 不能超过物品的堆叠上限。

```json
{
  "abnormality": "ego_abnormalities:der_freischutz",
  "minimum_positive_ratio": 0.5,
  "chance": 0.05,
  "rewards": [{"item": "ego_curios:magic_bullet_curios", "count": 1, "weight": 1}]
}
```

`data/lobecorp/containment/blueprints/magic_bullet_weapon.json` 控制对应蓝图。新增蓝图必须指定可到达的 `stage`，旧蓝图省略该字段时沿用既有解锁记录。`enabled: false` 禁用一张蓝图。

```json
{
  "abnormality": "ego_abnormalities:der_freischutz",
  "output": "lobecorp:magic_bullet_weapon",
  "energy": 48,
  "ingredients": [{"item": "minecraft:copper_ingot", "count": 8}],
  "stage": "ego_abnormalities:der_freischutz/escape_weapons"
}
```

复杂逻辑可以在 Mod 构造期间向 `NeoForge.EVENT_BUS` 注册，例如：

```java
NeoForge.EVENT_BUS.addListener((GatherWorkRewardsEvent event) -> {
    event.register(Identifier.parse("example:weekday_gift"), Identifier.parse("example:orchid"), (work, output) -> {
        if (work.worker().isAlive() && work.positiveRatio() >= 0.9) {
            output.accept(new ItemStack(Items.AMETHYST_SHARD, 2));
        }
    });
});
```

魔弹联动使用 `org.unitego.seedoflight.api.combat.EquipmentDamageEvent`。饰品仓库仅在装备 Mod 在场时订阅；检查实际武器 ID 与佩戴情况后提高 3 点。整合模式移除了同一加成的本地组件，[组合测试](../../src/assemblyTest/java/org/unitego/lobecorp/integration/IndependentModsTest.java)同时检查缺席、未佩戴、其他武器和重复加成。

## 独立设施服务与无旧宿主测试

`FacilityService` 的调用方只需依赖前置。设施首次创建后，站点要保存设施 UUID。每个 `Assignment` 固定设施、单元、标本占用版本、物种和工作类型。调用方通过 `Site.validate` 提供服务端房间判定和授权；它不是客户端可提交的成功标记。

`data/example/containment/work_programs/orchid.json` 对应 `example:orchid`，可独立于内置异想体提供。工作类型与阶段使用完整 ID。以下示例与 `GatherWorkProgramsEvent.register` 共享 `WorkProgram` 契约：

```json
{
  "boxes": 10,
  "preferences": {"example:study": 0.75},
  "energy_per_box": 2,
  "points_per_box": 1,
  "research_stages": [{"id": "example:observe", "points": 4, "blueprints": ["example:crystal"]}]
}
```

工作者与单元各自独占任务。暂停不推进，提前离开只计已产箱格，标本换代、取消或成功重载不再结算旧任务。独立台账 `containment:facilities` 保存主管、能源、研究点和解锁记录。制作时比较当前配方与调用方先前取得的报价，材料、余额或产物空间不足均不扣费。

有五个同级检出时，Windows 可运行 `./tools/VerifyIndependentMods.ps1 -Offline` 依次验证缺少单个提供者、全部提供者、魔弹双模组和整合构建。首次联网解析依赖时去掉 `-Offline`。`-Suite Providers`、`-Suite Pair`、`-Suite Integration` 可分别选择组合。每次 Gradle 调用都会更新同一测试宿主的测试报告，最终报告只包含该宿主最后一次结果。

手工复核时从整合仓库运行以下任务。第一条以 `Containment` 为测试宿主，第二条以 `EGO-Curios` 为测试宿主，均不加载 `lobecorp`。`testModCoordinates` 和 `pairEquipment` 只接入测试运行类路径，不是生产依赖。删除某个坐标可复核缺少该提供者时的行为；去掉整个属性即为前置加收容的独立测试。

```powershell
./gradlew.bat '-PtestModCoordinates=org.unitego:EGO-Abnormalities:0.1.8,org.unitego:EGO-Curios:0.1.6,org.unitego:EGO-Equipment:0.1.6' :Containment:test
./gradlew.bat -PpairEquipment=true :EGO-Curios:test
```

## 独立收容站点

`Containment 0.1.11` 复用原注册 ID，独立提供收容核心、气密门、两种大型门组、单向观测窗、门控节点、抑止器、报警灯、连接器、工作终端、总控台、档案终端和研发台。各站点使用 `FacilityService`。服务端按主管、距离、方块身份、连接与标本版本、班次和当前报价校验。成功重载会丢弃旧面板与工作队列。

`FacilityRules` 和 `ChallengeRules` 接受 `loot_table` 或 Java 的 `withLootTable`，在突破标本被镇压或挑战参与者死亡时按实体战利品表附加掉落。省略时仍用 `echo_shards`，指定表时不叠加或兜底发碎片。

按 `Containment` 仓库 README 的玩家操作在新世界验证。独立房间以核心朝向为入口，检查封闭空间、气密门上下半部与内外通路。房间内的活体按真实实体类型 ID 匹配工作方案。门外预约最多保留 600 刻，等待和开门暂停期间不推进。岗位绑定只读取已加载区块。拆除最后一个核心会失去站点访问账本的入口。

独立版可在总控台招募员工，在终端派遣。`R` 对应四类工作互动，`K` 开关俯视指挥，`Shift+K` 打开快捷面板。指挥家与员工派遣互斥。普通方案的 `risk` 字段支持 `counter`、`escapable`、`retaliation` 和 `rating`。工具在 `data/<命名空间>/containment/tool_programs/<实体路径>.json` 定义，模式为 `INSTANT`、`CHANNELLED` 或 `BORROWED`。具体例子与实机操作步骤见 `Containment` 仓库 README。旧宿主同装时不重复注册员工、按键、网络载荷、工具执行器和单独的设施服务。

收容只使用本模块现行设施账本。旧设施的主管、余额、档案、活体和休眠卵不会自动导入。站点绑定必须包含单元 UUID，旧坐标或旧活体标识不能作为认领凭证。

整合端保留后巷维度 `lobecorp:city/backstreets/midnight_cleanup` 和深宵固定锚。将 `LOBE_BACKSTREETS_WORLD` 指向可恢复的已有开发档，运行 `./gradlew runtimeTest --tests "*BackstreetsHostTest"`，核对无燃料拒绝、进出各耗一罐、固定目的地及返回点清空。测试服会保存世界，测试前保留开发档原状并在结束后恢复。整甲测试使用 `LOBE_SUIT_WORLD` 和 `SuitHostTest`。

整合服可将 `LOBE_MARCH_WORLD` 设为已有基准档目录，用 `./gradlew -PcodeTestsOnly=false test --tests "*MarchHostTest"` 核对正式桥、两名模拟玩家、目标分配、实体受击、快照和清场。整合服沿用宿主的事件循环，独立收容由 `ChallengeWaves` 提供行军启停和成员归属查询。两个入口分别验收。

已有完整双端开发组可使用 `tools/RunLocalPeers.ps1 -March -Batch <批次> -Port <原端口>`。先编译当前收容主源集和 clientSmoke 源集，确保各依赖 JAR 与开发组的类路径一致。该模式只读取已有启动参数，检查回环监听、隐藏窗口和原有世界，不写启动配置。两端用正式报文各重发一次攻击，共用服务端成员身份，须同时收到同一实体和行军掩码。测试模组放在自己的包中，和正式模组使用同一 Java 包会在模块解析阶段失败。

## 迁移边界

光之种的空间、碰撞、动画和群体算法从第 60 阶段起由 Lib 正式源码维护。整合端通过正式接口调用已迁移的能力。`java tools/MigrationAudit.java` 检查[功能归属](migration-matrix.md)、独立源码导入与旧生成目录残留。在联调仓执行 `java -cp <Gson-JAR> tools/VerifyModExports.java`，用 JDK 25、Gson 2.13.2 在 `build/mod-exports-*` 重跑历史资源导出，检查目标缺项、内容偏差和重复归属。只对 JSON、GLSL 和 mcmeta 忽略 CRLF 差异；不写兄弟仓，不删除额外资源。

[资源拆分工具](../../tools/ExportModResources.java)以原工程已经生成的目录、模型、标签及语言文件和现有 GeckoLib 素材为输入。光之种、异想体、装备、饰品和收容自有的新增译文分别维护在各仓的 `src/lang/<locale>.properties`，导出时按键名排序追加，遇到与整合来源重复的键会报错。属性修饰符使用 `attribute.modifier.<命名空间>.<路径>`，路径中的斜杠转为点，例如 `lobecorp:virtue/justice` 对应 `attribute.modifier.lobecorp.virtue.justice`。迁移整甲时同步核对 `attribute.modifier.lobecorp.<名称>_suit_bonus` 与当前修饰符 ID。使用 JDK 25、Gson 2.13.2 运行 `java -cp <Gson-JAR> tools/ExportModResources.java build/<新目录>`，只写全新目录，再审核并按仓库归属同步。保留 9 件武器的手持显示配置、两套整甲和四件饰品的穿戴素材。28 件武器、60 件饰品和 61 套整甲尚缺图标。导出保留原始模型路径并列出缺图，补齐源图后重新导出。字节比对只验证导出一致性，源图是否齐全还需核对缺图清单。

独立运行不等于旧工程玩法等价。单选实现 `CommandSkills` 的成员时在指挥家右侧显示技能；女皇接入三阶段技能决策和台词，见[实体技能](../systems/entities/entity-skills.md#独立模组技能边界)。收容已独立提供[档案挑战与融毁考验](../systems/encounters/containment.md#独立设施挑战)。现行门体、报警、休眠与复活状态按身份恢复，转移中的标本只接回原实体。野生槽和卵壳按原身份核验。合装时保留原事件账本和专属整合演出。

当前补发记录随设施账户持久化。目标区块加载后复核凭证与版本，按确定的掉落 UUID 跨维度查重，投放失败时保留待发记录。

Rendering 属于光之种 Lib，不单独建立 Mod、仓库或业务依赖。通用动画采样、玩家骨架、空间计算和着色器接口由 Lib 提供。业务仓维护专属素材、动作、目标和结算。需要 GeckoLib 的采样入口由安装它的消费者主动调用，客户端适配器不由服务端注册。

独立背饰通过佩戴者附件驱动六条触手。客户端和服务端共用光之种的骨架和 CCD 解算。服务端仅在第 12–15 刻结算，每刻最多四段扫掠，使用 0.15 格宽的末端，不以索敌距离直接判定命中。装备以原主手物品栈绑定逐刻追击，拟态和以爱与恨之名采用服务端连段时钟。

`PlayerClips` 与 `PlayerPoses` 分别负责左右手采样和模型映射。装备以栈身份、物理手、开始时间和攻速同步动作。服务端按原始骨架上的持物挂点计算轨迹，拟态和杖击每个窗口分别最多取五点、四点，复用同一 `HitboxSweep` 查询候选目标。推击仍走短距分支。`FirstPersonHands` 在第一人称动画期间用独立玩家模型提交手臂与物品，地图跟随实际握持手，瞄准镜保留原版。背饰按当前渲染快照提交一次，未播放手部动作时由原版绘制手和物品。

[切割体](../systems/client/sdf-volumes.md#独立光之种接口)可由外部渲染器接管。未接管时按资源包特效、基础轮廓的顺序回退。`./tools/VerifyIndependentMods.ps1 -Suite Photon -Offline` 使用独立隐藏客户端验证 Photon 26.1.2.12、LDLib2 26.1.2.49 和 KilaGraph 26.1.0.18 的原生特效入口。[独立群体管线](../systems/encounters/horde-rendering-implementation.md#独立光之种接口)支持原生 GPU 批量绘制。旧编辑器、命名时间轴和 Iris 专用路径不在这一接口内。保留旧项目，独立运行和旧项目联合运行分别验证。
