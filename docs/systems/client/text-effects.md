# 原版组件文字特效

面向 Minecraft 26.1.2。内容生产方使用 `org.unitego.seedoflight.api.text.TextEffects`，绘制方仍然使用原版 `Component`、`Font` 和界面接口。无需指定特殊字体、修改语言文件或占用点击事件。

```java
import net.minecraft.network.chat.Component;
import org.unitego.seedoflight.api.text.TextEffect;
import org.unitego.seedoflight.api.text.TextEffects;

var name = TextEffects.with(Component.literal("逆卡巴拉"), TextEffect.GRADIENT, TextEffect.SHINE);
var line = Component.translatable("chat.type.text", name, Component.literal("正文"));
var quiet = TextEffects.without(Component.literal("稳定"));
var label = TextEffects.with(Component.literal("警告：").append(quiet), TextEffect.WAVE);
```

`with` 返回组件副本，不修改传入组件；参数是该片段完整的效果列表，按声明顺序应用。未声明的子片段继承父级；`without` 使用空列表阻断继承。未设置、空列表和非空列表是三种不同状态。效果不改变字形推进量或换行宽度。渐变为周期性的冷色渐变，扫光周期性向白色提亮，波浪只改变垂直位置。字体和交互事件仍属于原版样式。

光之种的 `TextStyleCodecMixin` 使用样式字段 `seed_of_light:effects`，通过 `TextLayer.CODEC.listOf()` 存储有序图层；没有声明时不写字段。网络组件复用原版组件编解码。客户端和服务端建议使用相同版本；不保证未安装对端、第三方自定义字体引擎或跨版本协议兼容。`getString()` 会主动丢弃样式。渐变、扫光和波浪以原版传入的字序和显卡时间求值；不保证跨行、复杂文字簇和跨片段的相位连续。缓存字形的消费方应保留 `MaterialGlyph`，不要只复制原版位置和 UV 后丢弃它的顶点输入。

## 统一着色器后端

普通原版文字不申请扩展顶点格式。显式特效和模组文字粒子保留原版选字、字宽及图集，在界面和世界分别沿用其原来的光照、雾、遮挡和采样状态。CPU 负责排版、字心朝向、动画关键帧采样及输入组装；顶点着色器应用波浪、局部旋转和缩放；片段着色器计算正文、扫光、渐变、轮廓和伤害提亮。淡入和透明度在 GPU 合成，对正文和边缘一起生效。只为原版随机混淆而重新选字，不为波浪或扫光逐刻重建网格。

描边先合并同一字形的粗体偏移覆盖率，再在单元内采样外沿。扩充的是绘制四边形，不是排版步进；图集采样夹到当前单元的半纹素内。打码在生成显卡数据前换成纯色矩形，材质看不到原文字形。模组不提交八份描边几何；如果原版调用方本身请求八方向描边，则不再次添加扩展描边。

公开扩展接口保留旧的片段函数注册，也支持一层同时提供顶点和片段函数：

```java
import net.minecraft.resources.Identifier;
import org.unitego.seedoflight.api.text.TextLayer;
import org.unitego.seedoflight.api.text.TextBlend;
import org.unitego.seedoflight.client.visual.text.TextShaderRegistry;

// 客户端注册，资源位于 assets/example/shaders/text/lift.glsl
var lift = Identifier.parse("example:lift");
TextShaderRegistry.registerLayer(lift, null,
        Identifier.parse("example:shaders/text/lift.glsl"), 3, 2F);
var lifted = TextEffects.layers(Component.literal("升起"), new TextLayer.Shader(lift, 3));
```

`lift.glsl` 是顶点函数体，例如 `return current + vec3(0.0, -sin(time + glyphIndex) * 0.5 * float(level), 0.0);`。参数为 `vec3 current, vec2 uv, float time, int level`，单位是字形局部像素；`glyphAge` 是消费方提供的显现年龄（世界字幕为刻，未提供时为零）。最后一个 Java 参数是绘制边界需要额外保留的最大位移，不改变换行和命中。顶点层按顺序和强度插值局部位置，`TextBlend` 的六种颜色混合只作用于片段阶段。原始着色源码始终来自客户端注册资源，不随组件发送。

需要读取当前字形邻域时，使用 `registerSurfaceLayer(id, body, maxLevel, lowerMargin)` 注册覆盖率阶段：在正文与描边合成后、透明度与雾之前执行。`shape(uv).a` 读取当前字形（打码时只有矩形），不是屏幕上的其他文字或其他层的中间纹理；`lowerMargin` 是相对于字高预留的下沿空间。演出字幕通过 `GlyphFrame.progress` 提供每个字的退场进度，`cinematic_dissolve` 利用此阶段实现笔画侵蚀和黏尾，不再占用光照坐标或复制一套字形提交器。

## 人工验收

### 世界字幕与伤害数字

世界字幕实例可在加入世界前调用 `setGlyphPresentation(true, 5)`：锚点与字心固定在世界中，`setRotation` 指定排版基线，Z 角控制斜率。绕行只改变各字面向相机的朝向，不带动整排字心公转；因此从基线另一侧观看时，屏幕上的左右顺序可能相反。逐字淡入使用该字显现后的年龄，正文与描边共用枢轴和透明度。未启用时保留固定空间旋转；淡入时长默认零。用 `new TextLayer.Outline(rgb, true)` 可按字体提供器的原生偏移生成边缘，例如 Unihex 使用半像素，普通 `Outline(rgb)` 仍使用一个字体像素。

开启 Iris 光影时，派生世界字形管线仍沿用原版目标与深度状态，仅在选取已登记的字形程序时保留模组着色器。原版文本、GUI、其他世界材质和光影阴影图不使用这一处理。实机对照可在同一地点切换光影，观察同一行粗体字幕的外沿是否保留，再从侧面绕行检查各字的世界位置。

`setGlyphPresentation(true, 5, true)` 额外让字面沿当前视角的基线方向倾斜。基线可取整圈角度，字心和逻辑顺序保持不变；进入倒立半圈只翻正字面。距竖直约两度以内沿用上一帧的竖排朝向，并限制字面摆动不越过竖直线。旧的两参数接口不启用此规则。

验收时先选单句粗体，从基线两侧查看水平、斜排、竖排和反向排布，缓慢越过竖排临界角，检查字面不倒立、不反复跳向。站定观察到台词结束，锚点不应持续升高。最后叠放两句并绕行，检查边缘是否盖住正文。编译及数学测试不代替此项视觉验收。

`TextParticles.create(level, position, component, size)` 创建的世界字幕默认带一个字体像素的深灰紫色描边。实例可用 `setOutlineColor(0)` 关闭默认边缘，或指定另一种颜色。样式按最终文本片段补全：显式 `Outline` 优先、`TextEffects.without` 不补边，其余材质栈和原版字体均保留。波浪和扫光不重算字位。

伤害数字沿用类型正文色，使用同色系深色边缘。出现的前五个客户端刻只提亮正文一次；图标和描边不提亮。非近战伤害合并不会重新闪亮，正文与边缘继续使用同一淡出透明度。伤害描边配置为零时仍关闭默认边缘。

开发验收：在服务端把本页双层材质示例的 `title` 传给 `TextParticles.create`，在亮、暗背景观察字幕；再为该片段加上 `MASK` 和自选 `Outline`，应只看到遮挡块与一种边缘。客户端使用 `ScreenParticles.spawn(new ScreenTextContent(title, 0xff181820), worldAnchor, false)` 可在屏幕数字共用的文本管线上对照相同材质。检查实际伤害默认效果时，分别造成一次物理和精神伤害，对比数字出现、稳定、淡出三个阶段；切换类型图标和描边配置，再检查一次。自定义 `spawn` 示例不模拟真实伤害的出现闪亮。

### 打码、描边和材质

`TextEffects.layers` 接受原有内建效果和带参数的材质层。`with` 的签名及已有字符串格式仍兼容。`MASK` 仅替换绘制几何：每个可见字形用字宽对应的实心矩形绘制，空白字形仍为空白；不保护复制、日志、悬停正文或网络中的明文。描边宽度为一个字体像素；先替换字形，再生成边缘。原版主动请求八方向描边时，以原版边缘为准。多个描边取最后一个；可组合着色器按声明顺序计算。

### 有序着色器栈

```java
var title = TextEffects.layers(Component.literal("异常警告"),
        new TextLayer.Shader(Identifier.parse("seed_of_light:amber"), 2, TextBlend.REPLACE, 1F),
        new TextLayer.Shader(Identifier.parse("seed_of_light:scanline"), 2, TextBlend.SCREEN, 0.45F));
```

```mcfunction
/tellraw @s {text:"异常警告","seed_of_light:effects":[{shader:"seed_of_light:amber",level:2},{shader:"seed_of_light:scanline",level:2,blend:"screen",strength:0.45f}]}
```

交换这两层检查顺序；将最后一层强度改为零应只剩第一层。颜色与位移仍由字形阶段处理。材质栈基于当前几何（打码时是矩形）的像素，每层读取前一层的直通 RGBA，最后只应用一次字形覆盖率和雾。正文只提交一次，不为每层重画。强度为 0 至 1，默认 1。

| `blend` | 当前层如何合成到上一层 |
|---|---|
| `normal` | 按源透明度覆盖；全透明源不改变底层。 |
| `replace`（默认） | 按强度插值全部 RGBA；满强度透明源可擦除底层。 |
| `add` | RGB 相加并限制上界。 |
| `multiply` | RGB 逐通道相乘，通常变暗。 |
| `screen` | 反色相乘再反色，柔和提亮。 |
| `overlay` | 按底色逐通道选用正片叠底或滤色型对比增强。 |

扩展使用 `TextShaderRegistry.registerLayer(id, body, maxLevel)`，例如资源 ID `example:shaders/text/pulse.glsl` 对应 `assets/example/shaders/text/pulse.glsl`。文件只写函数体，参数为 `vec4 current, vec2 uv, float time, int level`，返回直通颜色 `vec4`。例如 `return vec4(current.rgb, 0.0);` 用于检查 `normal` 与 `replace` 的透明差异。参考[琥珀色层](https://github.com/Unitego-Well/SeedOfLight/blob/dev/src/main/resources/assets/seed_of_light/shaders/text/amber.glsl)与[扫描线层](https://github.com/Unitego-Well/SeedOfLight/blob/dev/src/main/resources/assets/seed_of_light/shaders/text/scanline.glsl)。这不是后处理接口，不提供邻近像素的中间结果。

旧两参数构造器和旧组件数据仍有效。原有 `register` 注册的是独立顶点/片段程序，不能自动转换成像素函数；想参与混合时，另用相同 ID 注册 `registerLayer`。未知、缺失或编译无效的函数层被跳过，后续层接着上一个有效结果计算。没有可组合结果时尝试原有满强度替换程序，最后才退回原版几何。每个栈最多采用八个有效函数层；资源重载前每条基础管线缓存至多 256 种前缀（含无效结果），预算满后跳过未缓存变体，避免组件数据驱动无限编译。

```java
var secret = TextEffects.layers(Component.literal("机 密"), TextEffect.MASK,
        new TextLayer.Outline(0x60cfff), new TextLayer.Shader(Identifier.parse("seed_of_light:scanline"), 2));
```

在客户端初始化时调用 `TextShaderRegistry.register(id, program, maxLevel)`：例如 `example:pulse` 对应 `example:core/pulse`，将顶点和片段程序放在 `assets/example/shaders/core/pulse.vsh` 和 `pulse.fsh`。等级上限为 0 至 15，包含端点。原版字形图集绑定 `Sampler0`；示例从四边形顶点号生成局部坐标，从 `Globals.GameTime` 读取时间。`LEVEL` 是声明的整数等级，`INTENSITY` 标记单通道字形，`LIT_FOG` 表示需要保留原版光照和雾。完整 GLSL 示例见 [顶点程序](https://github.com/Unitego-Well/SeedOfLight/blob/dev/src/main/resources/assets/seed_of_light/shaders/core/text_scanline.vsh) 和 [片段程序](https://github.com/Unitego-Well/SeedOfLight/blob/dev/src/main/resources/assets/seed_of_light/shaders/core/text_scanline.fsh)。组件不传程序源码。

标准界面与世界文字管线沿用原图集、深度和采样状态；非标准管线或没有任何有效材质时，回退到当前几何的原管线。打码后的当前几何是矩形，不是原字形。第三方直接绘制明文或绕过原版字形准备的实现不在保障范围内。

```mcfunction
/tellraw @s {text:"机 密","seed_of_light:effects":["mask",{outline:6344703},{shader:"seed_of_light:scanline",level:2}]}
/tellraw @s {text:"机 密","seed_of_light:effects":["mask",{outline:6344703},{shader:"example:missing"}]}
/summon minecraft:text_display ~ ~1 ~ {text:{text:"扫描线","seed_of_light:effects":[{shader:"seed_of_light:scanline",level:2}]}}
```

比较两行打码文字：空格和宽度应保留，未知材质应只去掉扫描线，不能显示原字。再移除 `mask` 检查正文轮廓；重载资源包，并从不同距离和遮挡关系查看世界文字。显卡着色、边缘及视觉质量需要实机验收。

### 基础效果

在安装同版模组的开发客户端与服务端使用下列命令（需要命令权限）：

```mcfunction
/tellraw @s {translate:"chat.type.text",with:[{text:"逆卡巴拉","seed_of_light:effects":["gradient","shine"]},{text:"普通正文"}]}
/give @s minecraft:paper[minecraft:custom_name={text:"波浪名称",underlined:true,"seed_of_light:effects":["wave"]}]
/summon minecraft:text_display ~ ~1 ~ {text:{text:"世界文字","seed_of_light:effects":["shine","wave"]}}
```

对照删除效果字段后的同一命令。检查聊天换行、语言和资源包切换、提示框宽度、世界文字遮挡、阴影和下划线；含点击或悬停事件的文本另检查波浪边缘的命中。视觉表现、描边和交互边界需在实际界面验收，编译通过不能替代这些检查。
