package org.unitego.lobecorp.registry.translation;

import static org.unitego.lobecorp.registry.translation.TranslationRegistry.register;

public interface ResourceBreakTranslationKeys {
	String PANIC = register("panic_type.lobecorp.panic", "Panic", "失神");
	String ATROPHIED = register("panic_type.lobecorp.atrophied", "Atrophied", "萎缩");
	String AGITATED = register("panic_type.lobecorp.agitated", "Agitated", "躁动");
	String FINAL_CURTAIN = register("soul_type.lobecorp.final_curtain", "Final Curtain", "终幕");
	String FINAL_CURTAIN_DESCRIPTION = register("soul_type.lobecorp.final_curtain.description",
			"Each Soul loss reduces maximum Health by its fraction of maximum Soul times 0.1 times current maximum Health. Fully restore Soul to clear the accumulated reduction.",
			"每次按实际灵魂损失比例 × 0.1 × 当前最大生命值上限削减生命上限；灵魂恢复满后解除累计削减。");
	String FRACTURED_ECHO = register("soul_type.lobecorp.fractured_echo", "Fractured Echo", "残响");
	String FRACTURED_ECHO_DESCRIPTION = register("soul_type.lobecorp.fractured_echo.description",
			"Each Soul loss reduces maximum Health by its fraction of maximum Soul times 0.5 times current maximum Health. Depletion sustains Weakness I. Fully restore Soul to clear the penalties.",
			"每次按实际灵魂损失比例 × 0.5 × 当前最大生命值上限削减生命上限；归零维持虚弱 I，灵魂恢复满后解除。");
}
