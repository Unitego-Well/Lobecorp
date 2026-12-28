package org.unitego.lobecorp.registry.translation;

import static org.unitego.lobecorp.registry.translation.TranslationRegistry.register;

public interface ServerConfigTranslationKeys {
	String EVENTS = register("lobecorp.configuration.server.events", "Events", "事件");
	String EVENTS_MIDNIGHT_CLEANUP = register("lobecorp.configuration.server.events.midnight_cleanup", "Midnight cleanup", "深夜清扫");
	String EVENTS_MIDNIGHT_CLEANUP_WAVE = register("lobecorp.configuration.server.events.midnight_cleanup.wave", "Wave", "浪潮");
	String EVENTS_BUDGET = register("lobecorp.configuration.server.events.budget", "Runtime budget", "运行预算");
	String DEBUG = register("lobecorp.configuration.server.debug", "Debug", "调试");

	static String path(String key) {
		return "lobecorp.configuration.server." + key;
	}
}
