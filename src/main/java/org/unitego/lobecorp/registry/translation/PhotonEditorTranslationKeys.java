package org.unitego.lobecorp.registry.translation;

import java.util.List;

public interface PhotonEditorTranslationKeys {
	/// Photon 编辑器扩展的翻译键命名空间。
	String PREFIX = "photon.lobecorp.editor.";
	/// 旧格式检查与翻译键共用的稳定后缀，不依赖运行时检查工具。
	String REMOVED_DATA_SUFFIX = "removed_runtime_data";
	String REMOVED_RUNTIME_DATA_KEY = PREFIX + REMOVED_DATA_SUFFIX;
	/// 保留悬浮路径共同祖先状态、减少重复样式更新的设置标识。
	String HOVER_STYLE_DELTA_FEATURE = "hover_style_delta";
	/// 高速时间轴经过短片段时补处理开始、结束事件的设置标识。
	String TIMELINE_EVENT_TRAVERSAL_FEATURE = "timeline_event_traversal";
	/// 编辑预览在时间轴零时刻初始化首次发射的设置标识。
	String ZERO_TIME_EMISSION_FEATURE = "zero_time_emission";
	/// 不透明遮挡配置的编辑器可见性标识；不管理游戏中保存的开关。
	String OCCLUSION_FEATURE = "opaque_occlusion";
	/// 缩放曲线按同时间关键帧联动 XYZ 点和手柄的设置标识。
	String SCALE_LINK_FEATURE = "scale_curve_link";
	/// 创建曲线时显示缓动选择入口的设置标识。
	String CURVE_EASING_FEATURE = "curve_easing";
	/// 对选中关键帧批量应用缓动的设置标识。
	String BATCH_EASING_FEATURE = "batch_curve_easing";
	/// 创建与批量编辑使用的原生贝塞尔缓动预设。
	List<String> CURVE_EASING_PRESETS = List.of("linear", "ease_in", "ease_out", "ease_both", "flat");
	/// 旧设置缺省时沿用线性曲线。
	String DEFAULT_CURVE_EASING_PRESET = "linear";
	/// Photon 窗口标签使用文件名与后缀的设置标识。
	String COMPACT_TITLE_FEATURE = "compact_window_titles";
	/// 同类型同名文件使用完整路径区分的设置标识。
	String TITLE_CONFLICT_FEATURE = "title_path_conflicts";
	/// Photon 窗口标签悬浮显示完整路径的设置标识。
	String TITLE_PATH_TOOLTIP_FEATURE = "title_path_tooltip";
	/// 导出成功提示与保存通知纵向堆叠的设置标识。
	String NOTIFICATIONS_FEATURE = "notifications";

	/// 适配曲线视图的扩展开关标识，保持既有设置键。
	String FIT_VIEW_FEATURE = "fit_view";
	/// 曲线中键平移的扩展开关标识，保持既有设置键。
	String CURVE_PAN_FEATURE = "curve_pan";
	/// Shift 拖动锁轴的扩展开关标识，保持既有设置键。
	String AXIS_LOCK_FEATURE = "axis_lock";
	/// 精确关键帧编辑的扩展开关标识，保持既有设置键。
	String PRECISE_FEATURE = "precise";

	String REMOVED_RUNTIME_DATA = TranslationRegistry.register(REMOVED_RUNTIME_DATA_KEY,
			"This file uses removed custom effect or model features. Loading or writing was blocked; the original file is unchanged.", "该文件包含已移除的自建特效或模型功能，已阻止加载或写入，原文件保持不变。");
	String NATIVE_PROJECT_UNSUPPORTED = TranslationRegistry.register(key("native_project_unsupported"),
			"This project contains extension content that the native editor does not support. Use %s to open it.", "此项目包含原生编辑器不支持的扩展内容，请使用 %s 打开。");
	String FEATURE_OPAQUE_OCCLUSION = TranslationRegistry.register(key("feature." + OCCLUSION_FEATURE),
			"Opaque occlusion controls", "不透明遮挡控件");
	String UNNAMED_EFFECT = TranslationRegistry.register(key("unnamed_effect"),
			"Unnamed effect", "未命名特效");

	String LOBECORP_PHOTON_CURVES = TranslationRegistry.register("lobecorp_photon_curves",
			"Curves and keyframes", "曲线与关键帧");
	String LOBECORP_PHOTON_PREVIEW = TranslationRegistry.register("lobecorp_photon_preview",
			"Preview and playback", "预览与播放控制");
	String LOBECORP_PHOTON_PARTICLES = TranslationRegistry.register("lobecorp_photon_particles",
			"Emitter batch editing and diagnostics", "发射器批处理与诊断");
	String DISABLE_RANGE = TranslationRegistry.register(key("disable_range"), "Disable range loop", "关闭区间循环");
	String EXIT_SOLO = TranslationRegistry.register(key("exit_solo"), "Exit solo preview", "退出独显预览");
	String CLEAR_PARAMETERS = TranslationRegistry.register(key("clear_parameters"), "Clear temporary overrides", "清除临时参数覆盖");
	String BADGE_RANGE = TranslationRegistry.register(key("badge.range"), "Loop: %s–%s ticks", "循环：%s–%s 刻");
	String BADGE_SOLO = TranslationRegistry.register(key("badge.solo"), "Solo preview", "分支独显中");
	String BADGE_PARAMETERS = TranslationRegistry.register(key("badge.parameters"), "Temporary overrides active", "临时参数覆盖中");
	String GUIDE_PREVIEW = TranslationRegistry.register(key("guide.preview"), "Preview: set a start and a later end tick to loop a range. Solo keeps selected branches and their ancestors visible. Disable either mode from the playback menu. Parameter overrides do not modify the project; reset or close their panel to clear them.", "预览：将终点设在起点之后即可循环播放区间。独显保留选中分支及其父级；两种模式都可从播放菜单退出。参数覆盖不写入工程，重置或关闭面板即可清除。");
	String GUIDE_BATCH = TranslationRegistry.register(key("guide.batch"), "Batch editing: choose particle emitters in the hierarchy and enable only the fields to change. The displayed source supplies materials and cycles. Copy a single module through the system clipboard, or save a named preset to reuse in another project.", "发射器：在层级树选中粒子发射器后，只勾选要修改的字段。材质和循环设置取自面板标出的来源。单个模块可用系统剪贴板跨窗口复制，也可命名保存为预设，供其他工程使用。");
	String GUIDE_BINDINGS = TranslationRegistry.register(key("guide.bindings"), "Current keyboard bindings", "当前快捷键绑定");
	String BEAM_LENGTH_PREVIEW = TranslationRegistry.register(key("beam_length"), "Beam length", "光束长度");
	String MODULE_CLIPBOARD = TranslationRegistry.register(key("module_clipboard"), "Module clipboard", "模块剪贴板");
	String MODULE_LIBRARY = TranslationRegistry.register(key("module_library"), "Editor module presets", "编辑器模块预设库");
	String DELETE_PRESET = TranslationRegistry.register(key("delete_preset"), "Delete preset", "删除预设");
	String MODULE_ROTATION = TranslationRegistry.register(key("module.rotationOverLifetime"), "Rotation over lifetime", "生命周期旋转");
	String MODULE_COLOR = TranslationRegistry.register(key("module.colorOverLifetime"), "Color over lifetime", "生命周期颜色");
	String MODULE_SIZE = TranslationRegistry.register(key("module.sizeOverLifetime"), "Size over lifetime", "生命周期大小");
	String MODULE_VELOCITY = TranslationRegistry.register(key("module.velocityOverLifetime"), "Velocity over lifetime", "生命周期速度");
	String MODULE_FORCE = TranslationRegistry.register(key("module.forceOverLifetime"), "Force over lifetime", "生命周期受力");
	String MODULE_UV = TranslationRegistry.register(key("module.uvAnimation"), "UV animation", "纹理坐标动画");
	String MODULE_RENDERER = TranslationRegistry.register(key("module.renderer"), "Renderer", "渲染器");
	String MODULE_EMISSION = TranslationRegistry.register(key("module.emission"), "Emission", "发射");
	String MODULE_SHAPE = TranslationRegistry.register(key("module.shape"), "Shape", "形状");
	String ERROR_RANGE = TranslationRegistry.register(key("error.range"), "Set an end tick after the start tick.", "预览终点必须晚于起点。");
	String ERROR_KEYS = TranslationRegistry.register(key("error.keys"), "Select curve keys or a property track first.", "请先选择曲线关键帧或属性轨道。");
	String ERROR_CHANGED = TranslationRegistry.register(key("error.changed"), "The project or selection changed. Reopen the tool.", "工程或选区已改变，请重新打开工具。");
	String ERROR_PARTICLES = TranslationRegistry.register(key("error.particles"), "Select at least one particle emitter.", "请在对象树中选择至少一个粒子发射器。");
	String ERROR_EMITTERS = TranslationRegistry.register(key("error.emitters"), "Select a particle or beam emitter in an open preview.", "请打开预览，并选择粒子或光束发射器。");
	String ERROR_BRANCH = TranslationRegistry.register(key("error.branch"), "Select a branch in an open preview.", "请打开预览，并选择要独显的对象分支。");
	String ERROR_MATERIAL = TranslationRegistry.register(key("error.material"), "The source renderer has no materials to copy.", "来源渲染器没有可复制的材质。");
	String ERROR_MODULE = TranslationRegistry.register(key("error.module"), "Unsupported emitter module.", "不支持此发射器模块。");
	String ERROR_CLIPBOARD = TranslationRegistry.register(key("error.clipboard"), "Copy a module of the selected type first.", "剪贴板中没有与当前类型匹配的模块，请先复制。");
	String ERROR_NAME = TranslationRegistry.register(key("error.name"), "Enter a preset name before saving.", "保存前请输入预设名称。");
	String ERROR_PRESET = TranslationRegistry.register(key("error.preset"), "Choose a saved preset matching the module type.", "请选择与模块类型匹配的已保存预设。");
	String ERROR_RUNTIME = TranslationRegistry.register(key("error.runtime"), "Open a project with an active preview.", "请打开有预览实例的工程。");
	String LOBECORP_PHOTON_RESOURCES = TranslationRegistry.register("lobecorp_photon_resources",
			"Resources and clipboard", "资源与剪切板");
	String SETTINGS_TIP = TranslationRegistry.register(key("settings_tip"),
			"Configure curve defaults here. Customize keyboard bindings in Keymap.", "在此设置曲线默认值；快捷键绑定在 Keymap 中设置。");
	String FEATURE_SYSTEM_CLIPBOARD = TranslationRegistry.register(key("feature.system_clipboard"),
			"System clipboard", "使用系统剪切板");
	String FEATURE_RENAME_DIALOG = TranslationRegistry.register(key("feature.rename_dialog"),
			"Rename dialogs", "重命名弹窗");
	String CLIPBOARD = TranslationRegistry.register(key("clipboard"),
			"Clipboard", "剪切板");
	String EXPORT_SUCCESS = TranslationRegistry.register(key("export_success"),
			"Export successful", "导出成功");
	String EXPORT_SUCCESS_DETAIL = TranslationRegistry.register(key("export_success_detail"),
			"Export successful\n%s", "导出成功\n%s");
	String FEATURE_NOTIFICATIONS = TranslationRegistry.register(key("feature." + NOTIFICATIONS_FEATURE),
			"Save and export notifications", "保存与导出通知");
	String FEATURE_NOTIFICATIONS_TOOLTIP = TranslationRegistry.register(key("feature." + NOTIFICATIONS_FEATURE + ".tooltip"),
			"Show timed export success notifications and stack them with save notifications, up to three at once. New notifications close the oldest when full. Disable to restore native Photon notifications.", "显示导出成功定时通知，与保存通知垂直排列，最多同时显示 3 条；超过时关闭最早一条。关闭恢复 Photon 原通知方式。");
	String FEATURE_TIMELINE_EVENT_TRAVERSAL = TranslationRegistry.register(key("feature." + TIMELINE_EVENT_TRAVERSAL_FEATURE),
			"Timeline interval events", "时间轴经过事件补处理");
	String FEATURE_TIMELINE_EVENT_TRAVERSAL_TOOLTIP = TranslationRegistry.register(key("feature." + TIMELINE_EVENT_TRAVERSAL_FEATURE + ".tooltip"),
			"Execute clip starts and ends crossed by fast playback in time order.", "按时间顺序执行高速播放经过的片段开始和结束。");
	String FEATURE_ZERO_TIME_EMISSION = TranslationRegistry.register(key("feature." + ZERO_TIME_EMISSION_FEATURE),
			"Initialize emission at time zero", "零时刻发射初始化");
	String FEATURE_ZERO_TIME_EMISSION_TOOLTIP = TranslationRegistry.register(key("feature." + ZERO_TIME_EMISSION_FEATURE + ".tooltip"),
			"Show initial bursts at timeline time zero in the editor preview. Continuous emission is not emitted early; start delays still apply.", "在编辑预览的时间轴 0 显示初始爆发；不提前生成持续发射粒子，开始延迟仍按设置等待。");
	String COPY_SYSTEM = TranslationRegistry.register(key("copy_system"),
			"Copy to system clipboard", "复制到系统剪切板");
	String PASTE_SYSTEM = TranslationRegistry.register(key("paste_system"),
			"Paste from system clipboard", "从系统剪切板粘贴");
	String CLIPBOARD_INVALID = TranslationRegistry.register(key("clipboard_invalid"),
			"Paste rejected: invalid data, incompatible type, missing or ambiguous target, locked destination, or overlapping content. No content was pasted.", "无法粘贴：数据无效、类型不符、目标缺失或不唯一、目标锁定，或与现有内容冲突。未写入粘贴内容。");
	String CLIPBOARD_HELP = TranslationRegistry.register(key("clipboard_help"),
			"Ctrl+C/V uses the system clipboard for selected keys, gradient/curve/expression clips and color stops, timeline clips/tracks, hierarchy objects and resource cells. Context menus also offer Copy/Paste from system clipboard; native duplication and copy-to actions remain available. Module Copy/Paste uses the same clipboard. Cross-project tracks require uniquely matching object names/types; a single clip group can paste onto a selected compatible track. Pasting is one undoable operation. Text fields keep their own copy/paste behavior.", "Ctrl+C/V 对选中关键帧、渐变/曲线/表达式子片段及颜色点、时间轴片段/轨道、层级粒子和资源格使用系统剪切板。右键也可复制到或从系统剪切板粘贴，原有直接复制和复制到功能继续可用。模块复制/粘贴共用同一剪切板。跨项目轨道要求对象名称与类型唯一匹配；单组片段可粘贴到选中的兼容轨道。每次粘贴可一次撤销，输入框仍使用自身的文本复制粘贴。");

	String FEATURE_CONTROL = TranslationRegistry.register(key("feature.control"),
			"Activator track lifecycle options", "激活轨道开始与结束选项");
	String CONTROL = TranslationRegistry.register(key("control"),
			"Activation behavior", "激活行为");
	String CONTROL_START = TranslationRegistry.register(key("control.start"),
			"Control start", "开始控制");
	String CONTROL_END = TranslationRegistry.register(key("control.end"),
			"Control end", "结束控制");
	String CONTROL_START_BEHAVIOR = TranslationRegistry.register(key("control.start_behavior"),
			"Start behavior", "开始行为");
	String CONTROL_END_BEHAVIOR = TranslationRegistry.register(key("control.end_behavior"),
			"End behavior", "结束行为");
	String CONTROL_RESTART = TranslationRegistry.register(key("control.restart"),
			"Restart (original)", "重新启动（原版）");
	String CONTROL_CLEAR_ON_RESTART = TranslationRegistry.register(key("control.clear_on_restart"),
			"Clear existing particles on restart", "重新启动时清理已有粒子");
	String CONTROL_CONTINUE = TranslationRegistry.register(key("control.continue"),
			"Continue current state", "继续当前运行状态");
	String CONTROL_ORIGINAL = TranslationRegistry.register(key("control.original"),
			"Stop updates and hide (original)", "停止更新并隐藏（原版）");
	String CONTROL_STOP_EMISSION = TranslationRegistry.register(key("control.stop_emission"),
			"Stop particle emission only", "仅停止生成粒子");
	String CONTROL_CLEAR = TranslationRegistry.register(key("control.clear"),
			"Clear particles and hide", "清除现有粒子并隐藏");
	String CONTROL_TIP = TranslationRegistry.register(key("control.tip"),
			"Only start enabled: run the start behavior once at the clip start. Only end enabled: run the end behavior once at the clip end. Both enabled: control the clip interval. Clips on this track share these settings.", "仅开启开始：在片段起点执行一次开始行为。仅开启结束：在片段终点执行一次结束行为。两者开启：按片段区间控制。同一轨道的片段共用这些设置。");
	String BATCH_MATERIALS = TranslationRegistry.register(key("batch_materials"),
			"Copy source materials", "复制来源材质列表");
	String BATCH_CYCLES = TranslationRegistry.register(key("batch_cycles"),
			"Copy source cycle settings", "复制来源循环设置");
	String BATCH_SOURCE = TranslationRegistry.register(key("batch_source"),
			"Source emitter", "来源发射器");
	String DETAILS = TranslationRegistry.register(key("details"),
			"Scaling keeps the earliest selected key fixed. Aligned tangents move together until broken. Step presets add expression clips; remove the clips to reveal the original curve.", "时间缩放以选区最早关键帧为锚点。对齐的切线会同步拖动，打断后可独立调整。阶梯预设会添加表达式片段，删除片段即可恢复原曲线。");
	String STEP = TranslationRegistry.register(key("step"),
			"Step (expression clips)", "阶梯（表达式片段）");
	String DEPTH_TEST = TranslationRegistry.register(key("depth_test"),
			"Depth test", "深度测试");
	String DEPTH_WRITE = TranslationRegistry.register(key("depth_write"),
			"Depth write", "深度写入");

	String LOBECORP_PHOTON_SHORTCUTS = TranslationRegistry.register("lobecorp_photon_shortcuts",
			"Shortcut settings", "快捷键设置");
	String FEATURE_PRECISE = TranslationRegistry.register(key("feature." + PRECISE_FEATURE),
			"Precise keyframe editing", "精确编辑关键帧");
	String FEATURE_TIME_SCALE = TranslationRegistry.register(key("feature.time_scale"),
			"Scale selected time", "选中内容时间缩放");
	String FEATURE_BATCH_MOVE = TranslationRegistry.register(key("feature.batch_move"),
			"Move across tracks", "跨轨道批量移动");
	String FEATURE_FIT = TranslationRegistry.register(key("feature.fit"),
			"Fit curve view", "适配曲线视图");
	String FEATURE_TANGENTS = TranslationRegistry.register(key("feature.tangents"),
			"Curve presets and tangents", "曲线预设与切线");
	String FEATURE_RANGE_PREVIEW = TranslationRegistry.register(key("feature.range_preview"),
			"Loop preview range", "局部区间循环预览");
	String FEATURE_PARAMETERS = TranslationRegistry.register(key("feature.parameters"),
			"Temporary preview parameters", "临时预览参数");
	String FEATURE_BATCH_PROPERTIES = TranslationRegistry.register(key("feature.batch_properties"),
			"Batch edit emitter properties", "批量修改发射器属性");
	String FEATURE_PRESETS = TranslationRegistry.register(key("feature.presets"),
			"Module presets and selective copy", "模块预设与选择性复制");
	String FEATURE_SOLO = TranslationRegistry.register(key("feature.solo"),
			"Isolate preview", "独显预览");
	String FEATURE_SEED = TranslationRegistry.register(key("feature.seed"),
			"Fixed random seed entry", "固定随机种子入口");
	String FEATURE_STEP = TranslationRegistry.register(key("feature.step"),
			"Step playback", "逐 tick 播放");
	String FEATURE_DIAGNOSTICS = TranslationRegistry.register(key("feature.diagnostics"),
			"Render and resource diagnostics", "渲染与资源诊断");
	String FEATURE_HOVER_STYLE_DELTA = TranslationRegistry.register(key("feature." + HOVER_STYLE_DELTA_FEATURE),
			"Shared hover style updates", "悬浮样式更新优化");
	String FEATURE_SHORTCUTS = TranslationRegistry.register(key("feature.shortcuts"),
			"Editor shortcuts", "编辑器快捷键");
	String FEATURE_CURVE_PAN = TranslationRegistry.register(key("feature." + CURVE_PAN_FEATURE),
			"Middle-button curve pan", "曲线中键平移");
	String FEATURE_AXIS_LOCK = TranslationRegistry.register(key("feature." + AXIS_LOCK_FEATURE),
			"Shift drag axis lock", "Shift 拖动锁轴");
	String FEATURE_ROTATION_CYCLE = TranslationRegistry.register(key("feature.rotation_cycle"),
			"Rotation cycle controls", "旋转循环控件");
	String FEATURE_COLOR_CYCLE = TranslationRegistry.register(key("feature.color_cycle"),
			"Color cycle controls", "颜色循环控件");
	String FEATURE_SIZE_CYCLE = TranslationRegistry.register(key("feature.size_cycle"),
			"Size cycle controls", "大小循环控件");
	String FEATURE_VELOCITY_CYCLE = TranslationRegistry.register(key("feature.velocity_cycle"),
			"Velocity cycle controls", "速度循环控件");
	String FEATURE_FORCE_CYCLE = TranslationRegistry.register(key("feature.force_cycle"),
			"Force cycle controls", "受力循环控件");
	String FEATURE_UV_CYCLE = TranslationRegistry.register(key("feature.uv_cycle"),
			"UV cycle controls", "UV 循环控件");
	String FEATURE_TIME_OFFSET = TranslationRegistry.register(key("feature.time_offset"),
			"Cycle time offset controls", "循环时间偏移控件");
	String FEATURE_DEPTH_SORT = TranslationRegistry.register(key("feature.depth_sort"),
			"View-depth sorting control", "视图深度排序控件");

	String ACTION_FIT_SELECTED = TranslationRegistry.register(key("action.fit_selected"),
			"fit selected", "适配选中");
	String ACTION_FIT_ALL = TranslationRegistry.register(key("action.fit_all"),
			"fit all", "显示全部");
	String ACTION_STEP_BACK = TranslationRegistry.register(key("action.step_back"),
			"step back", "后退一 tick");
	String ACTION_STEP_FORWARD = TranslationRegistry.register(key("action.step_forward"),
			"step forward", "前进一 tick");
	String ACTION_STEP_BACK_LARGE = TranslationRegistry.register(key("action.step_back_large"),
			"step back large", "大步后退");
	String ACTION_STEP_FORWARD_LARGE = TranslationRegistry.register(key("action.step_forward_large"),
			"step forward large", "大步前进");
	String ACTION_DUPLICATE = TranslationRegistry.register(key("action.duplicate"),
			"duplicate", "复制选中");
	String ACTION_MOVE = TranslationRegistry.register(key("action.move"),
			"move", "移动关键帧");
	String ACTION_SCALE = TranslationRegistry.register(key("action.scale"),
			"scale", "缩放时间");
	String ACTION_RANGE_IN = TranslationRegistry.register(key("action.range_in"),
			"range in", "设置预览起点");
	String ACTION_RANGE_OUT = TranslationRegistry.register(key("action.range_out"),
			"range out", "设置预览终点");
	String ACTION_RANGE_LOOP = TranslationRegistry.register(key("action.range_loop"),
			"range loop", "循环预览");
	String ACTION_SOLO = TranslationRegistry.register(key("action.solo"),
			"solo", "独显选中");
	String ACTION_CANCEL = TranslationRegistry.register(key("action.cancel"),
			"cancel", "取消拖动");
	String DOCUMENTS = TranslationRegistry.register(key("documents"),
			"Shortcuts and usage guide", "快捷键与使用指南");
	String SETTINGS = TranslationRegistry.register(key("settings"),
			"Settings", "设置");
	String FEATURES = TranslationRegistry.register(key("features"),
			"Features", "功能开关");
	String SHORTCUTS = TranslationRegistry.register(key("shortcuts"),
			"Shortcuts", "快捷键");
	String TOOLS = TranslationRegistry.register(key("tools"),
			"Tools", "工具");
	String CLOSE = TranslationRegistry.register(key("close"),
			"Close", "关闭");
	String APPLY = TranslationRegistry.register(key("apply"),
			"Apply", "应用");
	String RESET = TranslationRegistry.register(key("reset"),
			"Reset", "重置");
	String TIME = TranslationRegistry.register(key("time"),
			"Time (ticks)", "时间（tick）");
	String VALUE = TranslationRegistry.register(key("value"),
			"Value", "数值");
	String TIME_DELTA = TranslationRegistry.register(key("time_delta"),
			"Time offset (ticks)", "时间增量（tick）");
	String VALUE_DELTA = TranslationRegistry.register(key("value_delta"),
			"Value offset", "数值增量");
	String FACTOR = TranslationRegistry.register(key("factor"),
			"Time scale factor", "时间缩放倍率");
	String PREVIEW_START = TranslationRegistry.register(key("preview_start"),
			"Preview start (ticks)", "预览起点（tick）");
	String PREVIEW_END = TranslationRegistry.register(key("preview_end"),
			"Preview end (ticks)", "预览终点（tick）");
	String PREVIEW_LOOP = TranslationRegistry.register(key("preview_loop"),
			"Loop preview", "循环预览");
	String LINEAR = TranslationRegistry.register(key("linear"),
			"Linear", "线性");
	String EASE_IN = TranslationRegistry.register(key("ease_in"),
			"Ease in", "缓入");
	String EASE_OUT = TranslationRegistry.register(key("ease_out"),
			"Ease out", "缓出");
	String EASE_BOTH = TranslationRegistry.register(key("ease_both"),
			"Ease in/out", "缓入缓出");
	String FLAT = TranslationRegistry.register(key("flat"),
			"Flat tangents", "水平切线");
	String ALIGN = TranslationRegistry.register(key("align"),
			"Align tangents", "对齐切线");
	String BREAK = TranslationRegistry.register(key("break"),
			"Break tangents", "打断切线");
	String PRESET_NAME = TranslationRegistry.register(key("preset_name"),
			"Preset name", "预设名称");
	String SAVE_PRESET = TranslationRegistry.register(key("save_preset"),
			"Save module preset", "保存模块预设");
	String LOAD_PRESET = TranslationRegistry.register(key("load_preset"),
			"Apply module preset", "应用模块预设");
	String MODULE = TranslationRegistry.register(key("module"),
			"Module", "模块");
	String COPY_MODULE = TranslationRegistry.register(key("copy_module"),
			"Copy module", "复制模块");
	String PASTE_MODULE = TranslationRegistry.register(key("paste_module"),
			"Paste module", "粘贴模块");
	String NO_SELECTION = TranslationRegistry.register(key("no_selection"),
			"Select editable unlocked keyframes or emitters first.", "请先选择可编辑且未锁定的关键帧或发射器。");
	String INVALID = TranslationRegistry.register(key("invalid"),
			"Invalid input, overlapping keys, or unavailable resource.", "输入无效、关键帧重叠或资源不可用。");
	String PARAMETER_TIP = TranslationRegistry.register(key("parameter_tip"),
			"Preview only. Reset or close the panel to resume timeline control. Start parameters affect newly spawned particles.", "仅影响预览。重置或关闭面板恢复时间轴控制。起始参数只影响新生成的粒子。");
	String SHORTCUT_TIP = TranslationRegistry.register(key("shortcut_tip"),
			"Set primary and secondary bindings in Keymap; clear a binding to disable it. Keymap displays conflicts and restores defaults.", "在 Keymap 中设置主、副快捷键，清空绑定可禁用；Keymap 提示冲突并支持恢复默认。");
	String HELP = TranslationRegistry.register(key("help"),
			"Alt-drag to copy selected keys. Use the curve menu to edit times, scale the selection, or fit the view. Text fields keep their normal keyboard behavior. The binding list shows your current Settings > Keymap assignments.", "按住 Alt 拖动可复制关键帧。使用曲线菜单精确调整时间、缩放选区或适配视图。输入框保留原有键盘操作。下方快捷键表显示“设置 > 键位映射”中的当前绑定。");
	String BATCH_TIP = TranslationRegistry.register(key("batch_tip"),
			"Only checked properties are applied to selected particle emitters; all other settings are preserved.", "只将勾选的属性应用到选中的粒子发射器，保留其余设置。");
	String DIAGNOSTIC_TIP = TranslationRegistry.register(key("diagnostic_tip"),
			"Read-only authored render state and material resources. Intersecting translucent geometry may still require a different rendering technique.", "只读显示配置的渲染状态和材质资源。相交半透明几何仍可能需要其他渲染技术。");

	String CURVE_EASING_DEFAULT = TranslationRegistry.register(key("curve_easing_default"),
			"Default curve easing", "默认曲线缓动");
	String CURVE_EASING = TranslationRegistry.register(key("curve_easing"),
			"Curve easing", "曲线缓动");
	String ADD_CURVE_EASING = TranslationRegistry.register(key("add_curve_easing"),
			"Add curve with easing", "添加曲线并选择缓动");
	String BATCH_CURVE_EASING = TranslationRegistry.register(key("batch_curve_easing"),
			"Choose easing for selected keys", "为选中关键帧选择缓动");
	String CURVE_EASING_TIP = TranslationRegistry.register(key("curve_easing_tip"),
			"Choose a Bezier easing preset. It shapes segments as new keys are added; the initial single key has no segment. Existing expression clips retain their native behavior.", "选择贝塞尔缓动预设，之后新增关键帧时设置相邻曲线段；初始单个关键帧尚无曲线段。已有表达式片段保留原行为。");
	String BATCH_CURVE_EASING_TIP = TranslationRegistry.register(key("batch_curve_easing_tip"),
			"Marquee-select keys, then choose an easing preset. One undo restores all edited handles; native expression clips may override the curve.", "框选关键帧后选择缓动预设，可一次撤销全部手柄变化；原生表达式片段可能覆盖曲线求值。");
	String FEATURE_SCALE_CURVE_LINK = TranslationRegistry.register(key("feature." + SCALE_LINK_FEATURE),
			"Link scale XYZ curves and handles", "缩放 XYZ 曲线与手柄联动");
	String FEATURE_CURVE_EASING = TranslationRegistry.register(key("feature." + CURVE_EASING_FEATURE),
			"Choose easing when adding curves", "添加曲线时选择缓动");
	String FEATURE_BATCH_CURVE_EASING = TranslationRegistry.register(key("feature." + BATCH_EASING_FEATURE),
			"Batch edit selected easing", "批量修改选中曲线缓动");
	String FEATURE_COMPACT_WINDOW_TITLES = TranslationRegistry.register(key("feature." + COMPACT_TITLE_FEATURE),
			"Compact window titles", "窗口标题仅显示文件名");
	String FEATURE_TITLE_PATH_CONFLICTS = TranslationRegistry.register(key("feature." + TITLE_CONFLICT_FEATURE),
			"Show full paths for duplicate titles", "同名窗口显示完整路径");
	String FEATURE_TITLE_PATH_TOOLTIP = TranslationRegistry.register(key("feature." + TITLE_PATH_TOOLTIP_FEATURE),
			"Show full path on title hover", "窗口标题悬浮显示完整路径");

	/// 编辑器文案初始化时一并加载悬浮说明，不依赖客户端 GUI 工具的登记调用。
	String TOOLTIPS = PhotonEditorTooltipTranslationKeys.FEATURE_HOVER_STYLE_DELTA;

	static String key(String name) {
		return PREFIX + name;
	}
}
