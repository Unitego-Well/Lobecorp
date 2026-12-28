# 客户端副窗口

独立版通用框架位于光之种的 `org.unitego.seedoflight.api.client.window`，使用方法见该仓 `docs/rendering.md`。首次实际越界时才检查原生后端。同装旧宿主时，光之种图层只走窗内合成，避免创建第二个桌面副窗。独立异想体已通过 `QueenCalloutPlayback` 接入该框架，同装旧宿主时由旧宿主独占女皇台词。独立与整合均在 `ego_abnormalities-client.toml` 设置 `queenCalloutPlacement`，沿用下文的 `FREE` 与 `FIT` 布局。字形使用原版字体与八向描边，按需缓存模板。下文的源码链接、着色器和预热流程对应旧宿主。

入口为 `org.unitego.lobecorp.api.client.window.SubWindow`。每个句柄代表一个逻辑图层；全客户端最多共用一个原生透明副窗。仅在物理客户端的渲染线程使用。功能结束、界面关闭或所属世界卸载时调用 `close()`。框架不修改玩家的全屏设置或系统任务栏。

```java
SubWindow panel = SubWindow.open(SubWindowOptions.gui(24, 24, 120, 60), context -> {
    int red = (int) (64 + 48 * Math.sin(context.frame().timeNanos() * 1.0e-9));
    context.clear(0x80002040 | (red << 16));
});
```

以上是半透明、红色通道随时间变化的测试面板。`panel.move(left, top)`、`resize(width, height)`、`configure(options)` 更新布局；`setVisible(false)` 暂时隐藏，`setVisible(true)` 恢复。`isVisible()` 是业务请求，`mode()` 是实际输出状态：`NATIVE`、`COMPOSITE`、`SUSPENDED` 或 `CLOSED`。关闭不可逆，可重复调用。

## 共享图层

[管理器](../src/main/java/org/unitego/lobecorp/client/window/SubWindowManager.java)按 `order` 从小到大绘制，同序按创建先后。`SubWindow.open` 使用第 0 层，保留独立纹理和原回调，适合小面板。`SubWindow.layer(order, options, content)` 直接提交[分层绘制](../src/main/java/org/unitego/lobecorp/api/client/window/SubWindowLayer.java)，适合文字等稀疏内容。

1. `prepare(frame, game, canvas)` 每帧最多一次。`game` 是主帧缓冲矩形；`canvas` 是允许绘制的区域。坐标以游戏内容区左上角为原点，单位为物理像素。默认按图层配置确定画布；`extendToWorkArea()` 返回 `true` 时，画布改用主窗与所选显示器工作区的外接矩形。不能使用原生输出时该画布只含主窗。返回可见越界内容的包围矩形；没有越界返回 `WindowRect.EMPTY`。实际副窗仍按内容分配并裁到工作区。
2. `draw(target, viewport, overflow)` 先画窗内部分，再按需画共享窗外部分。视口位置可能为负。必须使用传入的视口建立投影，不清空目标，不在绘制阶段推进动画。窗内内容每帧重绘，`changed()` 返回 `false` 且布局未变时复用上次窗外画面。
3. [共享副窗](../src/main/java/org/unitego/lobecorp/client/window/SharedOverlay.java)合并越界区域。初配按 64 个桌面单位取整，原尺寸能容纳时优先平移；只有不足的轴扩容，按旧尺寸的 25% 预留增长空间，预留增量最多 192 个桌面单位，且不得超出工作区。明显空闲后再延迟缩小。使用无深度颜色目标，每帧最多呈现一次，只复制主窗外侧的色带。无越界时立即隐藏，闲置 5 秒后销毁；最后一个图层关闭时立即释放。
4. 在 Windows 原生 OpenGL 环境，[Win32Drawable](../src/main/java/org/unitego/lobecorp/client/window/Win32Drawable.java)复用游戏的 WGL 上下文，在同一线程切换绘制目标，呈现后恢复主窗口设备上下文、读写帧缓冲、颜色写入、裁剪和 sRGB 状态。窗口化且无世界和活动图层时，首次资源加载用一个隐藏的 1×1 工具窗检查双缓冲、Alpha 和换帧间隔隔离，随即销毁；不会保留预建业务窗。检查不通过时回退到 GLFW 共享上下文与双向 GPU 同步。常规播放没有 CPU 像素回读。

## 坐标和绘制

- `SubWindowOptions.gui` 相对游戏内容区左上角，以 GUI 单位定位；`desktop` 使用 GLFW 绝对桌面坐标，可为负。共享窗固定透明、鼠标穿透。Windows 上它是游戏拥有的不激活工具窗，不全局置顶。关闭 `floating` 或 `mousePassthrough` 的图层只走窗内合成，不提供输入路由。
- 以与主窗相交面积最大的显示器工作区为界，四边额外内收一个桌面单位。`Window.onMove` 通过[客户端回调](../src/main/java/org/unitego/lobecorp/mixin/minecraft/client/SubWindowPositionMixin.java)立即平移纯 `gui` 输出。移动后会越过工作区或混有 `desktop` 内容时先隐藏，再按下一帧坐标和 DPI 校准。
- 每个活动窗口在 `RenderFrameEvent.Post` 至多收到一次回调。同帧共享 `frame()`（序号、单调时钟纳秒值、游戏插值、GUI 比例）。业务逻辑不要用调用次数推进；失焦及最小化期间没有回调，单调时钟仍会前进。
- `context.target()` 是本次回调借用的离屏目标，使用它的实际像素宽高和颜色、深度视图提交自定义渲染通道。不要缓存、销毁或自行切换 GL 上下文。透明颜色使用预乘 Alpha，例如半透明红色为 `0x80800000`。回调需自行恢复其改变的渲染状态。不要直接绘制到 Minecraft 主目标。
- 最大化、覆盖工作区、独占全屏及不支持桌面定位时，只在游戏内显示。原生创建或呈现失败时保留窗内部分，下一帧使用窗内画布，5 秒后可重试。`NATIVE` 表示该层参与共享窗外输出，不表示它拥有独立窗口。

## 憎恶女皇台词

[台词播放](../src/main/java/org/unitego/lobecorp/client/entity/abnormalitie/the_queen_of_hatred/QueenCalloutPlayback.java)沿用服务端事件、台词池、阶段配色和优先级，不再生成女皇世界文字粒子。每只女皇独立持有一个顺序值为 100 的图层，最多同时保留 7 句，超限淘汰最早一句。最后一句结束时隐藏该层，女皇死亡或移除、世界卸载、资源重载和退出时释放。

字体和着色器重载结束后准备开场、二阶段和三阶段转场的台词模板。按阶段、翻译键、粗体状态共享最多 32 句，资源、语言、字体选项变化时失效；不引用世界或实体。每次播放独立持有整句和逐字矩阵，每层复用越界矩形累加器，字形的旋转互不干扰。

- [位置与动画](../src/main/java/org/unitego/lobecorp/client/entity/abnormalitie/the_queen_of_hatred/QueenCalloutMotion.java)：以游戏内容区的内接椭圆为基准，97% 的锚点在半径 75%～125% 的环内，3% 在内侧。椭圆只决定生成位置。
- 客户端配置“憎恶女皇台词显示方式”：默认“自由溢出”（`FREE`）。不按句长或剩余空间回推锚点、收缩字号，允许整句在窗外。窗口化时超出桌面工作区的部分自然裁切，最大化及全屏时按游戏边缘裁切。移动主窗只改变可见范围，不重排句子。
- “完整显示”（`FIT`）沿用原有排版：窗口化时每侧最多扩展该方向的 25%，长边每侧最多 112 GUI 像素，受工作区限制；整句移入可见画布，放不下时等比缩小。最大化及全屏时收回游戏内。
- 整句初始倾角固定，每个字符绕自己的字心以不同相位摆动。字面相对水平不超过 ±45°。各阶段振幅为 ±3°、±6°、±10°，周期为 40、28、16 tick。普通句持续 80 tick，重点句 110 tick。按原字位从左向右逐字瞬显、逐字瞬隐，默认每 tick 一个字，超长句按寿命压缩间隔。
- [字形批次](../src/main/java/org/unitego/lobecorp/client/entity/abnormalitie/the_queen_of_hatred/QueenCalloutRenderer.java)：客户端收到台词时按玩家与该女皇的距离确定每句的 GUI 字高，之后双方移动只影响新生成的台词。8 格以内为 8 GUI 像素，之后每 8 格减 1 GUI 像素，最低 2 GUI 像素。实际目标高度乘以当前 GUI 缩放倍率，例如 3 倍时为 6～24 像素。高度指局部纵轴含描边的排版高度，不是斜置整句的包围盒。

- [平面字形模板](../src/main/java/org/unitego/lobecorp/client/visual/text/FlatGlyphTemplate.java)仅用于当前扩展顶点格式和固定样式的二维台词。排版时用原字形管线保存颜色、光照、UV、描边等属性。绘制时复用暂存缓冲，只更新二维位置和旋转、缩放所需的两个基向量；不兼容的格式仍走原提交路径。隐藏或关闭图层会释放暂存缓冲。

## 手动验收

1. 在客户端功能入口创建示例面板。窗口化时移动主窗、修改 GUI 比例，检查相对位置、透明度和鼠标穿透。
2. 将面板移到右下边缘，连续用 F11 进入、退出全屏。确认面板完整可见、颜色变化连续，退出后恢复原位置，无双影或残留窗口。
3. 在不同缩放比例的显示器之间移动主窗，检查台词位置、工作区切换和任务栏避让。最大化后确认任务栏可见、可点击，全屏时只看游戏内合成。
4. 失焦、最小化超过 5 秒后恢复，再隐藏、显示、关闭面板。检查恢复时没有重复实例，关闭后没有残留。独占全屏、显示器合成和系统焦点行为须在实际客户端验证。
5. 让两只女皇同时触发多句台词。窗口化时将主窗置于桌面中央，确认台词可越过四边；按住标题栏连续拖动，检查越界部分是否在松手前同步移动。改变 GUI 缩放、玩家距离及 F11 模式，检查整句斜率保持、各字原地独立摆动、逐字进出延续。移除第一只女皇时另一层继续绘制，移除最后一只后检查共享副窗释放。
6. 自由溢出时将主窗拖到屏幕边缘再拖回，检查台词只被裁切和重新露出，不向边缘堆叠；切到完整显示检查整句可见。固定 GUI 缩放，近处发词后退至 32 格，再触发新句，检查旧句保持原字号、新句目标字高为 5 GUI 像素。
