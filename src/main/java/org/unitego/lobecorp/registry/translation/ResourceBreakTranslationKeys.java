package org.unitego.lobecorp.registry.translation;

import static org.unitego.lobecorp.registry.translation.TranslationRegistry.register;

public interface ResourceBreakTranslationKeys {
	String PANIC = register("panic_type.lobecorp.panic", "Panic", "失神");
	String ATROPHIED = register("panic_type.lobecorp.atrophied", "Atrophied", "萎缩");
	String AGITATED = register("panic_type.lobecorp.agitated", "Agitated", "躁动");
	String FINAL_CURTAIN = register("soul_type.lobecorp.final_curtain", "Final Curtain", "终幕");
	String FINAL_CURTAIN_DESCRIPTION = register("soul_type.lobecorp.final_curtain.description",
			"Missing Soul reduces maximum Health by its missing fraction times 10%. Soul depletion increases all damage taken by 10% until Soul is full.",
			"按当前缺失灵魂的比例 × 10% 削减生命上限。灵魂耗尽时，受到的所有伤害提高 10%，直至灵魂回满。");
	String FRACTURED_ECHO = register("soul_type.lobecorp.fractured_echo", "Fractured Echo", "残响");
	String FRACTURED_ECHO_DESCRIPTION = register("soul_type.lobecorp.fractured_echo.description",
			"Missing Soul reduces maximum Health by its missing fraction times 50%. Soul depletion increases all damage taken by 5% and sustains Weakness I until Soul is full.",
			"按当前缺失灵魂的比例 × 50% 削减生命上限。灵魂耗尽时，受到的所有伤害提高 5%，并维持虚弱 I，直至灵魂回满。");
}
