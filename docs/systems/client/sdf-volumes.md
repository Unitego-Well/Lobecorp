# SDF 切割体 API

## 独立光之种接口

`java tools/ExportSpatialApi.java build/<新目录>` 将本仓库的体积表达式、查询、GPU 打包、`LcTransform` 和骨架采样源码按包重定位到光之种的 `api.volume`、`api.volume.util`、`api.transform` 和 `api.animation`。审核导出结果后同步到 `SeedOfLight/src/generated/spatial`，独立工程构建不要求检出旧宿主。两套 Java 类型不混用。`ExportModResources` 将 GLSL 头文件导出至光之种，独立客户端使用 `#moj_import <seed_of_light:sdf_volume.glsl>`；下文的 `lobecorp` 命名空间用于旧宿主。

独立装备在动作进入命中窗口时向跟踪者发送一次空间快照。客户端首次使用时将球差与薄盒交集编译成局部弧形，光之种 `SdfOutline.arc` 缓存形状内采样点。`CutRenderer.show` 分发 `CutEvent`，监听器可通过 `submit` 接管，同一事件只允许提交一次。没有接管者时尝试播放资源包的 `ego_equipment:slash` 或 `ego_equipment:heavy_slash`，缺少 Photon 或资源时使用原版粒子显示轮廓。该表现不更改方块或替代服务端判定。

范围：客户端切割体表达式、空间快照、CPU 查询、GPU 打包及可选渲染适配。局部距离为负表示切除区域。

## 表达式与空间

`SdfSphere(center, radius)`、`SdfBox(center, halfExtents)`、`SdfCapsule(start, end, radius)` 分别表示球、盒和胶囊；胶囊端点重合时按球求值。`union`、`intersect`、`subtract` 分别构造并集、交集和左减右的差集。

坐标必须有限，半径与盒半尺寸必须为有限正数；量化后无法表示为有限正尺寸的参数拒绝编译。胶囊段长也必须能表示为有限 float。

`compile()` 将形状参数量化为 `float`，生成不可变的 `SdfProgram`；CPU 查询与 GPU 打包共用量化参数，最多 64 条指令，超限拒绝编译。`localBounds()` 根据量化参数计算保守边界；并集取两侧包络，交集与差集使用左侧边界。

`SdfPlacement` 是不可变空间快照，可通过 `from` 复用 `LcTransform`，只接受有限正数统一缩放。`worldToLocal` 和 `localToWorld` 转换坐标；`worldBounds` 包络变换后的八个角，边界容差由调用方自行扩张。

## CPU 查询

`SdfQueryUtil` 查询局部坐标，距离为估计值，组合结果不保证处处为精确欧氏距离。`contains` 将边界及距离不超过非负容差的外侧点视为内部；`normal` 用正步长中心差分，零梯度或非有限梯度返回空 `Optional`。`classify` 对局部 AABB 返回 `OUTSIDE`、`INSIDE` 或保守的 `INTERSECTING`。

`distanceEstimate` 的 scratch 重载要求调用方持有长度至少为 `program.stackSize()` 的数组；并发查询不能共享同一数组。

```java
var program = new SdfSphere(Vec3.ZERO, 3.0)
        .subtract(new SdfBox(Vec3.ZERO, new Vec3(1.0, 1.0, 1.0)))
        .compile();
var placement = SdfPlacement.from(transform);
var localPoint = placement.worldToLocal(worldPoint);
boolean removed = SdfQueryUtil.contains(program, localPoint, 0.0);
var buffer = ByteBuffer.allocateDirect(SdfGpuPackingUtil.UNIFORM_BYTES);
SdfGpuPackingUtil.write(program, placement, renderOrigin, buffer);
buffer.flip();
```

## GPU 接入

`SdfGpuPackingUtil.write` 输出原生字节序的 `std140` 固定块：头部 48 字节，每条指令 48 字节，64 个槽合计 3120 字节。操作码使用显式整数协议，不使用枚举 `ordinal`。锚点先以 double 减去 `renderOrigin` 再转为 float；写满固定块并将余槽清零，推进目标 buffer 的 `position`，保持其 `order` 和 `limit`。

调用方自行注册、上传并绑定 `LobecorpSdfVolume` UBO，并提供相对同一 `renderOrigin` 的片元坐标：

GLSL 接口的容差使用世界格，CPU 查询容差使用局部格，二者按 `placement.scale()` 换算。共用量化参数仍会存在浮点舍入差异，后续后端需约定一致的边界容差。

```glsl
#moj_import <lobecorp:sdf_volume.glsl>

if (lobecorpSdfContainsRelative(positionRelativeToOrigin, 0.0)) {
    discard;
}
```

后续渲染后端负责物体裁切、坑壁生成与 Iris 光影接入；主画面和阴影通道需分别使用同一体积快照。

## 虚拟实体可选适配

[VirtualEntitySdfAdapter](../../../src/main/java/org/unitego/lobecorp/api/client/virtualentity/VirtualEntitySdfAdapter.java) 装饰现有虚拟实体渲染器；SDF 与虚拟实体核心互不引用，由适配层组合二者公开接口。原注册所有者将包装后的渲染器登记一次，不覆盖或重复登记同一类型。

```java
VirtualEntityRenderers.register(type, VirtualEntitySdfAdapter.decorate(
        baseRenderer,
        (entity, partialTick) -> Optional.of(new VirtualEntitySdfAdapter.LocalVolume(program)),
        submitter));
```

`type` 是已解析的类型对象，`program` 是预先编译的局部切割体，`submitter` 实现独立的 [ISdfVolumeSubmitter](../../../src/main/java/org/unitego/lobecorp/api/client/render/volume/ISdfVolumeSubmitter.java)。提供器仅在提取阶段读取本地对象或既有同步镜像，返回 `Optional.empty()` 时沿用基础帧。`LocalVolume` 可显式指定相对最终渲染根的 `localPlacement`，默认使用单位位姿；提交帧不保存虚拟实体对象，也不新增服务端状态或网络包。

世界与宿主锚点提交都通过通用显示帧的五参入口提供实际 `worldFromRender`。适配层冻结入口姿态，按 `worldFromRender × renderPose × localPlacement` 合成世界位姿，再向消费器传递程序和位姿；父链、骨骼锚点及绑定偏移已在 `renderPose` 中，不再重复叠加。第一人称使用自身的空间映射，不能只补相机平移。

`SdfVolumeUtil.tryFromMatrix` 以相对轴长、正交性和正行列式检查可上传的统一缩放，接受约 `1e-5` 的基轴舍入误差。非统一缩放、剪切、镜像、零尺度或无效映射只跳过切割体，基础模型照常提交。旧四参入口只保留模型；嵌套装饰器继续传递五参映射，`onEvent` 原样转发。

消费器每次有效提交调用一次，可能因视角或渲染通道多次调用，不保证位于 GPU 执行阶段；延期消费只保留不可变的程序与世界位姿。生命周期和移除继续由虚拟实体管理，下一次提取自然停止提供已移除对象；适配层没有全局对象表或额外清理流程。真正的像素裁切、坑壁及光影后端仍由消费器接入。

Java 25 下 `compileJava` 与 `processResources` 已通过。IDEA 诊断与 IDE 格式未验证；单元、游戏、实际 GPU 编译及性能测试留待后续。

源码：[表达式](../../../src/main/java/org/unitego/lobecorp/api/client/render/volume/ISdfVolume.java)、[程序](../../../src/main/java/org/unitego/lobecorp/api/client/render/volume/SdfProgram.java)、[空间快照](../../../src/main/java/org/unitego/lobecorp/api/client/render/volume/SdfPlacement.java)、[CPU 查询](../../../src/main/java/org/unitego/lobecorp/util/client/render/volume/SdfQueryUtil.java)、[GPU 打包](../../../src/main/java/org/unitego/lobecorp/util/client/render/volume/SdfGpuPackingUtil.java)、[GLSL include](../../../src/main/resources/assets/lobecorp/shaders/include/sdf_volume.glsl)。
