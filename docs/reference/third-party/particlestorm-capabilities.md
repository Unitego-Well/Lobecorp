# ParticleStorm 原生功能与架构参考

- **依赖坐标**：`org.mesdag:ParticleStorm-neoforge-26.1.2:1.4.4`
- **适用环境**：Minecraft `26.1.2` / NeoForge `26.1.2.130`
- **整理日期**：`2026-11-29`
- **数据来源**：本地 Maven 依赖源码包（共 `182` 个 Java 文件）
- **维护目的**：记录 ParticleStorm 1.4.4 的基岩版风格 JSON 粒子定义、Molang 表达式引擎、发射器附着与同步机制，供阶段 2 接入 ParticleStorm 粒子发射轨参考。

---

## 1. 包结构与规模总览

| 包路径 | 文件数 | 核心职责 |
|---|---:|---|
| `org.mesdag.particlestorm.data.molang` | 53 | Molang 表达式解析、编译器、变量表、内置数学/随机/取整函数与查询 |
| `org.mesdag.particlestorm.data`（含 `component`/`curve`/`description`/`event`） | 45 | 基岩版粒子 JSON 数据模型、22 类发射器/粒子组件、曲线与事件节点 |
| `org.mesdag.particlestorm.api`（含 `geckolib`） | 26 | 自定义组件/发射器/粒子/材质/事件/Molang 查询注册事件与 GeckoLib 定位器集成 |
| `org.mesdag.particlestorm.particle`（含 `attach`） | 16 | `MolangParticleEngine`、`ParticleEmitter`、`MolangParticleInstance`、预设与实体/方块附着 |
| `org.mesdag.particlestorm.mixin`（含 `integration.geckolib`） | 16 | 原版粒子引擎/实体/方块实体注入与 GeckoLib 动画时间轴/定位器桥接 |
| `org.mesdag.particlestorm.network` | 5 | 发射器创建、附着、同步与移除网络包 |
| `org.mesdag.particlestorm` / `compat.iris` / `mixed` | 13 | 客户端配置、调试诊断、Iris 粒子管线兼容与接口混入 |

---

## 2. 数据驱动粒子模型（`data.*`）

- **粒子描述（`data.description`）**：`ParticleDescription`、`DescriptionParameters`、`DescriptionMaterial`（材质与贴图配置）。
- **发射器组件（`data.component`）**：
  - 生命周期与初始化：`EmitterInitialization`、`EmitterLifetime`、`EmitterLifetimeEvents`、`EmitterLocalSpace`
  - 发射速率与形状：`EmitterRate`、`EmitterShape`、`EmitterMultiShape`
- **粒子组件（`data.component`）**：
  - 外观与光照：`ParticleAppearanceBillboard`、`ParticleAppearanceTinting`、`ParticleAppearanceLighting`
  - 运动与碰撞：`ParticleInitialSpeed`、`ParticleInitialSpin`、`ParticleMotionDynamic`、`ParticleMotionCollision`
  - 生命周期与销毁：`ParticleInitialization`、`ParticleLifetimeExpression`、`ParticleLifeTimeEvents`、`ParticleLifetimeKillPlane`、`ParticleExpireIfInBlocks`、`ParticleExpireIfNotInBlocks`
- **曲线与事件（`data.curve` / `data.event`）**：
  - 曲线：`ParticleCurve`、`SplineCurve`、`CurveType`、`CurveNode`
  - 事件：`EventResolver`、`EventSequence`、`EventRandomize`、`ParticleEffect`、`SoundEffect`、`EventLog`、`NodeMolangExp`

---

## 3. Molang 表达式与运行时（`data.molang` / `particle` / `network`）

- **Molang 引擎**：内置 `MolangParser`、`MolangQueries`、`VariableTable`、`ParticleVariableTable`，支持三角/对数/幂运算、限制（`Clamp`/`Min`/`Max`）、随机（`Random`/`DieRoll`）、插值与取整（`Lerp`/`LerpRot`/`HermiteBlend`）以及变量赋值与三元运算。
- **发射与附着（`particle` / `particle.attach`）**：
  - 核心类：`MolangParticleEngine`、`ParticleEmitter`、`MolangParticleInstance`、`MolangParticleOption`、`EmitterPreset`、`ParticlePreset`
  - 附着模式：`EmitterAttachHandler`、`WithBlockParticleEmitter`、`PresetVarsParticleEmitter`、`IgnoreRangeParticleEmitter`
  - 调试命令：`MolangParticleCommand`
- **网络同步（`network`）**：`EmitterCreationPacketS2C`、`EmitterAttachPacketS2C`、`EmitterSynchronizePacket`、`EmitterRemovalPacket`。
- **GeckoLib 集成（`api.geckolib` / `mixin.integration.geckolib`）**：通过 `GeckoLibHelper`、`GeoLocatorMixin`、`AnimationTimelineMixin` 支持从 GeckoLib 骨骼定位器与动画时间轴直接触发粒子发射。
- **Iris 兼容**：`IrisParticlePipelines` 提供光影环境下的粒子渲染管线适配。

---

## 4. 对 Lobecorp 的复用与接入边界

| 场景 | ParticleStorm 原生能力 | Lobecorp 推荐做法 |
|---|---|---|
| **数据驱动粒子发射** | 基岩版 JSON 预设 + Molang 变量表 + 发射器网络包 | 作为 Photon 时间轴的粒子发射后端之一，仅在轨道中表达“瞬时发射 / 持续发射 / 停止” |
| **中途追踪与预览回拖** | `ParticleEmitter` 独立模拟粒子生命周期 | 晚追踪或回拖时仅恢复持续发射态，不强行回放已过的一次性历史粒子 |
| **当前项目状态** | 仅在 `build.gradle.kts` 声明依赖，主源码尚无直接 Java 调用 | 阶段 2 接入发射轨时，先以一份真实 JSON 预设贯通端到端发射与停止清理 |
