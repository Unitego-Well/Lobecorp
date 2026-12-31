# 开源项目与着色器

[对照总表](README.md) · [技能入口](../../SKILL.md) · 本页 21 条

GitHub 链接尽量固定到提交和行号。这里只核对源码、说明或网页中的示例，没有构建这些项目。

## C01

**Unity 样例 · 陨石光源**  ·  照明 / 爆发 / 环境

源码片段 · OutputEventHandlerLightUpdate.cs L27-L39 · [代码页](https://github.com/Unity-Technologies/VisualEffectGraph-Samples/blob/bcd800405c1b019654a0af3b4b8bd68fec590b4b/Assets/Samples/Meteorite/Scripts/OutputEventHandlerLightUpdate.cs#L27-L39)

- 收到特效事件后分别用时间曲线驱动光强、体积光强和颜色。
- **可借用**　冲击那一拍让受光面亮，尘中的余光晚一点结束。
- **边界**　只取分控逻辑，未在项目引入图形管线。

## C02

**Unity 样例 · 冲击与刚体**  ·  破坏 / 冲击 / 空间

源码片段 · OutputEventHandlerMultipleRB.cs L38-L69 · [代码页](https://github.com/Unity-Technologies/VisualEffectGraph-Samples/blob/bcd800405c1b019654a0af3b4b8bd68fec590b4b/Assets/Samples/Meteorite/Scripts/OutputEventHandlerMultipleRB.cs#L38-L69)

- 将事件位置和速度分别作为点、向量变换到世界空间，再分发受力。
- **可借用**　先统一落点与法线的空间，视觉碎片和真实物理分开。
- **边界**　联机特效不能替服务端决定击退或伤害。

## C03

**Three.quarks · 子发射触发**  ·  粒子 / 命中 / 消散

源码片段 · EmitSubParticleSystem.ts L49-L66 · [代码页](https://github.com/Alchemist0823/three.quarks/blob/9d0445c5949c7da570f412ad7007efecd0357886/packages/quarks.core/src/behaviors/EmitSubParticleSystem.ts#L49-L66)

- 更新、出生、寿命结束是分开的发射入口。
- **可借用**　弹丸抵达、消失与命中要分清，先选触发原因，防止重复爆开。
- **边界**　死亡事件也可能是自然超时，不等于打中敌人。

## C04

**Three.quarks · 按距离发射**  ·  位移 / 粒子 / 拖尾

源码片段 · ParticleSystem.ts L1105-L1119 · [代码页](https://github.com/Alchemist0823/three.quarks/blob/9d0445c5949c7da570f412ad7007efecd0357886/packages/three.quarks/src/ParticleSystem.ts#L1105-L1119)

- 依据世界位移累积发射量，取整后留下余程。
- **可借用**　移动时按距离定密度，静止时不积一团。大跳转重置历史。
- **边界**　传送断带是本项目建议，不能说示例替你处理了。

## C05

**Godot · 热扰动**  ·  屏幕 / 热浪 / 空间

源码片段 · mirage.gdshader L3-L14 · [代码页](https://github.com/godotengine/godot-demo-projects/blob/64e8cd6dd1495acf1dfa1461d632b9b18abeab0e/2d/screen_space_shaders/shaders/mirage.gdshader#L3-L14)

- 简短例子用屏幕坐标和时间调整采样位置。
- **可借用**　先做局部压力或热浪遮罩，再给小幅偏移，出界时退零。
- **边界**　原例是全屏波动，不能直接套给每次受击。

## C06

**Godot · 图形描边**  ·  界面 / 状态 / 选中

源码片段 · outline.gdshader L3-L37 · [代码页](https://github.com/godotengine/godot-demo-projects/blob/64e8cd6dd1495acf1dfa1461d632b9b18abeab0e/2d/sprite_shaders/shaders/outline.gdshader#L3-L37)

- 从纹理像素步长与邻域透明度求边缘。
- **可借用**　交互高亮和危险提示先看外轮廓，再加间歇亮点。
- **边界**　缩放和透明边填充要实测，不把描边当穿墙提示。

## C07

**Bevy Hanabi · 吸引与排斥**  ·  空间 / 蓄力 / 粒子

源码片段 · force_field.rs L88-L105 · [代码页](https://github.com/djeedai/bevy_hanabi/blob/e5d32795d0c1f70c5730661ddf79cb53d3ce3b6d/examples/demo/force_field.rs#L88-L105)

- 示例区分加速度、接近球面的目标半径和最大吸引速度。
- **可借用**　引力场近中心减速或贴面回旋，吸入预兆与喷发方向相反。
- **边界**　不模拟全部物理，质量预算不足时优先保留方向。

## C08

**Bevy Hanabi · 连接带寿命**  ·  轨迹 / 拖尾 / 粒子

源码片段 · ribbon.rs L130-L149 · [代码页](https://github.com/djeedai/bevy_hanabi/blob/e5d32795d0c1f70c5730661ddf79cb53d3ce3b6d/examples/demo/ribbon.rs#L130-L149)

- 连续带依赖样本顺序，中途粒子先死会破坏连接。
- **可借用**　按轨迹分组，主体按序消退，局部撕口用材质或显式分段。
- **边界**　随机寿命可给脱离碎片，不能不加区分地用于主带。

## C09

**Godot · 局部体积雾**  ·  环境 / 天气 / 场景

样例说明 · README.md L3-L15 · [出处](https://github.com/godotengine/godot-demo-projects/blob/64e8cd6dd1495acf1dfa1461d632b9b18abeab0e/3d/volumetric_fog/README.md#L3-L15)

- 官方样例比较移动雾体和局部体积效果。
- **可借用**　将走廊、门缝、室外的雾分区，过门检查视线恢复。
- **边界**　只读示例说明，未在本机运行该渲染器。

## C10

**Godot Shaders · 极坐标弧**  ·  刀光 / 着色器

社区源码 · 片元函数约第 114–149 行 · [代码页](https://godotshaders.com/shader/sword-slash-arc/)

- 根据半径和极角确定弧段，用推进量、带长以及边缘宽度分别控制形状。
- **可借用**　适合纯刀光样片与脱体斩波，建立正反方向检查。
- **边界**　不以圆弧反推动作。使用本项目的等价数学，不照抄倒序平滑函数。

## C11

**Godot Shaders · 火焰斩**  ·  元素 / 着色器 / 消散

社区源码 · 片元阶段 · [代码页](https://godotshaders.com/shader/slash-shader/)

- 把噪声变形、闪动和淡出控制拆开。
- **可借用**　火焰可让边部扰动，亮面保持稳定。裂缘能借遮罩，不借整片流动。
- **边界**　时间噪声不能当作每种材质的生命感。

## C12

**水面 · 岸线与泡沫**  ·  水面 / 环境 / 材质

源码片段 · water.gdshader L60-L91 · [代码页](https://github.com/Jtfinlay/stylized-water-shader/blob/dc081c527c2d13f66505fe67a7c3a80cced53fc9/Shaders/water.gdshader#L60-L91)

- 根据场景深度与面的距离处理水雾和接触带。
- **可借用**　先找浅滩、物体入水处和近岸交界，再给泡沫局部变化。
- **边界**　投影矩阵、深度范围和透明物可见性随渲染器变。

## C13

**KinoGlitch · 模拟故障**  ·  屏幕 / 异常 / 界面

源码片段 · AnalogGlitch.shader L48-L68 · [代码页](https://github.com/keijiro/KinoGlitch/blob/e102950361c260aba8967d55f14212b5a70f4cce/Assets/Kino/Glitch/Shader/AnalogGlitch.shader#L48-L68)

- 扫描线错位、纵跳与通道偏移各有强度。
- **可借用**　异常干扰选一个方向，压在局部。结束时恢复所有通道。
- **边界**　示例边缘会回绕。面板数字和预警轮廓不能依靠这层。

## C14

**Godot · 消解边界**  ·  变形 / 消散 / 材质

源码片段 · disintegrate_sprite.gdshader L7-L32 · [代码页](https://github.com/GarrickWinter/godot-disintegration-shader/blob/440dde820248ab01f59d040aee880984ac23c9f4/disintegrate_sprite.gdshader#L7-L32)

- 用像素坐标算片元的先后，再和源透明度共同约束显隐。
- **可借用**　让旧体退出和新体显露共享一个局部标量，外部碎屑另计。
- **边界**　逐行地址并非自然裂纹，改成符合题材的场。

## C15

**GDQuest · 地面破裂**  ·  破坏 / 地形 / 裂缝

源码片段 · cracks.gdshader L20-L47 · [代码页](https://github.com/gdquest-demos/godot-visual-effects/blob/647a8f1bcecd0b8634f2abe045abb8433b3b3149/godot/ground_destruction_3d/cracks.gdshader#L20-L47)

- 裂缝着色器把随视角变化的采样和透明切口分开。
- **可借用**　斜视时才需要视差强化，先从正面检查主裂走向。
- **边界**　视差不改变实际地形，不能拿来代替碰撞或挖洞。

## C16

**GDQuest · 枪口闪光**  ·  弹道 / 发射 / 枪械

源码片段 · muzzle_flash.gdshader L30-L47 · [代码页](https://github.com/gdquest-demos/godot-visual-effects/blob/647a8f1bcecd0b8634f2abe045abb8433b3b3149/godot/muzzle_flash_3d/muzzle_flash.gdshader#L30-L47)

- 发射速率与缩放曲线相连，亮形受观察方向影响。
- **可借用**　枪口、曳光和墙上落点分三次检查。单发只认一次开火事件。
- **边界**　连续相位适合演示，实战不能让停火后还按频率闪。

## C17

**GDQuest · 压力波侵蚀**  ·  冲击 / 消散 / 材质

源码片段 · shockwave.gdshader L5-L16 · [代码页](https://github.com/gdquest-demos/godot-visual-effects/blob/647a8f1bcecd0b8634f2abe045abb8433b3b3149/godot/stylized_explosion_3d/shockwave.gdshader#L5-L16)

- 噪声参与覆盖，侵蚀阈值与过渡宽度可分调。
- **可借用**　波的半径、带宽和退场是三件事，先定传播再调边。
- **边界**　阈值宽度必须有非零下限，尖线缩小后注意断闪。

## C18

**GDQuest · 藤蔓生长**  ·  召唤 / 束缚 / 环境

源码片段 · vines.gdshader L7-L27 · [代码页](https://github.com/gdquest-demos/godot-visual-effects/blob/647a8f1bcecd0b8634f2abe045abb8433b3b3149/godot/vines_3d/vines.gdshader#L7-L27)

- 生长、厚度和局部偏移分别控制，形体有明确的长轴。
- **可借用**　沿根到尖分发进度，缠绕段确认目标后再收紧。
- **边界**　附着到移动物需再考虑坐标归属和解缚路径。

## C19

**GDQuest · 草被风压**  ·  环境 / 天气 / 植被

源码片段 · foliage_wind_grass.gdshader L30-L44 · [代码页](https://github.com/gdquest-demos/godot-shaders/blob/158a4905165afc27cd8f91e4b296aa7ba41c1df0/godot/Demos/WindTrees/foliage_wind_grass.gdshader#L30-L44)

- 风向和噪声控制弯曲量，顶点颜色充当局部权重，并减小拉伸。
- **可借用**　固定根部，草梢比树干更快响应，同向但不同幅。
- **边界**　需核资产通道，不能假定项目中红色通道空闲。

## C20

**2D VFX Lite · 环形遮罩**  ·  界面 / 拾取 / 预警

源码片段 · fx2d_ring.gdshader L7-L38 · [代码页](https://github.com/REEBO0/godot-stylized-2d-vfx-lite/blob/0fb078c21e463fe16e93ee25dbb8ca970196e2d3/addons/reeboo_fx2d/shaders/fx2d_ring.gdshader#L7-L38)

- 环半径、带宽、侵蚀和外围晕有独立控制。
- **可借用**　面板反馈和小型拾取保留单一扩环，让主体先被认出。
- **边界**　演出环可破，判定环必须可靠。衰减用有序的平滑边界。

## C21

**Daniel Ilett · 模块化护罩**  ·  防护 / 格挡 / 成本

样例说明 · README.md L1-L13 · [出处](https://github.com/daniel-ilett/shaders-stylised-shield/blob/1c12f30c44f579fa14fa6ffb84900309339f09b6/README.md#L1-L13)

- 样例说明护罩可分模块开关，项目分有护盾、交界与火花。
- **可借用**　关闭所有装饰检查挡面，再逐个加受力位置和破裂。
- **边界**　只看源码树与文档，没有将示例图节点导入游戏。
