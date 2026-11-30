# Photon 特效动画框架架构评审记录

- 核对日期：2026-11-30
- Photon 版本：`26.1.2.11`
- 评审分工：主控 + `astra-architect` 只读源码核验

## 一、核心结论

- 单个特效的「进场—维持—退场」可直接收口到 Photon `26.1.2.11` 原生 `Sections`：一次播放入场、维持段按需无限重复、释放请求进入退场段。
- 现有命名动画体系不能整体等价替换成原生 `Sections`。它还承载多动画并行、优先级与属性混合、贡献保持、参数化播放，以及动态子实例组织等能力。
- **主推方案 B：原生 Sections 资产 + 轻量 Java 桥接。** 将阶段时钟与生命周期交还原生 Sections，保留确有需要的参数混合、动态子实例编排、粒子年龄周期采样和渲染增强；逐步退役重复阶段调度 `lobecorp_stage_show` / `PhotonEffectPhasePlan` / `PhotonEffectPlayback` 阶段路径，而不是一次性删除命名动画库、生成器和子轨道。

## 二、现有五层体系与痛点

| 层 | 职责与主要实现 |
| --- | --- |
| 命名动画库 | `PhotonNamedController`、`PhotonNamedRuntime`、`PhotonNamedLibrary`：定义命名播放、时钟和动画数据。注册入口见 `src/main/java/org/unitego/lobecorp/registry/client/photon/LcPhotonPlaybackTypes.java:21`。 |
| 阶段演出 | `lobecorp_stage_show` 元数据、`PhotonEffectPhasePlan`、`PhotonEffectPlayback`：以命名片段实现 enter / loop / exit。元数据字段见 `src/main/java/org/unitego/lobecorp/util/photon/playback/PhotonStageTagUtil.java:11`；计划编译见 `src/main/java/org/unitego/lobecorp/client/photon/playback/PhotonEffectPhasePlan.java:31`，阶段游标推进见 `src/main/java/org/unitego/lobecorp/client/photon/playback/PhotonEffectPlayback.java:94`。 |
| 子实例系统 | `PhotonChildSpawner`、`PhotonChildTrack`、`PhotonChildWindows`：按轨道窗口和调度配置发射、控制子 FX。 |
| 原生播放桥接 | `SpacetimeRiftPhases`、`SpacetimeRiftPlayback`：将业务参数映射为原生 Timeline Sections 和信号，是方案 B 的现有先例。Sections 配置见 `src/main/java/org/unitego/lobecorp/client/photon/playback/SpacetimeRiftPhases.java:29`；原生媒体播放器桥接见 `src/main/java/org/unitego/lobecorp/client/photon/playback/PhotonNamedNativeTracks.java:24`。 |
| 运行与渲染增强 | 粒子年龄周期采样、深度排序、像素遮挡、对象池化等运行能力；不等同阶段调度。 |

痛点在于阶段调度双轨并存。命名动画还叠加独立时钟、贡献所有权和媒体播放器，并不会自动获得原生 Section 时钟、release 生命周期或 Section 接缝语义。旧文档有年代叠层；架构决策以当前源码和实际资源为准。

## 三、Photon 原生能力与缺口矩阵

| 能力 | 原生覆盖与边界 |
| --- | --- |
| `TimelineSection` | 可定义区段、重复次数与后继；`repeat=0` 表示无限循环，`then=LINEAR/END/GOTO` 控制播放完的去向。 |
| `SectionControl` | `jumpTo`、`queue`、`advance`、`release` 提供即时跳转、遍末排队、推进和释放入口。 |
| `FXRuntime.destroy(false)` | 有 release section 时可进入柔和销毁；所有者有效性与 release 中实例的可管理状态必须由桥接层区分。 |
| Control | `CUT/DRAIN` 是离开片段时对象如何退出；`AUTO/RESTART` 是循环接缝如何处理对象。它们属于两组不同维度。 |
| Animation / Signal | Animation 驱动普通属性；Signal 可跨播放窗口派发业务事件。 |
| Post Process | 原生 `PostProcessTrack/Clip` 可提交加权后处理请求和参数覆盖。 |
| 命名动画混合 | 多个独立命名动画并行、priority 与加/乘混合及 `HOLD/RELEASE` 贡献保持仍是正交能力；见 `src/main/java/org/unitego/lobecorp/client/photon/playback/PhotonNamedMixer.java:13`。 |
| 动态子实例 | 按运行时窗口调度子 FX 不由 Sections 单独替代；见 `src/main/java/org/unitego/lobecorp/client/photon/playback/spawn/PhotonChildSpawner.java:443`、`src/main/java/org/unitego/lobecorp/client/photon/playback/timeline/PhotonChildClip.java:11`。 |
| 粒子周期与渲染 | 粒子年龄周期旋转/缩放见 `src/main/java/org/unitego/lobecorp/mixin/photon/runtime/client/RotationOverLifetimeRuntimeMixin.java:43`；视线深度排序与像素遮挡见 `src/main/java/org/unitego/lobecorp/mixin/photon/runtime/client/EmitterMixin.java:41`。它们不属于阶段播放器。 |
| Bloom 叠加 | 原生 PostProcess 与项目全局 Bloom 多来源贡献是否等价尚未证明；见 `src/main/java/org/unitego/lobecorp/client/photon/playback/PhotonBloomContributions.java:29`。 |

## 四、三套架构方案权衡

| 方案 | 评估 |
| --- | --- |
| A：原生 Sections + 自定义 Track | 阶段时钟原生化，但新增轨道仍需承担编辑器、序列化、守卫和运行适配成本。仅当现有轨道无法表达必要行为时采用。 |
| **B：原生 Sections + 轻量 Java 桥接（推荐）** | 复用 Sections 管理入场、无限维持、释放退场；Java 只处理 Section 请求与必要参数/资源绑定。`SpacetimeRiftPhases` 已有先例，迁移成本较低。 |
| C：新建统一扩展模型 | 现阶段未发现足以推翻原生阶段模型的硬伤；同时维护新模型会延长双轨并存，不推荐。 |

迁移成本与先决事项：

- `SpacetimeRiftPhases`：低，已是方案 B 先例。
- 憎恶女皇：中；需把 `src/main/java/org/unitego/lobecorp/client/photon/runtime/QueenSkillEffects.java:408` 的隐式扫描改为显式资产绑定，明确每份资产的 Section 契约。
- 守卫：中；扩展原生 Section 数据校验时保留未知版本透传与防覆盖边界，见 `src/main/java/org/unitego/lobecorp/util/photon/editor/PhotonEditorProjectGuardUtil.java:255`。
- MCP：中；扩展原生 `set_timeline` 的 Section 契约，同时保留旧 named 接口兼容，见 `src/main/java/org/unitego/lobecorp/util/photon/editor/automation/PhotonEffectEditUtil.java:205`。
- `laser_spell`：中到高；迁移前逐份清点真实资产对并行混合与 `HOLD` 的依赖。

## 五、优先风险与演进路线

**首要已确认接入风险：** `PhotonGeoEffect.isAlive()` 对已启动实例要求 `!stopped && runtime.isValid()`，见 `src/main/java/org/unitego/lobecorp/client/photon/runtime/PhotonGeoEffect.java:66`。`stop(false)` 立即置 `stopped` 并调用原生 `runtime.destroy(false)`，见 `src/main/java/org/unitego/lobecorp/client/photon/runtime/PhotonGeoEffect.java:72`；原生 `isValid()` 也会立即变为 `false`，即使 release 仍在播放。若调用方看到 `isAlive=false` 就立即 `close()`，会切断释放/排空。桥接层必须分离「可接收新命令」和「仍在释放/排空」状态。

其他需要验证的边界：

- 退场段须有有效内容终点，避免零长 exit 被跳过。
- 对持续对象和脉冲对象分别核实 Control 的 `AUTO` 与 `RESTART`，避免循环缝重启持续对象或漏播脉冲。
- 切 Section 不应倒退粒子年龄或 Shader 连续时钟。
- 验证 Bloom 多来源叠加，以及多个实例提前退场时的贡献所有权。
- 网络仍由业务事件驱动；可参考 `src/main/java/org/unitego/lobecorp/network/tc/WarpAnchorRiftPayload.java:26` 的 owner / phase / tick 数据。

建议按五步演进：

1. 锁定阶段与释放契约，逐份清点真实资产。
2. 梳理原生桥接及 `isAlive` / release 生命周期契约。
3. 迁移一份简单阶段资产，实测原生边界。
4. 憎恶女皇按资源逐步迁移，复杂 `laser_spell` 放最后。
5. 同步工具链与守卫后，再退役旧阶段调度字段；控制器、生成器和子轨道不随阶段字段一并删除。

本记录为源码架构评审，不代表已修改资源、运行客户端或完成迁移实测。
