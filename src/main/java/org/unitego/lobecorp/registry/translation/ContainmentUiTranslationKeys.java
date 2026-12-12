package org.unitego.lobecorp.registry.translation;

import org.unitego.lobecorp.world.containment.work.WorkSnapshot.Phase;

import org.unitego.lobecorp.world.containment.WorkType;

import static org.unitego.lobecorp.registry.translation.TranslationRegistry.register;

public interface ContainmentUiTranslationKeys {
	String EXTRACTION_EMPTY = register("containment.lobecorp.extraction.empty",
			"No abnormality definitions are available for extraction.", "当前没有可提取的异想体定义。");
	String EXTRACTION_START = register("containment.lobecorp.extraction.start",
			"Extract candidates (%s settled energy)", "提取候选（消耗 %s 已结算能源）");
	String EXTRACTION_CLAIM = register("containment.lobecorp.extraction.claim",
			"Claim specimen %s · %s", "领取候选 %s · %s");
	String ORDEAL_LEVEL = register("containment.lobecorp.ordeal.level", "Meltdowns: %s / %s", "融毁等级：%s / %s");
	String ORDEAL_ACTIVE = register("containment.lobecorp.ordeal.active", "Ordeal active", "考验进行中");
	String THREE_BIRDS_ACTIVE = register("containment.lobecorp.three_birds.active",
			"Apocalypse Bird event · %s birds left to suppress", "终末鸟合体事件 · 剩余 %s 只鸟待镇压");
	String THREE_BIRDS_SETTLED = register("containment.lobecorp.three_birds.settled",
			"Apocalypse Bird event settled. Apocalypse Bird research +30.", "终末鸟事件已结算，终末鸟研究点 +30。");
	String ORDEAL_ENDED = register("containment.lobecorp.ordeal.ended", "Ordeal ended this shift", "本班考验已结束");
	String PROFILE_KEY = register("key.lobecorp.containment.profile", "Supervisor profile", "主管档案");
	String WORK_KEY = register("key.lobecorp.containment.work", "Work interaction", "工作互动");
	String CATEGORY = register("key.category.lobecorp.containment", "Containment", "收容管理");
	String PROFILE = register("screen.lobecorp.containment.profile", "Supervisor profile", "主管档案");
	String UNIT = register("screen.lobecorp.containment.unit", "Containment unit", "单元工作终端");
	String CONTROL = register("screen.lobecorp.containment.control", "Facility control", "设施总控");
	String RESEARCH = register("screen.lobecorp.containment.research", "Research station", "独立研发台");
	String EGO = register("screen.lobecorp.containment.ego", "E.G.O. suit · %s · %s", "E.G.O. 整甲 · %s · %s");
	String EGO_EMPTY = register("screen.lobecorp.containment.ego_empty", "E.G.O. suit slot · Empty", "E.G.O. 整甲槽 · 空置");
	String SUIT_ACTIVE = register("screen.lobecorp.containment.suit_active", "Active", "有效");
	String SUIT_SUPPRESSED = register("screen.lobecorp.containment.suit_suppressed", "Suppressed", "压制");
	String PROFILE_BINDINGS = register("screen.lobecorp.containment.profile_bindings", "Profile [%s] · Work [%s]", "主管档案 [%s] · 工作互动 [%s]");
	String VIRTUE_PROGRESS = register("screen.lobecorp.containment.virtue_progress", "%s %s · %s effective / %s base",
			"%s %s · 有效 %s / 基础 %s");
	String PANIC = register("screen.lobecorp.containment.panic", "Panic · %s · Rationality %s / %s", "恐慌 · %s · 理智 %s / %s");
	String PANIC_ACTIVE = register("screen.lobecorp.containment.panic_active", "Active", "已触发");
	String PANIC_CLEAR = register("screen.lobecorp.containment.panic_clear", "Clear", "正常");
	String WAITING = register("screen.lobecorp.containment.waiting", "Waiting for the facility…", "正在等待设施响应…");
	String CLOSED = register("screen.lobecorp.containment.closed", "Station unavailable or out of range.", "终端不可用或超出交互范围。");
	String DENIED = register("screen.lobecorp.containment.denied", "Action unavailable. Check the current conditions.", "当前无法执行，请检查操作条件。");
	String REFRESH = register("screen.lobecorp.containment.refresh", "Refresh", "刷新");
	String PREVIOUS = register("screen.lobecorp.containment.previous", "Previous page", "上一页");
	String NEXT = register("screen.lobecorp.containment.next", "Next page", "下一页");
	String UNIT_NUMBER = register("screen.lobecorp.containment.unit_number", "Unit · %s", "单元编号 · %s");
	String QLIPHOTH = register("screen.lobecorp.containment.qliphoth", "Qliphoth counter · %s", "逆卡巴拉计数 · %s");
	String UNKNOWN = register("screen.lobecorp.containment.unknown", "Unidentified specimen", "未识别标本");
	String ARCHIVE = register("screen.lobecorp.containment.archive", "Special Archive", "特殊档案");
	String ARCHIVE_ACTIVE = register("screen.lobecorp.containment.archive_active", "An archive challenge is active", "特殊档案挑战正在进行");
	String ARCHIVE_NO_HISTORY = register("screen.lobecorp.containment.archive_no_history", "Unlock a research entry to recall it", "解锁研究条目后可开启回忆");
	String ARCHIVE_MEMORY = register("screen.lobecorp.containment.archive_memory", "Start archive recall", "启动档案回忆");
	String ARCHIVE_TRACE = register("screen.lobecorp.containment.archive_trace", "Deduce trace (1 carrier)", "痕迹反推（消耗 1 个载体）");
	String ARCHIVE_MIRROR = register("screen.lobecorp.containment.archive_mirror", "Enter mirror world", "进入镜世界");
	String EXCHANGE_EMERALDS = register("screen.lobecorp.containment.exchange_emeralds", "Exchange 16 emeralds for a dormant egg", "用 16 颗绿宝石兑换休眠卵");
	String EXCHANGE_TRACE = register("screen.lobecorp.containment.exchange_trace", "Exchange a trace carrier for a dormant egg", "用痕迹载体兑换休眠卵");
	String VISIT_DISGUISE = register("screen.lobecorp.containment.visit_disguise", "A visitor is requesting a temporary guest room.", "一名来访者申请临时客房。");
	String VISIT_APPROVE = register("screen.lobecorp.containment.visit_approve", "Approve visit", "批准造访");
	String VISIT_REJECT = register("screen.lobecorp.containment.visit_reject", "Reject visit", "拒绝造访");
	String EMPLOYEE_HIRE = register("screen.lobecorp.containment.employee_hire", "Hire employee (8 emeralds)", "招募员工（8 颗绿宝石）");
	String EMPLOYEE_ASSIGN = register("screen.lobecorp.containment.employee_assign", "Assign %s · %s", "分配 %s · %s");
	String EMPLOYEE_LOG = register("screen.lobecorp.containment.employee_log", "%s · %s · %s positive boxes · %s", "%s · %s · %s 个正能量盒 · %s");
	String WORK_CURIO_GIFT = register("screen.lobecorp.containment.work_curio_gift",
			"%s granted you %s.", "%s 赐予了你 %s。");
	String NO_SPECIMEN = register("screen.lobecorp.containment.no_specimen", "No specimen", "无标本");
	String MONITOR = register("screen.lobecorp.containment.monitor", "%s · %s", "%s · %s");
	String CONTAINED = register("screen.lobecorp.containment.contained", "Contained", "已收容");
	String BREACHED = register("screen.lobecorp.containment.breached", "Breached", "已突破");
	String DORMANT = register("screen.lobecorp.containment.dormant", "Dormant", "休眠中");
	String REVIVING = register("screen.lobecorp.containment.reviving", "Reviving", "复苏中");
	String RELOCATING = register("screen.lobecorp.containment.relocating", "Relocating", "迁移中");
	String SHIFT = register("screen.lobecorp.containment.shift", "Shift energy · %s / %s", "班次能量 · %s / %s");
	String ENERGY = register("screen.lobecorp.containment.energy", "Settled energy · %s", "结算能量 · %s");
	String START_SHIFT = register("screen.lobecorp.containment.start_shift", "Start shift", "开启班次");
	String SETTLE_SHIFT = register("screen.lobecorp.containment.settle_shift", "Settle shift", "达标收工");
	String STOP_SHIFT = register("screen.lobecorp.containment.stop_shift", "End shift without settlement", "终止班次，放弃本次结算");
	String ENERGY_TARGET = register("screen.lobecorp.containment.energy_target", "Positive energy target", "正能量目标");
	String RESEARCH_POINTS = register("screen.lobecorp.containment.research_points", "Research points · %s", "研究点 · %s");
	String UNLOCK = register("screen.lobecorp.containment.unlock", "Unlock next record · %s research points", "解锁下一条档案 · %s 研究点");
	String NO_BLUEPRINTS = register("screen.lobecorp.containment.no_blueprints", "No unlocked blueprints", "暂无已解锁蓝图");
	String NO_SHIFT = register("screen.lobecorp.containment.no_shift", "No active shift", "尚未开班");
	String TRAIN = register("screen.lobecorp.containment.train", "Train %s · %s points · %s energy",
			"培训%s · 当前 %s 点 · 消耗 %s 能量");
	String RECIPE = register("screen.lobecorp.containment.recipe", "Produce %s · %s energy", "研发%s · 消耗 %s 能量");
	String MATERIAL = register("screen.lobecorp.containment.material", "  %s × %s", "  %s × %s");
	String INSTINCT = register("screen.lobecorp.containment.instinct", "Instinct", "本能");
	String INSIGHT = register("screen.lobecorp.containment.insight", "Insight", "洞察");
	String ATTACHMENT = register("screen.lobecorp.containment.attachment", "Attachment", "沟通");
	String REPRESSION = register("screen.lobecorp.containment.repression", "Repression", "压迫");
	String RESERVE = register("screen.lobecorp.containment.reserve", "Reserve · %s", "预约 · %s");
	String WORK_PROGRESS = register("hud.lobecorp.containment.work_progress", "%s · PE %s / NE %s · %s boxes",
			"%s · 正能量 %s / 负能量 %s · 共 %s 盒");
	String WORK_QUEUED = register("hud.lobecorp.containment.work_queued", "%s reserved · Enter the room", "已预约%s · 请进入收容室");
	String WORK_TIMING = register("hud.lobecorp.containment.timing", "Work time · %s%%", "有效工作进度 · %s%%");
	String WORK_PAUSED = register("hud.lobecorp.containment.paused", "Paused · Seal the room · %s%%", "已暂停 · 请密封收容室 · %s%%");
	String WORK_COMPLETED = register("hud.lobecorp.containment.completed", "Work completed", "工作完成");
	String WORK_LEFT = register("hud.lobecorp.containment.left", "Left the containment room early", "提前离开收容室");
	String WORK_CANCELLED = register("hud.lobecorp.containment.cancelled", "Work cancelled", "工作已取消");
	String WORK_DIED = register("hud.lobecorp.containment.died", "Work ended on death", "工作因死亡中止");
	String WORK_SHIFT_ENDED = register("hud.lobecorp.containment.shift_ended", "Shift ended", "班次结束");

	static String employeePhase(Phase phase) {
		return switch (phase) {
			case COMPLETED -> WORK_COMPLETED;
			case LEFT -> WORK_LEFT;
			case DIED -> WORK_DIED;
			case SHIFT_ENDED -> WORK_SHIFT_ENDED;
			default -> WORK_CANCELLED;
		};
	}
	String WORK_GRADE = register("hud.lobecorp.containment.grade", "%s · %s", "%s · %s");
	String GRADE_GOOD = register("hud.lobecorp.containment.good", "Good", "优");
	String GRADE_NORMAL = register("hud.lobecorp.containment.normal", "Normal", "良");
	String GRADE_BAD = register("hud.lobecorp.containment.bad", "Bad", "差");
	String WORK_INSTINCT = register("hud.lobecorp.containment.instinct", "Approach with an empty hand or meat and press %s",
			"空手或持肉靠近目标，按 %s");
	String WORK_INSIGHT = register("hud.lobecorp.containment.insight", "Aim at the marked point and press %s",
			"瞄准标记点，按 %s");
	String WORK_ATTACHMENT = register("hud.lobecorp.containment.attachment", "Empty hands · 2–5 blocks away · Time your %s press",
			"双手空置 · 距离目标 2–5 格 · 找准时机按 %s");
	String WORK_REPRESSION = register("hud.lobecorp.containment.repression", "Aim while sneaking with a stick · Hold %s",
			"手持木棍，潜行瞄准目标 · 按住 %s");
	String WORK_TARGET = register("hud.lobecorp.containment.work_target", "Target %s · %s, %s, %s · %s m",
			"目标%s · %s，%s，%s · %s 米");
	String TARGET_AHEAD = register("hud.lobecorp.containment.target_ahead", " ahead", "在前方");
	String TARGET_LEFT = register("hud.lobecorp.containment.target_left", " left", "在左侧");
	String TARGET_RIGHT = register("hud.lobecorp.containment.target_right", " right", "在右侧");
	String TARGET_BEHIND = register("hud.lobecorp.containment.target_behind", " behind", "在后方");

	static String workType(WorkType type) {
		return switch (type) {
			case INSTINCT -> INSTINCT;
			case INSIGHT -> INSIGHT;
			case ATTACHMENT -> ATTACHMENT;
			case REPRESSION -> REPRESSION;
		};
	}
}
