# Photon 可视化原生区段与轻量桥接设计

核对日期：2026-11-30。锁定 Photon 版本：`26.1.2.11`。本记录合并工作区资产清点与 GPT-6.2 Astra 只读架构会诊，尚未实施。

## 一、核心结论与前置事实

**资产决定区段、切换、循环和退场；Java 决定哪个实例、何时接收命令及本次播放参数。** 每个实例共用一个原生 `TimelinePlayer`，不新增第二个阶段播放器。命名动画中的并行混合、动态子实例和粒子运行增强不随三段演出迁移而删除。

1. `src/main/resources/assets/lobecorp/fx/prototypes/spacetime_rift.fxproj` 与 `src/main/resources/assets/lobecorp/fx/prototypes/spacetime_rift.fx` 各有三个对象，均未序列化 `timeline`，因此 Sections、主轨、Marker 均为零。编辑器没有区段可显示，不是界面隐藏。
2. `src/main/java/org/unitego/lobecorp/client/photon/playback/SpacetimeRiftEffect.java:26` 只复制对象，`:28` 将源 `Timeline` 引用直接传给新 `FXData`，没有为实例克隆独立时间线。`src/main/java/org/unitego/lobecorp/client/photon/playback/SpacetimeRiftPlayback.java:39` 随后向该时间线注入区段。直接补资产可能改写共享时间线或叠出重复区段；**资产、独立时间线克隆路径和代码注入逻辑必须同阶段迁移**。

## 二、资产清点：52 份工作区资产与 2 份测试包导出

裂隙两份资产均无 Timeline；`src/main/java/org/unitego/lobecorp/client/photon/playback/SpacetimeRiftPhases.java:29` 按参数注入可选 `open`、可选 `hold`、必有的 `close` 释放段，并用末尾 `closed` Signal 确保内容终点晚于释放起点。

女皇 50 份资产位于 `src/main/resources/assets/lobecorp/fx/the_queen_of_hatred/`。每行同时覆盖 `.fxproj` 与 `.fx`，单列后缀者除外。主时间轴 Marker 均为 0；阶段标签指 `lobecorp_stage_show`，子轨指 `lobecorp_child_animation`，周期数统计启用标记：R 为旋转，L 为生命周期模块；零不代表没有序列化周期字段。

| 文件 | Sections / 主轨 | 阶段标签 / 命名动画 | 子生成器 / 子轨 | 启用周期 |
| --- | ---: | ---: | ---: | --- |
| `accumulate_light_ball` | 0 / 0 | 0 / 2 | 0 / 0 | L1 |
| `accumulate_particle` | 0 / 0 | 0 / 2 | 0 / 0 | 0 |
| `laser_spell` | 0 / 6 | 0 / 15 | 6 / 25 | 0 |
| `magic_circle` | 0 / 0 | 0 / 2 | 0 / 0 | R1、L2 |
| `magic_circle2` | 0 / 0 | 0 / 2 | 0 / 0 | R1、L1 |
| `magic_circle3` | 0 / 0 | 0 / 2 | 0 / 0 | R3、L2 |
| `queen_arcana_beam` | 0 / 35 | 0 / 1 | 5 / 0 | 0 |
| `queen_arcana_cast.fxproj` | 3 / 14 | 1 / 3 | 0 / 0 | R1 |
| `queen_arcana_cast.fx` | 0 / 0 | 1 / 3 | 0 / 0 | 0 |
| `queen_astral_step` | 0 / 0 | 0 / 0 | 0 / 0 | R3、L3 |
| `queen_cataclysm_beam` | 0 / 0 | 1 / 3 | 0 / 0 | R3、L3 |
| `queen_convergent_collapse` | 0 / 0 | 1 / 3 | 0 / 0 | R3、L3 |
| `queen_hatred_rupture` | 0 / 0 | 0 / 0 | 0 / 0 | R2、L2 |
| `queen_helix_cataclysm` | 0 / 0 | 1 / 3 | 0 / 0 | R4、L4 |
| `queen_laser_mesh` | 0 / 0 | 0 / 0 | 0 / 0 | 0 |
| `queen_magic_star` | 0 / 0 | 0 / 0 | 0 / 0 | R3、L3 |
| `queen_phase_corrosion` | 0 / 0 | 0 / 0 | 0 / 0 | R3、L3 |
| `queen_rampage_charge` | 0 / 0 | 1 / 3 | 0 / 0 | R3、L3 |
| `queen_ravenous_bite` | 0 / 0 | 0 / 0 | 0 / 0 | R3、L3 |
| `queen_repel_nova` | 0 / 0 | 0 / 0 | 0 / 0 | R2、L2 |
| `queen_retribution_pillar` | 0 / 0 | 0 / 0 | 0 / 0 | R4、L4 |
| `queen_serpent_tail_whip` | 0 / 0 | 0 / 0 | 0 / 0 | R2、L2 |
| `queen_star_beam` | 0 / 35 | 0 / 1 | 6 / 0 | 0 |
| `queen_star_slash` | 0 / 0 | 0 / 0 | 0 / 0 | R2、L2 |
| `queen_starfall_canopy` | 0 / 0 | 0 / 0 | 0 / 0 | R3、L3 |
| `star_beam_spell` | 0 / 3 | 0 / 9 | 3 / 13 | 0 |

`queen_arcana_cast.fxproj` 有 `enter@0`、`loop@8`、`exit@28`，主轨为 7 Control、6 Animation、1 Signal；同名 `.fx` 整个主 Timeline 缺失，仍保留命名三段。工程 NBT 的 `loop.repeat` 原值为 `-1`，与评审中的 `repeat=0` 口径不同，必须对照锁定版读写回环复核。运行端仍扫描命名阶段，见 `src/main/java/org/unitego/lobecorp/client/photon/runtime/QueenSkillEffects.java:408`。`accumulate_particle`、`queen_arcana_beam`、`queen_star_beam` 的工程和导出，以及 `queen_arcana_cast.fx` 均有周期字段但未启用。

- **父工程**：`laser_spell` 主轨为 6 Activator；命名层有 25 Activator、25 子轨。`charge_start/end` 各编排 5 个子调用，`laser_start/end` 各编排 2 个。确认依赖动态生成、并行编排、`INDEPENDENT`、`HOLD` 和参数转发；未证明依赖同属性优先级或加乘混合。见 `docs/systems/effects/laser-spell.md:36`、`docs/systems/effects/laser-spell.md:45` 和 `docs/systems/effects/laser-spell.md:56`。
- **叶子工程**：三个 `magic_circle*` 与 `accumulate_light_ball` 的 `expand/fade` 各用一条 Animation；`accumulate_particle` 两段各用一条 Activator。均无主轨、阶段标签或子生成器。`accumulate_light_ball` 不是父工程引用的 `light_ball`。
- **测试包**：`src/test/resources/fxpacks/laser.fxpack` 中的 `assets/lobecorp/fx/the_queen_of_hatred/laser.fx` 有 1 个子生成器、`laser_start/end` 两个命名动画，分别有 3/3 条旧模型动画轨；`src/test/resources/fxpacks/light_ball.fxpack` 的对应包内 `light_ball.fx` 有 5 个子生成器、`light_ball_start/end/burst` 三个命名动画，分别有 3/2/3 条旧模型动画轨。两者均无主轨、Sections、阶段标签、子动画轨或已启用周期。主资源未找到对应独立工程或导出，测试包证据不代表运行资源已装载。

## 三、可视化原生区段资产契约与校验

使用原生 `SectionStrip` 的 Sections 行编辑，不新增命名动画或自定义 Track。

| 项 | 契约 |
| --- | --- |
| 命名 | `enter/loop/exit` 是制作约定；裂隙可保留 `open/hold/close`。释放目标读取 `timeline.releaseSection()`，不硬编码退场名。 |
| 进场与循环 | 进场 `repeat=1, then=LINEAR`；无限维持使用锁定版 `FOREVER`。会诊中 `repeat=0` 的设计口径不可当成已确认的 NBT 值，须先解决与实测 `-1` 的差异。`GOTO` 目标必须存在。 |
| 释放 | 释放段 `then=END`，以 `release.section` 绑定。`timing=now` 在下个 tick 生效；`section_end` 在当前轮末生效。 |
| 内容终点 | 末段起点必须严格小于未静音内容终点；必要时加未静音末尾 Signal 哨兵。业务监听器不得把哨兵当成服务端结算事件。 |
| Control | `DRAIN` 决定离开 Clip 后如何排空；`AUTO/RESTART` 决定接缝行为。持续对象要跨缝不重置，应让同一 Clip 覆盖接缝并选 `AUTO`。 |

拟新增只读 `PhotonSectionContract`：校验名称非空且唯一、起点有限非负且不重合、`GOTO` 和 release 引用存在、末有效段有内容、业务必需角色齐备。MCP 提交前与导出、加载共同调用同一套规则。

普通无分段 FX 走原生播放；仅明确登记的旧资产走旧适配器并报告资源 ID。**有区段但校验失败时，拒绝使用无效数据，不静默重建、不覆盖工程、不修改缓存定义。**

## 四、轻量 Java 桥接与释放态

- `SectionedEffectHandle` 使用普通 `final class`、接口或枚举，不用 `record`。提供 `sectionNames()`、`currentSection()`、`completedPasses()`、`state()`、`advance()`、`queue(String)`、`jumpTo(String)`、`requestExit()`、`forceClose()`。直接读取原生时钟；`requestExit()` 与自由切段分离，是不可逆的业务退出，只执行一次 `destroy(false)`。
- `SectionedEffectManager` 分开维护可接命令索引和尾部跟踪集合。退出即移出命令索引，旧实例留在尾部集合直到排空；同键新实例不得覆盖旧尾部。网络保留业务事件与实例代次、起始 tick，旧代次不得终止新实例。`setRate` 调整整实例速率，不替代 emit 前对私有时间线的局部适配。
- `PhotonGeoEffect` 采用 `READY` / `ACTIVE` / `EXITING` / `DRAINING` / `FINISHED` 五个生命周期态，`CLOSED` 表示显式关闭后的终态。先查世界、租约代次与宿主；分别观察 `sections().isReleased()`、`runtime.isReleasing()`、`runtime.isFinished()`、`runtime.isTracked()`，区分段内退场、残余排空与自然结束，不以任一标记单独推断全部状态。
- 现有 `isAlive()` 会因 `stopped` 或 `!runtime.isValid()` 提前变假，`stop(false)` 又立即置 `stopped`。不得以 `!isValid()` 或 `!canAcceptCommands()` 单独触发 `forceClose()`；仅在明确强制清理或宿主/租约失效时走对应关闭路径。`restart()` 仅允许明确走过 `stopForReuse` 且租约仍归自身的实例，禁止复活 `EXITING/DRAINING`。见 `src/main/java/org/unitego/lobecorp/client/photon/runtime/PhotonGeoEffect.java:66`、`src/main/java/org/unitego/lobecorp/client/photon/runtime/PhotonGeoEffect.java:72`。
- `src/main/java/org/unitego/lobecorp/mixin/photon/runtime/client/FXRuntimeMixin.java:129` 在 `destroy` 头部关闭命名运行时。依赖旧命名贡献的资源需先迁贡献或暂走旧路径，不能假定原生 release 会保住命名贡献。

## 五、实施顺序、动态时长与验证门槛

| 步骤 | 文件与交付 |
| --- | --- |
| 1 | `src/main/java/org/unitego/lobecorp/client/photon/runtime/PhotonGeoEffect.java`、`src/main/java/org/unitego/lobecorp/client/photon/runtime/QueenSkillEffects.java`：修复释放态与调用方清理判据。 |
| 2 | 拟新建 `src/main/java/org/unitego/lobecorp/client/photon/playback/SectionedEffectHandle.java`、`src/main/java/org/unitego/lobecorp/client/photon/playback/SectionedEffectManager.java`、`src/main/java/org/unitego/lobecorp/util/photon/playback/PhotonSectionContract.java`：统一入口、所有权和校验。 |
| 3 | `src/main/java/org/unitego/lobecorp/util/photon/editor/automation/PhotonEffectEditUtil.java`、`src/main/java/org/unitego/lobecorp/util/photon/editor/PhotonEditorProjectGuardUtil.java`：接入 MCP 和导出、加载校验，保留旧资产兼容。 |
| 4 | `src/main/java/org/unitego/lobecorp/client/photon/playback/SpacetimeRiftEffect.java`、`src/main/java/org/unitego/lobecorp/client/photon/playback/SpacetimeRiftPhases.java`、`src/main/java/org/unitego/lobecorp/client/photon/playback/SpacetimeRiftPlayback.java`、`src/main/java/org/unitego/lobecorp/client/photon/playback/WarpAnchorRiftPlayback.java`：改为实例私有时间线，取消默认代码注入。 |
| 5 | `src/main/resources/assets/lobecorp/fx/prototypes/spacetime_rift.fxproj`、`src/main/resources/assets/lobecorp/fx/prototypes/spacetime_rift.fx`：制作可视化区段，解码比对工程与导出。与第 4 步同阶段交付，不能先单独发布资产。 |
| 6 | 逐资产退出 `lobecorp_stage_show` / `PhotonEffectPhasePlan` / `PhotonEffectPlayback` 的重复阶段路径；保留仍有调用方的控制器、生成器与子轨道。 |

**裂隙时长**：默认完全采用美术时间线。显式传入开合时长时，仅在 emit 前映射实例私有副本中的有限区间；未来若新增动画键、音频或 Control Clip，须同步映射相关项，否则拒绝动态覆盖。零时长不创建同起点空段。27t 制作基准仅用于已有演出映射，粒子寿命时钟和连续材质时间不得随 Section 回绕或被错误缩放。

**下一轮最小验证**：只编译、不打包（`.\gradlew.bat compileJava compileTestJava`）；定向运行 `PhotonGeoEffectTest`、`SpacetimeRiftPhasesTest`、`PhotonTimelineProgramTest`，新增 `PhotonSectionContractTest`。覆盖柔和释放与排空、旧代次隔离、无效契约拒绝、共享定义不变，以及工程与导出一致。核心验收：**修改资产默认区段，不改 Java 即可改变默认播放节奏**。本轮仅留档，未运行编译、测试或客户端。

## 第 1 步实施与验证记录

- `PhotonGeoEffect` 分离命令资格、退场和排空，软停止只请求一次；仅显式预热停止可重启。`QueenSkillEffects` 将释放中的绑定实例移到世界跟踪列表，保留旧命名退场与世界卸载清理。
- `SectionedEffectHandle` 直接使用原生区段控制器；`SectionedEffectManager` 分开跟踪命令目标和尾部，以匹配实例防止旧命令影响同键替换实例。
- `PhotonSectionContract` 在原生未静音时长上校验起点、跳转、释放及必需区段；编辑自动化和工程守卫共用该校验，保留原有往返检查和未知扩展保护。
- 初次构建因默认 JDK 21 不满足 BenchMod 插件要求而停止；切换 JDK 25 后，`.\gradlew.bat compileJava compileTestJava` 通过。测试夹具改用真实原生区段控制器，避免 Mockito 子类模式模拟终态类失败。
- `.\gradlew.bat test --tests '*PhotonGeoEffectTest' --tests '*PhotonSectionContractTest' --tests '*PhotonTimelineProgramTest' --tests '*QueenBeamMeshTest'` 通过，覆盖退场与排空、强关、过期租约、同键替换、空尾段和静音哨兵，以及跳转与释放引用。未启动客户端、未打包、未迁移裂隙或女皇资产。

## 第 2 步实施与验证记录

### 后续审查与后台客户端排查

- 阻断：协议号升至 60。重要项：世界内按玩家保留最高代次，跨位置旧 OPEN 不再替换新实例；客户端世界卸载清管理器、代次和世界引用；自然结束实例不能经强停复活；裂隙单独验证区段严格按 `open=0 < hold < close < 内容终点` 排列。
- 回归覆盖收包代次门禁、世界清理后重新接受代次、自然结束不可复用、乱序裂隙、零刻关闭与一刻哨兵差异及守卫读取压缩文件不改写未知字段。文件测试不等同于验证未来字段经过编辑保存仍保留。
- 上一轮 `spacetime_rift`（19888）抽检未找到可核对的原始记录，本轮不补造结论；真实工程与导出一致性以定向单测为证。已退出原后台测试客户端，本轮未启动新客户端。
- `run/client/logs/latest.log:9397` 只记录 `pool-21-thread-1` 的 `setScreen called from non-game thread`，没有调用栈；`debug.log` 紧邻记录显示该线程在加载编辑器类。项目 Photon 自动化入口会向游戏线程派发，现有证据不足以归因到项目调用或 GLFW。历史主动聚焦路径见 `docs/tooling/minecraft-mcp/minecraft-mcp-background-control.md`，不等同于本次复现。未改启动器、窗口行为或 MCP；后台只读诊断不切窗、不抓鼠。
- IDEA 专属诊断和 Git 工具不可用。JDK 25 下 `compileJava compileTestJava` 与裂隙、迁跃锚、释放态、契约、时间线程序定向测试成功（25 项，退出码 0），未打包；实机、窗口焦点与联机未验证。

- 裂隙工程与导出写入同一原生时间线。`open`、`hold`、`close` 分别从第 0、27、80 刻开始，`close` 是释放目标，第 91 刻的 `closed` Signal 定义内容终点。
- 默认命令发送资产时长标记，客户端从时间线读取开合节奏。显式覆盖仅重排实例区段和闭合哨兵，支持跳过零长开场或维持，以及无限维持。冷建和预热实例均持有独立时间线。
- 区段句柄适配裂隙已有的方块执行器。迁跃锚用实例代次匹配结算，管理器跟踪当前命令目标和释放尾部。取消时沿用当前开度，传送结算以完整开度进入释放。
- JDK 25 下 `compileJava compileTestJava` 和定向测试通过。真实工程和导出通过原生 Timeline 序列化往返与区段契约校验。回归覆盖修改资产默认节奏、预热和冷建隔离、时长边界、开度捕获及代次匹配。
