package org.unitego.lobecorp.registry.translation;

import java.math.BigDecimal;

public interface CurioPendingTranslationKeys {
	String BEAR_PAWS_WORK = TranslationRegistry.register("item.ego_curios.bear_paws_curios.description.0",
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
