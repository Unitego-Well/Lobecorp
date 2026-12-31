# 示例库 · 弹道、挥击、光束、命中

[对照总表](README.md) · [技能入口](../../SKILL.md) · 本页 45 条

看前沿、中心轴、长宽关系和接触点。

B 沿用[原目录](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/docs/CATALOG.md)编号。G 表示同一条的重点拆解别号。所有条目看过缩略图，只有标出实现片段的条目据代码说明。模块入口用于定位，未执行网页演示。

## B001

**火球**  ·  弹道 / 火焰 / 碰撞

库内预览图 · fireball · [示例页](https://00gamedevs.com/en/effects/fireball/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/fireball.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/projectiles/fireball.js)

- 钝亮头配单向尖尾，对照墙面前后的边界。
- **可借用**　球心保持有体积的暗部，热边挤到来向，撞墙时先收窄长尾。
- **边界**　预览里看不出碰撞流程。拿墙角试，热边不能在墙后多走一截。

## B002

**电浆团**  ·  弹道 / 雷电 / 科技

库内预览图 · plasma-bolt · [示例页](https://00gamedevs.com/en/effects/plasma-bolt/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/plasma-bolt.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/projectiles/plasma-bolt.js)

- 亮头只有一点，外围电丝靠近轴心收束。
- **可借用**　把电纹限制在壳内几条连接处，飞行时让质心比触须更稳定。
- **边界**　去色后看是否还认得头部，外电丝不应把弹体读大一倍。

## B003

**冰片命中**  ·  命中 / 冰 / 地形

库内预览图 · ice-shard · [示例页](https://00gamedevs.com/en/effects/ice-shard/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/ice-shard.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/projectiles/ice-shard.js)

- 锐角冰簇落在平面印记上，散块集中在一侧。
- **可借用**　先在接触面立一个折角，再从同一根部分出大小两组碎冰。
- **边界**　分辨这是短命碎片还是可阻挡的冰刺，必要时取消留地轮廓。

## B004

**奥术追弹**  ·  弹道 / 追踪 / 多目标

库内预览图 · arcane-missile · [示例页](https://00gamedevs.com/en/effects/arcane-missile/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/arcane-missile.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/projectiles/arcane-missile.js)

- 多个箭头清楚分离，交叉拖痕只作方向辅助。
- **可借用**　只让实弹尖头表明数量。转弯前后以方向切线修改短尾。
- **边界**　交叉尾巴容易多算一发。目标失效时按实际逻辑退弹或继续。

## B005

**细束常态 · G11**  ·  光束 / 持续

预览图＋源码 · legacy.js L9732-L9743 · continuous-beam · [示例页](https://00gamedevs.com/en/effects/continuous-beam/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/continuous-beam.webp) · [实现片段](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/runtime/legacy.js#L9732-L9743) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/beams/continuous-beam.js)

- 纤细白线配小型发射环和末端火点，中间大段保持单纯。共用光束分支分别设置两端亮斑。
- **可借用**　与 [G08](library-strike.md#b091) 对比设计持续期间的低强度层级。
- **边界**　薄线缩图易断，先看目标视距。

## B006

**脉冲束**  ·  光束 / 脉冲 / 计时

库内预览图 · pulse-beam · [示例页](https://00gamedevs.com/en/effects/pulse-beam/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/pulse-beam.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/beams/pulse-beam.js)

- 细轴上断续亮段与细圆环表示节拍。
- **可借用**　把连续的弱轴和移到接收端的亮段拆开，抵达时再让末端应答。
- **边界**　发射声、脉冲峰与真实受击的关系要单独核对。

## B007

**蓄力光炮 · G07**  ·  光束 / 蓄力

预览图＋源码 · legacy.js L8146-L8163 · charged-beam · [示例页](https://00gamedevs.com/en/effects/charged-beam/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/charged-beam.webp) · [实现片段](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/runtime/legacy.js#L8146-L8163) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/beams/charged-beam.js)

- 黄白轴线连接两端，发射口有聚光。对应分支将一组粒子向内收拢，另一组等释放时展开。
- **可借用**　预备阶段让力线内聚，发射时把能量交给轴线。
- **边界**　示例时长与施法时钟分开，不能照抄秒数。

## B008

**折线电弧**  ·  雷电 / 束线 / 链式

库内预览图 · arc-ray · [示例页](https://00gamedevs.com/en/effects/arc-ray/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/arc-ray.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/beams/arc-ray.js)

- 两端强节点之间只有一根清楚主线。
- **可借用**　主干接稳两端，弯折受两端距离约束，末梢短叉晚一点灭。
- **边界**　整根每帧改形会显得抖，分叉也不代表多了命中目标。

## B014

**电能迸发**  ·  雷电 / 冲击 / 地印

库内预览图 · energy-burst · [示例页](https://00gamedevs.com/en/effects/energy-burst/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/energy-burst.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/explosions/energy-burst.js)

- 多条折线共根，地环限定接触点。
- **可借用**　先点一个共同根部，主支沿冲量方向拉开，末端短落地线交代尺度。
- **边界**　电弧不应爬到明明未触碰的邻近角色身上。

## B026

**冰轮**  ·  弹道 / 冰 / 旋转

库内预览图 · frost-wheel · [示例页](https://00gamedevs.com/en/effects/frost-wheel/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/frost-wheel.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/projectiles/frost-wheel.js)

- 外齿围着空心，短尾朝向一侧。
- **可借用**　保持外齿半径可读，用少量缺齿和短尾表达自转及平移。
- **边界**　无拖痕时单靠对称结构容易看成静止法阵。

## B029

**圣辉射线**  ·  光束 / 引导 / 连接

库内预览图 · radiant-beam · [示例页](https://00gamedevs.com/en/effects/radiant-beam/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/radiant-beam.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/beams/radiant-beam.js)

- 两端细纹限制细亮轴，装饰避开中心线。
- **可借用**　端点纹样有明确接收方向，束中降低细节，接通时才点亮内芯。
- **边界**　治疗连接不要误用持续切割的高温击穿反馈。

## B032

**暗影旋刃**  ·  弹道 / 飞斩 / 回旋

库内预览图 · shadow-glaive · [示例页](https://00gamedevs.com/en/effects/shadow-glaive/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/shadow-glaive.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/projectiles/shadow-glaive.js)

- 实心暗弯刃的后方有较淡的重复轮廓。
- **可借用**　飞出的主体只保一枚实刃，其余残影弱化厚度与重边，返程重定尾部。
- **边界**　同屏往返时不能把影子做成同样可碰的第二枚。

## B042

**汲取连线**  ·  状态 / 汲取 / 连接 / 持续

库内预览图 · soul-siphon · [示例页](https://00gamedevs.com/en/effects/soul-siphon/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/soul-siphon.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/beams/soul-siphon.js)

- 泪滴尖端指向一致，两端各有独立锚点。
- **可借用**　供体收缩、束中标记偏向接收端、接收端短亮。三者共享方向。
- **边界**　交换施受双方重看一遍。断连后不要再给接收提示。

## B044

**霜枪坠落**  ·  弹道 / 冰 / 落点

库内预览图 · frost-lance-rain · [示例页](https://00gamedevs.com/en/effects/frost-lance-rain/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/frost-lance-rain.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/explosions/frost-lance-rain.js)

- 菱形尖端和地面破片落在同一条竖线上。
- **可借用**　霜枪与落点保持同轴，落体结束后才让地面碎片向外打开。
- **边界**　多人分散落点不能全部共用一个中心爆光。

## B045

**毒液喷流**  ·  元素 / 毒 / 液体 / 喷射

库内预览图 · venom-stream · [示例页](https://00gamedevs.com/en/effects/venom-stream/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/venom-stream.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/beams/venom-stream.js)

- 两条薄带互绕，末端飞出大小不同的液滴。
- **可借用**　连片的液束交代压力，脱落液滴受重力沿切线离开。
- **边界**　转向时旧液滴不随新朝向倒转，碰墙阻断后缩短主带。

## B049

**苍蓝平扫**  ·  刀光 / 扫击 / 轨迹

库内预览图 · azure-sweep · [示例页](https://00gamedevs.com/en/effects/azure-sweep/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/azure-sweep.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/azure-sweep.js)

- 外缘很细，宽暗面与缺口显出单次扫幅。
- **可借用**　宽暗面保留一条连续的脊，局部切口吻合发力方向。
- **边界**　光面和动作分开诊断。不能为了对正形状去拧手腕。

## B050

**刃根与刃尖采样 · G01**  ·  刀光 / 轨迹

预览图＋源码 · legacy.js L12891-L12931 · weapon-smear · [示例页](https://00gamedevs.com/en/effects/weapon-smear/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/weapon-smear.webp) · [实现片段](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/runtime/legacy.js#L12891-L12931) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/weapon-smear.js)

- 示例有一片从剑身拖出的蓝色薄面。实现把两个局部端点变换到世界空间，按样本年龄衰减并在大跳变时清空。
- **可借用**　近战先核对实刃、时间戳与断带事件。镰刀补刃腹采样。
- **边界**　示例面很平，局部端点无法证明弯镰刃面朝向，阈值也不通用。

## B051

**空间环扫**  ·  空间 / 空气 / 折射

库内预览图 · spatial-sweep · [示例页](https://00gamedevs.com/en/effects/spatial-sweep/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/spatial-sweep.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/spatial-sweep.js)

- 浅线留出弧内大面积环境，适合测试折射。
- **可借用**　先画一条连续但偏弱的扫线，再用背景局部错开提示压力。
- **边界**　没有背景纹理时折射不明显，需要保留可辨边缘。

## B052

**局部折射拖尾 · G05**  ·  刀光 / 屏幕 / 裂缝

预览图＋源码 · legacy.js L12774-L12800 · spatial-smear · [示例页](https://00gamedevs.com/en/effects/spatial-smear/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/spatial-smear.webp) · [实现片段](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/runtime/legacy.js#L12774-L12800) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/spatial-smear.js)

- 预览中地格透过刃面，前缘呈锐线。着色器用屏幕导数求局部方向，裁掉范围外采样并控制边沿。
- **可借用**　先做独立的压力遮罩，画幅边缘把位移退回零。
- **边界**　要有可采样的背景，不能靠整屏扭曲掩盖断轨。

## B054

**电箭撞击**  ·  命中 / 弹道 / 雷电

库内预览图 · electric-magic-arrow-strike · [示例页](https://00gamedevs.com/en/effects/electric-magic-arrow-strike/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/electric-magic-arrow-strike.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/projectiles/electric-magic-arrow-strike.js)

- 弹道轴线与方块相交，横向电叉围在交点附近。
- **可借用**　让箭尖和电叉共用实际撞点。弹体避开障碍时不生成击中分叉。
- **边界**　从静帧不能判断先后，需另测擦边、近身、连续碰撞。

## B061

**主体遮罩与冲击帧 · G06**  ·  屏幕 / 命中

预览图＋源码 · impactFrame.js L650-L656 · impact-frame · [示例页](https://00gamedevs.com/en/effects/impact-frame/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/impact-frame.webp) · [实现片段](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/runtime/impactFrame.js#L650-L656) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/screen/impact-frame.js)

- 黑块轮廓保留在白色放射中心。代码分读画面亮度与主体遮罩。
- **可借用**　把受击体、背景、攻击白锋分开，短暂改变背景对比后立即恢复。
- **边界**　透明对象和自定义变形需核对遮罩支持。禁用强闪时方向也应清楚。

## B064

**持续放电**  ·  雷电 / 持续 / 连接

库内预览图 · sustained-arc · [示例页](https://00gamedevs.com/en/effects/sustained-arc/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/sustained-arc.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/beams/sustained-arc.js)

- 节点留在两极，主电路前面实、支路后面虚。
- **可借用**　低亮主路持续接通，强脉冲仅在结算时传到节点。
- **边界**　目标失效和视线被挡要按真实规则分开处理。

## B065

**星刃灾变**  ·  爆发 / 终结 / 冲击 / 星芒

库内预览图 · starblade-cataclysm · [示例页](https://00gamedevs.com/en/effects/starblade-cataclysm/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/starblade-cataclysm.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/beams/starblade-cataclysm.js)

- 中心大交叉压住外围细金粉。
- **可借用**　让一长一短的轴交叉定下打点，外围金点在峰值后才够明显。
- **边界**　交叉若没有接触依据，会被误认成瞄准提示。

## B066

**星刃爆破**  ·  爆发 / 爆炸 / 空气 / 火焰

库内预览图 · starblade-explosion · [示例页](https://00gamedevs.com/en/effects/starblade-explosion/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/starblade-explosion.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/explosions/starblade-explosion.js)

- 顶部火团与底端横环交叉，中心保留暗影。
- **可借用**　主形向上翻，地面环沿水平扩开，中心留给黑色缺口或目标。
- **边界**　俯视和贴地看会合成不同形状，别在一个镜头里决定全部宽度。

## B069

**墨色弧线**  ·  屏幕 / 笔触 / 刀光 / 空气

库内预览图 · comic-ink-arcs · [示例页](https://00gamedevs.com/en/effects/comic-ink-arcs/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/comic-ink-arcs.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/explosions/comic-ink-arcs.js)

- 三组干刷细痕留出大面积中央空白。
- **可借用**　把几束有断笔的细痕用在主扫面退去后，露出中间的动作。
- **边界**　空心笔触只够提示余势，独立使用容易显得太轻。

## B070

**霜矛**  ·  弹道 / 冰 / 突刺

库内预览图 · ice-lance-study · [示例页](https://00gamedevs.com/en/effects/ice-lance-study/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/ice-lance-study.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/projectiles/ice-lance-study.js)

- 冰体尖端与外绕细线有粗细差。
- **可借用**　冰体尖端自带方向，绕线收在后半程，冷雾只拖在尾端。
- **边界**　高速时先减缠线和反光，再检查矛尖位置。

## B075

**符阵箭雨**  ·  范围 / 法阵 / 弹道 / 多目标

库内预览图 · arcane-arrow-rain · [示例页](https://00gamedevs.com/en/effects/arcane-arrow-rain/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/arcane-arrow-rain.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/arcane-arrow-rain.js)

- 金色落点受紫环约束，先读圈再读箭。
- **可借用**　把一个总范围与每一组落点分开，尖端和小地印保持成对。
- **边界**　中心多次命中要留下观察空隙，别让范围标记重复变亮。

## B076

**天降箭阵**  ·  范围 / 箭雨 / 区域 / 纵深

库内预览图 · celestial-arrow-rain · [示例页](https://00gamedevs.com/en/effects/celestial-arrow-rain/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/celestial-arrow-rain.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/celestial-arrow-rain.js)

- 箭簇与倾斜环形成不同深度，留出落点间隙。
- **可借用**　远端稀、近端强，留一条能看清将落何处的通道。
- **边界**　虚实与真实伤害分开，不能让装饰性远箭误导躲避。

## B078

**多道剑波 · G17**  ·  飞斩 / 多目标

预览图 · energy-sword-wave · [示例页](https://00gamedevs.com/en/effects/energy-sword-wave/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/energy-sword-wave.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/energy-sword-wave.js)

- 多道蓝白弧各有前缘与接地点，顶部有聚拢点。
- **可借用**　按真实波次安排间距，每道给可辨的朝向。
- **边界**　勿让多排亮弧虚报攻击次数。

## B081

**焰弹**  ·  弹道 / 火焰 / 飞弹 / 伴随

库内预览图 · flame-magic-bolt · [示例页](https://00gamedevs.com/en/effects/flame-magic-bolt/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/flame-magic-bolt.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/projectiles/flame-magic-bolt.js)

- 黄色主芯旁有几个小的暖色亮点。
- **可借用**　主芯持续占最高对比，外围火点只绕后半截，碰撞时压缩成一个击点。
- **边界**　尽量不让陪衬的小火点脱离弹道，避免多目标错觉。

## B083

**交叠斩弧 · G02**  ·  刀光 / 多目标 / 退场

预览图＋源码 · thousandSlashes.js L281-L305 · thousand-slashes · [示例页](https://00gamedevs.com/en/effects/thousand-slashes/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/thousand-slashes.webp) · [实现片段](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/runtime/thousandSlashes.js#L281-L305) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/thousand-slashes.js)

- 几道红色长弧在空间中交错。代码中前沿、尾沿各有时间曲线，横向另算亮缘和内层。
- **可借用**　同一弧中让锋先到、尾后退。用错峰安排连击，给上一刀留断口。
- **边界**　只取分时思想。移植遮罩时检查上下界和混合顺序，不把多弧叠给一次普通挥击。

## B084

**黑色雷击**  ·  雷电 / 反差 / 命中

库内预览图 · dark-lightning · [示例页](https://00gamedevs.com/en/effects/dark-lightning/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/dark-lightning.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/dark-lightning.js)

- 粗黑主路嵌金色细线，支路比命中点弱。
- **可借用**　暗主干承担体积，亮细线落在其中少数折点，接地才给强光。
- **边界**　浅底和深底都要测。黑雷在暗场需和邻近形体分开。

## B085

**空中连续斩波 · G19**  ·  飞斩 / 多目标

预览图 · energy-blade-flying-slash · [示例页](https://00gamedevs.com/en/effects/energy-blade-flying-slash/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/energy-blade-flying-slash.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/energy-blade-flying-slash.js)

- 前后错开的蓝色弯面沿纵深逐个缩小，暗部让各片分离。
- **可借用**　用间距、亮度和透视划分批次。
- **边界**　只看静态层次，不据此推断各击相隔几帧。

## B087

**跨空落矢**  ·  弹道 / 传送 / 箭雨 / 多目标

库内预览图 · hyperdimensional-meteor-arrow · [示例页](https://00gamedevs.com/en/effects/hyperdimensional-meteor-arrow/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/hyperdimensional-meteor-arrow.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/hyperdimensional-meteor-arrow.js)

- 高处多个门与倾斜落线成对，避免末端白成一片。
- **可借用**　开口方向和射出轴一致，发射口先弱，地面反馈后强。
- **边界**　多个门户同时开闭时保留落点之间的缝，先给最近威胁。

## B089

**天降炎剑**  ·  召唤 / 坠落 / 火焰

库内预览图 · fire-god-sword · [示例页](https://00gamedevs.com/en/effects/fire-god-sword/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/fire-god-sword.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/fire-god-sword.js)

- 大圆盘压住倒锥，尖端给出下落方向。
- **可借用**　让高位圆盘先给出蓄势，尖端下压才响应地面，落地后圆盘退暗。
- **边界**　低天花板切换到近地备选，保持实际落点不变。

## B091

**法阵与持续强束 · G08**  ·  光束 / 法阵 / 命中

预览图＋源码 · darkAnnihilationBeam.js L189-L259 · dark-annihilation-beam · [示例页](https://00gamedevs.com/en/effects/dark-annihilation-beam/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/dark-annihilation-beam.webp) · [实现片段](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/runtime/darkAnnihilationBeam.js#L189-L259) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/beams/dark-annihilation-beam.js)

- 粉色环阵、白热束身、接触碎屑是三个不同焦点。实现单列撞击法线、地面响应和多级撞击表现。
- **可借用**　为起点、主体、落点各留一个控制量。空射时关掉地面反馈。
- **边界**　重招的发光和碎石预算不适合全程常驻。

## B095

**五雷枪阵**  ·  雷电 / 阵列 / 多目标

库内预览图 · five-thunder-lances · [示例页](https://00gamedevs.com/en/effects/five-thunder-lances/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/five-thunder-lances.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/five-thunder-lances.js)

- 多根竖向主干有独立落点，旁支易挤成一片。
- **可借用**　每根主枪只配一个可辨落点，叠到同一位置时合并周围的电枝。
- **边界**　多人视角先保最相近的危险边界，减少互相遮住的闪光。

## B099

**冲击帧乙**  ·  屏幕 / 冲击 / 反例

库内预览图 · impact-frame-2 · [示例页](https://00gamedevs.com/en/effects/impact-frame-2/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/impact-frame-2.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/screen/impact-frame-2.js)

- 近白放射中保留暗环与入射十字，强闪上限。
- **可借用**　取中心短轴和暗环的负形，缩到接触附近，给弱动效版本保留形状。
- **边界**　接近全白的放射只用于对照，勿转成高频反相闪烁。

## B101

**定点剑阵**  ·  弹道 / 法阵 / 召唤

库内预览图 · precision-sword-rain · [示例页](https://00gamedevs.com/en/effects/precision-sword-rain/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/precision-sword-rain.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/precision-sword-rain.js)

- 小门围成穹顶，矛尖需能追溯到各自起点。
- **可借用**　按目标配对发射口，蓄力时先露尖端，发射后空门先降亮度。
- **边界**　若视野里同时有太多门，优先保留行进中的真实弹体。

## B102

**彩虹箭**  ·  弹道 / 速度线 / 反例

库内预览图 · rainbow-arrow · [示例页](https://00gamedevs.com/en/effects/rainbow-arrow/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/rainbow-arrow.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/projectiles/rainbow-arrow.js)

- 多根平行速度线强调水平动势，注意色彩过载。
- **可借用**　把相互平行的线收成一束，亮点只留在真正的箭尖。
- **边界**　彩色分离看久易产生多个弹道的错觉，先试单色版。

## B103

**电浆镖**  ·  弹道 / 雷电 / 速度

库内预览图 · plasma-dart · [示例页](https://00gamedevs.com/en/effects/plasma-dart/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/plasma-dart.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/projectiles/plasma-dart.js)

- 电丝伸出长短不同的旁支，中心仍是一线。
- **可借用**　中心短线稳定指向，电丝长短差集中在后段，弹体停止才换成横向叉。
- **边界**　擦墙时不能让装饰电丝冒充击墙反馈。

## B105

**天幕剑雨**  ·  范围 / 召唤 / 箭雨 / 覆盖

库内预览图 · xianxia-sword-rain · [示例页](https://00gamedevs.com/en/effects/xianxia-sword-rain/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/xianxia-sword-rain.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/xianxia-sword-rain.js)

- 顶端密阵到底部碎点，中空处让下落方向可读。
- **可借用**　上方来源可并成一片，地面留出落点和通行间隔，两端用稀疏长线连接。
- **边界**　避让空间不能靠猜。检查重叠后是否还看得见安全通道。

## B106

**双端收尖与干刷 · G03**  ·  刀光 / 裂缘

预览图＋源码 · fierceSlash.js L1956-L1986 · fierce-slash · [示例页](https://00gamedevs.com/en/effects/fierce-slash/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/fierce-slash.webp) · [实现片段](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/runtime/fierceSlash.js#L1956-L1986) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/fierce-slash.js) · [目录定位](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/docs/CATALOG.md#L166)

- 预览图的亮弧很粗，内侧有两条细弧。程序用沿弧位置抑制端部干刷、控制横向遮罩。
- **可借用**　把裂缘集中在中腹，靠尖端逐渐收掉扰动，先保剪影。
- **边界**　这里的大白面和青色外环会抢走拟态的红面。

## B107

**猩红命中爆点 · G04**  ·  命中 / 裂缘 / 拼刀

预览图＋源码 · crimsonSlashHit.js L2143-L2182 · crimson-slash-hit · [示例页](https://00gamedevs.com/en/effects/crimson-slash-hit/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/crimson-slash-hit.webp) · [实现片段](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/runtime/crimsonSlashHit.js#L2143-L2182) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/explosions/crimson-slash-hit.js)

- 斜切亮线与星爆交于一点，外围红弧并不闭合。实现叠加端部收敛、笔毛与侵蚀。
- **可借用**　先确定受击点，再沿入射方向伸出长刺，局部咬掉暗边。
- **边界**　整团星爆只属于接触事件。斩空时不保留命中中心。

## B109

**离体飞斩 · G16**  ·  飞斩 / 刀光

预览图 · grand-flying-slash · [示例页](https://00gamedevs.com/en/effects/grand-flying-slash/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/grand-flying-slash.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/grand-flying-slash.js)

- 青白前缘向两端收尖，长条碎痕集中在弧后。
- **可借用**　分清运动中的前沿与身后的余势。飞出去的斩波应有自己的世界位置。
- **边界**　不把离体斩波当作贴刃拖尾。
