# GeckoLib 动画资源

本文记录 Lobecorp 动画资源在客户端、服务端的加载、镜像和生命周期，更新于 2026-11-26。[服务端动画](animation-runtime.md) · [玩家动画](player-animation.md)

## 两侧资源入口

- 客户端 [`LcGeckoResources`](../../../src/main/java/org/unitego/lobecorp/client/animation/LcGeckoResources.java) 的 ID 查询直接使用 GeckoLib 原生烘焙模型和动画缓存；客户端默认保留原生缓存语义，不另建一套全局替代仓库。
- 对服务器发送的 `LcAnimationContent`，客户端通过 [`LcClientAnimationResources`](../../../src/main/java/org/unitego/lobecorp/client/animation/LcClientAnimationResources.java) 优先使用本地资源包。视觉模型和骨架作为同一资源代次的一对发布，其中任一不可用就一起回退到客户端烘焙的服务端内容；动画片段单独选择。`visualClip` 可返回空，由调用方回退到 `contentClip`；本地覆盖只影响视觉，不改变服务端权威内容。
- 服务端 [`LcGeckoResources`](../../../src/main/java/org/unitego/lobecorp/animation/resource/LcGeckoResources.java) 与客户端同名但位于不同包：`serverContent(modelId, animationId)` 从当前资源仓库解析内容；`serverSkeleton(content)` 获取按模型 JSON 缓存的骨架；`serverAnimation(content, name)` 从按动画 JSON 缓存的批次取片段，缺失或编译失败时抛出异常。`serverAnimations(content)` 返回批次并填充服务端烘焙动画缓存，失败项按名称保留。

## 服务端加载与生命周期

[`LcAnimationResources`](../../../src/main/java/org/unitego/lobecorp/animation/resource/LcAnimationResources.java) 是静态当前入口指向的数据包资源仓库，不依赖客户端资源管理器。[`AnimationResourceEvents`](../../../src/main/java/org/unitego/lobecorp/events/AnimationResourceEvents.java) 通过 `AddServerReloadListenersEvent` 注册 retained listener。准备阶段读取资源管理器中的 `geckolib/models/*.geo.json` 和 `geckolib/animations/*.animation.json`，要求 JSON 根为对象；具体资源按 ID 解析，缺失时报错。

应用新资源时清除服务端解析及派生缓存、替换资源集合、清空内容索引，准备已注册镜像后发布当前仓库。尚未完成加载时 `current()` 抛出异常；服务端停止时清除当前仓库及服务端缓存。活动播放持有已解析的内容，不因重载自动切换版本；之后解析使用新资源。

## 镜像注册与缓存

[`LcAnimationDefinitions.registerMirrored`](../../../src/main/java/org/unitego/lobecorp/registry/animation/LcAnimationDefinitions.java) 显式接收已注册的源定义和镜像规则；[`LcMirroredAnimationDefinition`](../../../src/main/java/org/unitego/lobecorp/animation/definition/LcMirroredAnimationDefinition.java) 禁止以镜像定义为源，并派生动画内容及玩家骨骼策略。定义通过延迟引用缓存，服务端重载时对已登记镜像准备派生内容并解析对应片段；派生内容以定义 ID 和源内容版本缓存。

客户端重载监听器在 GeckoLib 资源重载之后建立本地索引，再为可用的本地镜像内容准备动画，将镜像项合并进原生动画缓存并发布替换缓存；镜像派生也按定义 ID 与源版本缓存。本地源动画可用于派生视觉镜像，缺少时保留服务器内容。

## 客户端重载与采样

[`LcClientAnimationResourceReloadListener`](../../../src/main/java/org/unitego/lobecorp/client/animation/LcClientAnimationResourceReloadListener.java) 只准备 CPU 资源索引，不创建 GPU 资源或预播放动画。监听器声明依赖 GeckoLib 重载；准备失败保留上一代索引，过期请求不发布。缓存对象代次变化会使本地索引与相关懒缓存失效；连接内容清理与本地资源代次分别管理。

[`LcPlayerAnimationSampler`](../../../src/main/java/org/unitego/lobecorp/client/animation/player/LcPlayerAnimationSampler.java) 使用服务端快照时间和 GeckoLib 时间线采样，不推进独立时钟或重放关键帧事件。片段按内容版本与动画名缓存，并随原生动画缓存或本地索引代次变化清除。采样优先视觉片段，缺失时使用服务器内容片段；查询结合快照参数与 GeckoLib 原生 actor 查询，未知查询返回零。

客户端分别记录等待内容传输和等待可用视觉资源的实例。远程分块传输停滞时限频请求重发。内容已通过版本校验后，即使指定片段或模型准备失败也保留该版本与最新播放状态。同版本、同片段的参数更新不会重复解析。切换到另一个片段或内容版本时重新检查，成功发布本地资源代次后也重新检查，包括镜像覆盖。等待期间停止且已过淡出时限的实例会被清除。[客户端安装与重试](../../../src/main/java/org/unitego/lobecorp/client/animation/LcClientAnimations.java)

GeckoLib 烘焙整份动画文件时可能跳过单个失败片段。资源索引对照声明的片段名登记失败项，同文件里成功烘焙的其他片段仍能播放。2026-11-26 的资源索引回归 14 项、内容分块回归 9 项均通过。[资源索引回归](../../../src/test/java/org/unitego/lobecorp/client/animation/LcClientAnimationResourceIndexTest.java) · [分块回归](../../../src/test/java/org/unitego/lobecorp/client/animation/LcClientAnimationContentsTest.java)

## Molang 兼容

模型骨架与玩家 rig 共用同一 JSON 树，骨架准备只解析一次原始文本。客户端工具入口增加 `localContent` 与 `playerRig`，方便持物与挂点消费者复用资源。

本地片段优先复用已有的原生烘焙动画；需要重新编译时，[`LcAnimationClip`](../../../src/main/java/org/unitego/lobecorp/animation/pose/LcAnimationClip.java) 同样使用 GeckoLib 的 `MathParser` 和原生函数表。独立采样使用自己的查询和变量表，赋值只写入当前采样，兼容 `v.`／`variable.` 和 `t.`／`temp.` 别名，不修改 GeckoLib 的共享变量；查询由采样上下文提供，不能通过赋值覆盖。批次中单个片段失败不阻止其他片段编译；本地片段不可用时由调用方按上述路径回退。

## 迁移说明

- 客户端与服务端需使用[同一协议版本](../core/network.md)。旧骨骼快照及姿态覆盖字段不再上网；新增需要同步的代码姿态应通过播放参数和定义的采样器重建。
- 新接入的自定义模型渲染器使用 `LcServerGeoModel` 读取播放锁定的基础模型并接受本地视觉覆盖；仍使用 GeckoLib 原生模型入口的渲染器不自动替换模型。资源包覆盖需保留调用方使用的骨骼、定位器和片段名。
- 需要镜像时登记源定义及镜像规则；不要在播放时修改或镜像共享的 `GeoBone` 或 `Animation` 对象。手持待机与移动仍由客户端会话负责，攻击与技能继续使用服务端权威播放。

## 已接入与验证边界

已接入入口包括服务端动画运行时、动画定义与镜像派生、`ComprehensionBackModel`；客户端包括玩家采样和运行时、动画播放、附件、手持物品层、`LcServerGeoModel`、Horde 网格缓存及 `ComprehensionBackCurioRenderer`。具体调用以源码为准。

原生 GeoModel 消费者继续通过 GeckoLib 默认缓存取资源，缓存代次观察仍直接比较原生缓存身份。自定义模型内容、玩家采样、附件、持物轨道、Horde 片段、背饰已接入统一入口。客户端绑定命中框显示使用客户端骨架和视觉姿态，服务端判定继续使用服务端资源；现有绑定包描述绑定与窗口，`clientResolved` 路径省去持续变换更新。

阶段验证采用 Java 25 执行 `compileJava --offline -x createMinecraftArtifacts`，已通过。IDEA 对八个核心文件检查未报告错误，格式未验证。未执行测试、游戏、联机、专服及性能验收，镜像 accessor 实际注入、赋值表达式与查询适配、资源重载仍待运行验证。
