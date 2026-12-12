package org.unitego.lobecorp.registry.translation;

import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.world.containment.AbnormalityCatalog;
import org.unitego.lobecorp.world.containment.CatalogResearch;
import org.unitego.lobecorp.world.containment.ToolBehavior.Effect;
import org.unitego.lobecorp.world.containment.ToolBehavior.Mode;
import org.unitego.lobecorp.world.containment.WorkType;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;

public final class AbnormalityCatalogTranslationKeys {
	static {
		var entries = AbnormalityCatalog.defined().entries();
		entries.forEach(entry -> register(entry, entries));
	}

	private AbnormalityCatalogTranslationKeys() {}

	private static void register(AbnormalityCatalog.Entry entry, List<AbnormalityCatalog.Entry> catalog) {
		TranslationRegistry.register(entry.key("name"), entry.english(), entry.chinese());
		entry.code().ifPresent(code -> TranslationRegistry.register(entry.key("code"), "Designation " + code, "编号 " + code));
		entry.toolMode().ifPresent(mode -> {
			String english = switch (mode) {
				case INSTANT -> "Use once";
				case CHANNELLED -> "Hold to use";
				case BORROWED -> "Borrow and return";
			};
			String chinese = switch (mode) {
				case INSTANT -> "单次使用";
				case CHANNELLED -> "持续使用";
				case BORROWED -> "借用与归还";
			};
			TranslationRegistry.register(entry.key("tool"), entry.toolEnglish().orElse(english), entry.toolChinese().orElse(chinese));
		});
		entry.disguiseEnglish().ifPresent(english ->
				TranslationRegistry.register(entry.key("disguise"), english, entry.disguiseChinese().orElseThrow()));
		if (entry.toolMode().isPresent()) {
			registerToolArchive(entry);
		} else {
			registerWorkArchive(entry, catalog);
		}
	}

	private static void registerWorkArchive(AbnormalityCatalog.Entry entry, List<AbnormalityCatalog.Entry> catalog) {
		archive(entry, "preferences", "title", "Work preferences", "工作偏好");
		var instinct = percentage(entry, WorkType.INSTINCT);
		var insight = percentage(entry, WorkType.INSIGHT);
		var attachment = percentage(entry, WorkType.ATTACHMENT);
		var repression = percentage(entry, WorkType.REPRESSION);
		archive(entry, "preferences", "details",
				"Instinct %s · Insight %s · Attachment %s · Repression %s".formatted(instinct, insight, attachment, repression),
				"本能 %s · 洞察 %s · 沟通 %s · 压迫 %s".formatted(instinct, insight, attachment, repression));
		archive(entry, "management", "title", "Containment and armor", "管理情报与护甲");
		archive(entry, "management", "details",
				"Qliphoth Counter: " + entry.counter() + " · Retaliation: " + retaliation(entry, false),
				"逆卡巴拉计数：" + entry.counter() + " · 反击：" + retaliation(entry, true));
		archive(entry, "escape_weapons", "title", "Breach and weapons", "出逃情报与武器");
		archive(entry, "escape_weapons", "details",
				entry.escapable() ? "Can breach containment." : "Cannot breach containment.",
				entry.escapable() ? "能够突破收容。" : "无法突破收容。");
		var relationIds = new LinkedHashSet<>(entry.linkedIds());
		entry.parentId().ifPresent(relationIds::add);
		catalog.stream().filter(candidate -> candidate.parentId().filter(entry.id()::equals).isPresent())
				.map(AbnormalityCatalog.Entry::id).forEach(relationIds::add);
		var relations = catalog.stream().filter(candidate -> relationIds.contains(candidate.id())).toList();
		archive(entry, "escape_weapons", "relations",
				relations.isEmpty() ? "No related specimens recorded."
						: "Related specimens: " + String.join(", ", relations.stream().map(AbnormalityCatalog.Entry::english).toList()),
				relations.isEmpty() ? "暂无关联标本记录。"
						: "关联标本：" + String.join("、", relations.stream().map(AbnormalityCatalog.Entry::chinese).toList()));
	}

	private static void registerToolArchive(AbnormalityCatalog.Entry entry) {
		var mode = entry.toolMode().orElseThrow();
		String english = switch (mode) {
			case INSTANT -> "Instant use. The effect applies immediately.";
			case CHANNELLED -> "Channel for up to " + entry.duration() + " ticks. Stay inside the containment room.";
			case BORROWED -> "Borrow for up to " + entry.duration() + " ticks. Keep the token in your inventory.";
		};
		String chinese = switch (mode) {
			case INSTANT -> "瞬发使用，效果立即生效。";
			case CHANNELLED -> "驻留上限 " + entry.duration() + " 刻，使用期间须留在收容室内。";
			case BORROWED -> "借用上限 " + entry.duration() + " 刻，借用期间须将令牌保留在背包内。";
		};
		if (entry.healing() > 0) {
			english += " Restores " + amount(entry.healing()) + " health on successful use.";
			chinese += " 成功使用后恢复 " + amount(entry.healing()) + " 点生命值。";
		}
		var effect = entry.toolEffect().orElse(Effect.NONE);
		english += effectDetails(effect, false);
		chinese += effectDetails(effect, true);
		archive(entry, "usage", "title", "Tool usage", "工具用法");
		archive(entry, "usage", "details", english, chinese);
		archive(entry, "risk", "title", "Tool risks", "工具风险");
		archive(entry, "risk", "details", mode == Mode.INSTANT
						? "Instant use leaves no active lease or return penalty."
						: "Invalid use ends the lease. Retaliation: " + retaliation(entry, false),
				mode == Mode.INSTANT
						? "瞬发使用没有持续租约或归还惩罚。" : "违规或超时会结束租约。反击：" + retaliation(entry, true));
	}

	private static String effectDetails(Effect effect, boolean chinese) {
		return switch (effect) {
			case NONE -> "";
			case MIRROR_OF_ADJUSTMENT -> chinese ? " 基础四维依序轮换，冷却 1200 刻。"
					: " Rotates base virtues in order. Cooldown: 1200 ticks.";
			case SKIN_PROPHECY -> chinese ? " 1200 刻内最大理智 +10，精神承伤系数 +0.25。"
					: " For 1200 ticks: +10 maximum sanity and +0.25 Spirit vulnerability.";
			case PORTRAIT_OF_ANOTHER_WORLD -> chinese ? " 将下次工作反噬转交同设施最近员工，绑定持续 1200 刻。"
					: " The nearest employee in this facility takes your next work retaliation within 1200 ticks.";
			case OLD_FAITH_AND_PROMISE -> chinese ? " 强化主手 E.G.O 武器，最高 3 级，失败降一级。"
					: " Reinforces the held E.G.O weapon up to level 3. Failure lowers it one level.";
			case BACKWARD_CLOCK -> chinese ? " 每 200 刻可充能一次，满 3 格后清除本设施未到期融毁。"
					: " Charge once every 200 ticks. Spend three charges to clear pending meltdowns in this facility.";
			case WE_CAN_CHANGE_ANYTHING -> chinese ? " 每 40 刻承受一次物理伤害，成功承伤且存活可换取 4 PE。"
					: " Every 40 ticks, survive a successful Physical hit to earn 4 PE.";
			case YOU_MUST_BE_HAPPY -> chinese ? " 正常归还后最大生命与最大理智各 +4，持续 1200 刻。超期使最大理智减少 4，持续 200 刻。"
					: " A proper return grants +4 maximum health and sanity for 1200 ticks. Overstaying reduces maximum sanity by 4 for 200 ticks.";
			case RESEARCH_NOTES -> chinese ? " 有效借用期间工作成功率和工作速度各 +10。"
					: " While borrowed, adds 10 points each to work success rate and speed.";
			case BEHAVIOR_ADJUSTMENT -> chinese ? " 有效借用期间移速和攻速各提升 15%。"
					: " While borrowed, increases movement and attack speeds by 15%.";
		};
	}

	private static String percentage(AbnormalityCatalog.Entry entry, WorkType type) {
		return BigDecimal.valueOf(entry.preference(type)).movePointRight(2).stripTrailingZeros().toPlainString() + "%%";
	}

	private static String retaliation(AbnormalityCatalog.Entry entry, boolean chinese) {
		var damage = entry.retaliation();
		return (chinese ? "物理 %s · 精神 %s · 侵蚀 %s · 灵魂 %s" : "Physical %s · Spirit %s · Erosion %s · Soul %s")
				.formatted(amount(damage.getOrDefault(LcDamageType.PHYSICS, 0F)),
						amount(damage.getOrDefault(LcDamageType.SPIRIT, 0F)),
						amount(damage.getOrDefault(LcDamageType.EROSION, 0F)),
						amount(damage.getOrDefault(LcDamageType.THE_SOUL, 0F)));
	}

	private static String amount(float amount) {
		return new BigDecimal(Float.toString(amount)).stripTrailingZeros().toPlainString();
	}

	private static void archive(AbnormalityCatalog.Entry entry, String stage, String field, String english, String chinese) {
		TranslationRegistry.register(CatalogResearch.archiveKey(entry.id(), stage, field), english, chinese);
	}
}
