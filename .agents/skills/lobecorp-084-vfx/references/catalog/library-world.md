# 示例库 · 元素、环境、破坏、庆典

[对照总表](README.md) · [技能入口](../../SKILL.md) · 本页 30 条

把大轮廓、介质和局部触发拆开比较。

B 沿用[原目录](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/docs/CATALOG.md)编号。G 表示同一条的重点拆解别号。所有条目看过缩略图，只有标出实现片段的条目据代码说明。模块入口用于定位，未执行网页演示。

## B013

**火焰爆炸**  ·  爆发 / 爆炸 / 火焰 / 烟尘

库内预览图 · fire-explosion · [示例页](https://00gamedevs.com/en/effects/fire-explosion/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/fire-explosion.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/explosions/fire-explosion.js)

- 黑烟团的上缘仍有火，地环另读。
- **可借用**　亮核压住一拍，再让暗烟从里翻出，地面环按受力面外推。
- **边界**　不要让烟团继承火核全部亮度。烟散时检查目标是否恢复可见。

## B015

**冲击波与尘团 · G09**  ·  冲击 / 环境 / 落地

预览图＋源码 · legacy.js L10144-L10200 · shockwave · [示例页](https://00gamedevs.com/en/effects/shockwave/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/shockwave.webp) · [实现片段](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/runtime/legacy.js#L10144-L10200) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/explosions/shockwave.js)

- 薄环围绕分簇尘团。代码用不同扩张、滚动和抬升曲线拆开形体。
- **可借用**　速度快的压力边先走，重尘随后抬升，并给落点留洞。
- **边界**　只在接触成立时启动。悬空挥击不平白扬起地尘。

## B016

**冰体崩解**  ·  破坏 / 冰 / 碎块

库内预览图 · ice-shatter · [示例页](https://00gamedevs.com/en/effects/ice-shatter/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/ice-shatter.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/explosions/ice-shatter.js)

- 大尖峰与悬起碎块方向一致，根部夹低雾。
- **可借用**　用两三个大切面保持原轮廓，脱落时旋转揭出暗背面。
- **边界**　薄雾退得晚也不该掩住地面是否能通行。

## B017

**风旋**  ·  空气 / 旋风 / 控制

库内预览图 · wind-vortex · [示例页](https://00gamedevs.com/en/effects/wind-vortex/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/wind-vortex.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/vortices/wind-vortex.js)

- 浅灰卷带裹空，下方尘托给出尺度。
- **可借用**　用中空轮廓与少量卷起的尘说明风柱，近地旋向和上部一致。
- **边界**　每层都画整圈会像弹簧。低角度检查中心仍透气。

## B018

**尘旋**  ·  天气 / 尘土 / 牵引

库内预览图 · dust-devil · [示例页](https://00gamedevs.com/en/effects/dust-devil/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/dust-devil.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/vortices/dust-devil.js)

- 主卷风裹细石，低层占地与上端分开。
- **可借用**　低层细石表现横向牵引，尘体上升稍迟，远处只留来向。
- **边界**　装饰小石不能在落地后像可捡物。

## B019

**火旋**  ·  元素 / 火焰 / 旋风 / 持续

库内预览图 · fire-vortex · [示例页](https://00gamedevs.com/en/effects/fire-vortex/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/fire-vortex.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/vortices/fire-vortex.js)

- 暖色大形被少数暗缺口切开，碎片顺势。
- **可借用**　用一大一小两段暖面围住暗孔。热端明亮，离开气流的火屑迅速冷却。
- **边界**　亮面压满会失去空心，也会吞掉人物。

## B020

**能量旋涡**  ·  空间 / 牵引 / 能量

库内预览图 · energy-vortex · [示例页](https://00gamedevs.com/en/effects/energy-vortex/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/energy-vortex.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/vortices/energy-vortex.js)

- 紫色块面相叠，底雾弱于上方翻折。
- **可借用**　先交代厚的外唇与薄的内沿，涡心留下可见的收拢方向。
- **边界**　吸入、推出需有相反的运动，不能只靠改色区别。

## B021

**烟柱**  ·  环境 / 烟尘 / 设施 / 持续

库内预览图 · smoke-column · [示例页](https://00gamedevs.com/en/effects/smoke-column/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/smoke-column.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/smoke/smoke-column.js)

- 上端雾团宽，下端连续窄，便于和瞬时烟区分。
- **可借用**　源头对准烟囱或破口，底部续发，上部扩张后接环境风向。
- **边界**　设备关闭时先断根，已离口的烟应独立排空。

## B022

**贴地雾**  ·  环境 / 雾 / 空气 / 远景

库内预览图 · ground-fog · [示例页](https://00gamedevs.com/en/effects/ground-fog/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/ground-fog.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/smoke/ground-fog.js)

- 低矮薄团靠空隙分层，边缘比中心柔。
- **可借用**　薄片之间留出地面通道，靠近平地的层硬一些，向上快速变软。
- **边界**　浅色预警被雾抹平时先减雾在预警附近的覆盖。

## B023

**蒸汽喷口**  ·  环境 / 蒸汽 / 设施 / 喷射

库内预览图 · steam-jet · [示例页](https://00gamedevs.com/en/effects/steam-jet/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/steam-jet.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/smoke/steam-jet.js)

- 窄根接分离宽顶，根部要锚在喷口。
- **可借用**　把压力高时的窄束与脱离后的逸散分开，停阀时喷口先干净。
- **边界**　要和热饮的柔烟区别开，后者没有高压喷头。

## B024

**短烟团**  ·  环境 / 烟尘 / 瞬时 / 接地

库内预览图 · smoke-puff · [示例页](https://00gamedevs.com/en/effects/smoke-puff/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/smoke-puff.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/smoke/smoke-puff.js)

- 扁散的灰团边缘互叠，适合短促喷出。
- **可借用**　将扁烟按脚掌或落点朝外推出，用宽度增加表现减速。
- **边界**　连续走动时不累积成遮路烟幕。

## B025

**扑面火团**  ·  元素 / 火焰 / 爆发 / 近景

库内预览图 · flame-surge · [示例页](https://00gamedevs.com/en/effects/flame-surge/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/flame-surge.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/explosions/flame-surge.js)

- 火团内有一片近白的亮区，外缘只留少量突起。
- **可借用**　让一块高温面承担冲量，突出的一角交代冲来的方向。
- **边界**　镜头被覆盖时换成贴目标的小爆芯，保住视野。

## B028

**单点天雷**  ·  雷电 / 落雷 / 预警

库内预览图 · thunder-strike · [示例页](https://00gamedevs.com/en/effects/thunder-strike/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/thunder-strike.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/explosions/thunder-strike.js)

- 上下节点与粗主干连成一条，旁叉细而短。
- **可借用**　地上先留标记，临击出现粗干，分支只在根部附近冒出。
- **边界**　实际落点若移动，预告的锁定时机须能看出。

## B033

**潮涌**  ·  元素 / 水 / 波浪 / 空气

库内预览图 · tidal-surge · [示例页](https://00gamedevs.com/en/effects/tidal-surge/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/tidal-surge.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/explosions/tidal-surge.js)

- 弧面用深浅分出波峰与厚度，圆钝面只借水感。
- **可借用**　将迎面浪峰画成一片厚弧，背面暗下去，白沫只沿翻折处跑。
- **边界**　透明水面交叠后检查远侧目标，去掉浪花也应能认出来向。

## B036

**螺旋气流**  ·  空气 / 气流 / 弹道

库内预览图 · spiral-gale · [示例页](https://00gamedevs.com/en/effects/spiral-gale/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/spiral-gale.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/projectiles/spiral-gale.js)

- 宽窄不同的线束交替包住透明中段。
- **可借用**　把绕线当作空气受挤后的形状，用中心留白呈现推力。
- **边界**　不要沿整条线均匀切段，确认侧面不会只剩一条虚线。

## B038

**岩浆裂地**  ·  环境 / 熔岩 / 地裂 / 范围

库内预览图 · magma-fissure · [示例页](https://00gamedevs.com/en/effects/magma-fissure/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/magma-fissure.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/explosions/magma-fissure.js)

- 窄亮缝穿过不规则暗石，分支短于主线。
- **可借用**　让裂隙沿一条骨干生长，支路长短不齐，余红从边缘向根部冷却。
- **边界**　美术分支若超出范围，降为暗裂，不要提示额外危险。

## B046

**植被 · 阵风和颤动 · G24**  ·  环境 / 自然 / 空气

预览图＋源码 · legacy.js L6762-L6772 · painterly-grass · [示例页](https://00gamedevs.com/en/effects/painterly-grass/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/painterly-grass.webp) · [实现片段](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/runtime/legacy.js#L6762-L6772) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/environment/painterly-grass.js)

- 风向函数组合根部位置、不同速率的波与个体相位。
- **可借用**　先让同片草丛一起承接阵风，再给近处少量末梢差异。
- **边界**　过强随机会破坏整体风向。未测试复用性能。

## B056

**空爆暗烟**  ·  爆发 / 爆炸 / 烟尘 / 空中

库内预览图 · billowing-airburst · [示例页](https://00gamedevs.com/en/effects/billowing-airburst/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/billowing-airburst.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/explosions/billowing-airburst.js)

- 亮边勾出暗团，碎火点是低面积陪衬。
- **可借用**　把爆点埋在低亮团中，明边从受光一侧重新显出体积。
- **边界**　避免烟和火同时达到最大面积，尤其是仰视时。

## B067

**交互贴地薄雾 · G10**  ·  环境 / 地形

预览图＋源码 · groundFog.js L295-L311 · interactive-ground-fog · [示例页](https://00gamedevs.com/en/effects/interactive-ground-fog/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/interactive-ground-fog.webp) · [实现片段](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/runtime/groundFog.js#L295-L311) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/smoke/interactive-ground-fog.js)

- 薄雾围着障碍局部变化。实现由高度查询建立地形数据，独立处理扰动。
- **可借用**　有高差时先确认地表和障碍，再让风压影响局部。
- **边界**　不能据这张图认定已模拟真实流体。无高度数据时缩小范围。

## B068

**翻滚火爆**  ·  爆发 / 爆炸 / 火焰 / 烟尘

库内预览图 · rolling-fireburst · [示例页](https://00gamedevs.com/en/effects/rolling-fireburst/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/rolling-fireburst.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/explosions/rolling-fireburst.js)

- 体块靠冷暗接缝分开，底部细环有独立半径。
- **可借用**　主体由少数体块依次翻出，用暗缝区分前后，地环略早脱开。
- **边界**　不要把高频噪声均匀盖到所有火团，远看会像一张花布。

## B077

**狱火柱**  ·  元素 / 火焰 / 范围 / 持续

库内预览图 · hellfire-pillar · [示例页](https://00gamedevs.com/en/effects/hellfire-pillar/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/hellfire-pillar.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/hellfire-pillar.js)

- 实焰上缠窄红带，根部黑块压住亮光。
- **可借用**　底部深色裂缝锚住竖焰，窄带只在绕到近侧时增亮。
- **边界**　柱身不应反复盖过人物。热浪晚退时用弱反差。

## B079

**陨石撞地**  ·  冲击 / 陨石 / 爆炸 / 地形

库内预览图 · meteor-strike · [示例页](https://00gamedevs.com/en/effects/meteor-strike/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/meteor-strike.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/meteor-strike.js)

- 中心竖柱、半球爆点和地环各有尺度。
- **可借用**　坠线、冲击穹和贴地浪分三个方向展开，视线回到地面时可见落坑。
- **边界**　陨石命中空中目标时取消无根据的地裂和贴地尘。

## B082

**雷火旋风**  ·  元素 / 雷电 / 火焰 / 混合

库内预览图 · lightning-fire-tornado · [示例页](https://00gamedevs.com/en/effects/lightning-fire-tornado/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/lightning-fire-tornado.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/lightning-fire-tornado.js)

- 红色粗螺旋决定动势，蓝电是稀疏细线。
- **可借用**　火旋只给大动势，电流在局部击穿。第二种元素出现时减少第一层亮边。
- **边界**　同时开两套全强度效果容易分不清真正的来源。

## B088

**巨陨下压**  ·  爆发 / 重击 / 坠落 / 地形

库内预览图 · doomsday-meteor · [示例页](https://00gamedevs.com/en/effects/doomsday-meteor/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/doomsday-meteor.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/doomsday-meteor.js)

- 暗物占据中央，两侧烟尘把白热接触面夹紧。
- **可借用**　暗物下降时收紧接触区。落点饱满，近侧尘向两边泄出。
- **边界**　远看仍需看清是谁落下，不能先被烟完全挡住。

## B092

**彩色爆云**  ·  爆发 / 烟尘 / 反例

库内预览图 · colorful-big-explosion · [示例页](https://00gamedevs.com/en/effects/colorful-big-explosion/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/colorful-big-explosion.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/colorful-big-explosion.js)

- 圆云团和细放射剪影清楚，多色整团仅作反例。
- **可借用**　保留大团、细线和空隙的对比，统一为主体色和少量材质反光。
- **边界**　彩色同饱和会抢视线，作为强度上限对看。

## B093

**庆典 · 把升空与绽放拆开 · G26**  ·  庆典 / 奖励 / 群体

预览图＋源码 · fireworksBloom.js L95-L170 · fireworks-bloom · [示例页](https://00gamedevs.com/en/effects/fireworks-bloom/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/fireworks-bloom.webp) · [实现片段](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/runtime/fireworksBloom.js#L95-L170) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/explosions/fireworks-bloom.js)

- 图层描述区分升空痕迹、烟、核心、外壳、端点次爆和云层受光。
- **可借用**　需要庆典时让起点、盛开、落屑三拍可辨。重复领取时压缩到一次亮点。
- **边界**　只借角色分工，勿将所有层塞入常规获得提示。

## B094

**雷暴 · 不同阶段的错开 · G25**  ·  天气 / 雷电 / 蓄力

预览图＋源码 · thunderstorm.js L1758-L1780 · thunderstorm · [示例页](https://00gamedevs.com/en/effects/thunderstorm/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/thunderstorm.webp) · [实现片段](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/runtime/thunderstorm.js#L1758-L1780) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/thunderstorm.js)

- 时间推进分别生成聚集、充能、落雷和消解的进度，局部有重叠。
- **可借用**　远处以云和方向预告，落点短亮，后段用地面和尘回收。
- **边界**　不沿用示例秒数。持续雷暴另测闪烁。

## B097

**生长 · 主花与侧枝 · G27**  ·  召唤 / 生长 / 自然 / 变形

预览图＋源码 · watercolorRose.js L112-L183 · watercolor-rose · [示例页](https://00gamedevs.com/en/effects/watercolor-rose/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/watercolor-rose.webp) · [实现片段](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/runtime/watercolorRose.js#L112-L183) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/watercolor-rose.js)

- 三处花形有不同轴向、展开量、延迟和数量，枝从主茎不同位置接出。
- **可借用**　同源变化先定主干，再把较小变化挂在有依据的位置，依时展开。
- **边界**　生长可以缓慢，攻击警告不沿用这套时长。

## B100

**彩焰绽放**  ·  元素 / 庆典 / 火焰 / 反例

库内预览图 · rainbow-flame · [示例页](https://00gamedevs.com/en/effects/rainbow-flame/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/rainbow-flame.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/rainbow-flame.js)

- 火瓣大形可读，多色同饱和不宜照搬。
- **可借用**　借大瓣和内层短火芯的形状差，适合作为罕见奖励出现的一拍。
- **边界**　高饱和彩色火焰不要泛用到每次命中。

## B108

**能量龙卷**  ·  空间 / 旋风 / 能量 / 卷吸

库内预览图 · energy-tornado · [示例页](https://00gamedevs.com/en/effects/energy-tornado/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/energy-tornado.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/vortices/energy-tornado.js)

- 亮带层层绕轴，多圈等亮易读成实心弹簧。
- **可借用**　粗亮带露出近侧，远侧降低亮度并切短，内部给实体留空间。
- **边界**　同宽同距的环带容易读成刚性笼子，检查侧面和顶面。
