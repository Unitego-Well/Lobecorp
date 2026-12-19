# Java 与架构规范

## Java 25 与代码风格
- 所有类型一律通过 `import` 引入，禁止在正文中写完整限定类名（如 `net.minecraft.server.level.ServerLevel`）。
- 尽量避免滥用 `record` 承载复杂注册或领域模型，优先保证扩展性与可维护性。
- 能通过参数或现有上下文传递的数据，优先不使用 `ThreadLocal`。
- 不使用无意义单字母变量名；不添加多余行内注释或版权头。
- 需要 Java 编辑器诊断时用 IntelliJ IDEA 专属 MCP（`get_file_problems` / `ide_read_file_snapshot`）；其他验证按[验证与测试](validation-and-testing.md)选择。

## 注册与 API 复用
- 注册模型避免靠字符串判断和引用；声明当前注册项时允许传入自身 ID。
- 武器共用通用物品类，将左键/右键等操作映射到技能；技能只负责效果与执行过程，优先复用现有实体技能系统。
- SDF 切割体与虚拟实体通过可选适配层接入，双方核心保持独立、互不依赖。
- 优先复用项目已有系统与 API，确需新增公共抽象前先说明位置与原因。

## 资源目录规则
- 通用贴图放入 `assets/lobecorp/textures`，GeckoLib 模型专用贴图放入 `geckolib/textures`；动画与模型分开放置。
- GeckoLib 客户端本地资源优先于基础资源。
- 详细代码范例见 [代码示例附录](code-examples.md)。
