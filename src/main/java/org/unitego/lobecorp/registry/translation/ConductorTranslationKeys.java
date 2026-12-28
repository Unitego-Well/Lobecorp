package org.unitego.lobecorp.registry.translation;


import static org.unitego.lobecorp.registry.translation.TranslationRegistry.register;

public interface ConductorTranslationKeys {
	String KEY_CATEGORY_LOBECORP_CONDUCTOR = register("key.category.containment.conductor", "Conductor", "指挥家");
	String KEY_LOBECORP_CONDUCTOR_FOLLOW = register("key.containment.conductor.follow", "Follow selected unit", "跟随选中单位");
	String KEY_LOBECORP_CONDUCTOR_ROTATE_LEFT = register("key.containment.conductor.rotate_left", "Rotate camera left", "镜头左转");
	String KEY_LOBECORP_CONDUCTOR_ROTATE_RIGHT = register("key.containment.conductor.rotate_right", "Rotate camera right", "镜头右转");
	String KEY_LOBECORP_CONDUCTOR_TOGGLE = register("key.containment.conductor.toggle", "Toggle conductor mode", "切换指挥家模式");
	String SCREEN_LOBECORP_CONDUCTOR_ATTACK = register("screen.containment.conductor.attack", "Attack", "攻击");
	String SCREEN_LOBECORP_CONDUCTOR_MOVE = register("screen.containment.conductor.move", "Move", "移动");
	String SCREEN_LOBECORP_CONDUCTOR_ORDER_RETURN = register("screen.containment.conductor.order_return", "Returning to origin", "返回原点");
	String SCREEN_LOBECORP_CONDUCTOR_RELEASE = register("screen.containment.conductor.release", "Release selected", "释放选中单位");
	String SCREEN_LOBECORP_CONDUCTOR_STOP = register("screen.containment.conductor.stop", "Stop", "停止");
	String SCREEN_LOBECORP_CONDUCTOR_TITLE = register("screen.containment.conductor.title", "Conductor", "指挥家");
}
