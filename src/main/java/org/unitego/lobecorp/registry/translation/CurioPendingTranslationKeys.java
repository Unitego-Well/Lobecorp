package org.unitego.lobecorp.registry.translation;

import java.math.BigDecimal;

public interface CurioPendingTranslationKeys {
	String HARMONY_SPEED = TranslationRegistry.register(
			"item.lobecorp.harmony_curios.pending.speed",
			"Pending: the +10 attack speed effect has no defined duration and is disabled.",
			"缺定义：临时提高10点攻击速度的持续时间未定义，暂不启用增速。");
	String OUR_GALAXY_RECOVERY = TranslationRegistry.register(
			"item.lobecorp.our_galaxy_curios.pending.recovery",
			"Pending: periodic healing amount and interval are undefined; healing is disabled.",
			"缺定义：定时恢复生命的恢复量与间隔未定义，暂不启用恢复。");
	String COMPREHENSION_EYE = TranslationRegistry.register(
			"item.lobecorp.comprehension_eye_curios.pending.effect",
			"Pending: the eye accessory's special effect is undefined; its model is missing.",
			"缺定义：理解眼饰的专属效果未定义，模型仍缺失。");
	String COMPREHENSION_BACK_VERSION = TranslationRegistry.register(
			"item.lobecorp.comprehension_back_curios.pending.version",
			"Pending: ALEPH version differences are undefined.",
			"待定义：ALEPH版本差异。");
	String DISCORD_PANIC = TranslationRegistry.register(
			"item.lobecorp.discord_curios.pending.panic",
			"Pending: employee panic rules are unavailable; current immunity only checks non-depleting health or resource damage.",
			"缺依赖：员工恐慌系统未接入；当前免伤仅判定生命或对应资源不会耗尽。");

	String BEAR_PAWS_WORK = TranslationRegistry.register("item.lobecorp.bear_paws_curios.description.0",
			"Happy Teddy Bear work success rate +10 percentage points.", "对快乐泰迪工作时，成功率 +10 个百分点。");

	static String registerWorkAttributes(String key, double success, double speed) {
		return TranslationRegistry.register(key,
				"Work success rate " + signed(success) + " percentage points · Work speed " + signed(speed) + " points.",
				"工作成功率 " + signed(success) + " 个百分点 · 工作速度 " + signed(speed) + " 点。");
	}

	private static String signed(double points) {
		return (points > 0 ? "+" : "") + BigDecimal.valueOf(points).stripTrailingZeros().toPlainString();
	}
}
