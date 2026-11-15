package org.unitego.lobecorp.animation.demo;

import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;

/// 独立示例的资源契约与可调参数，不持有世界或播放实例。
public class LcAnimationDemo {
	public static final Identifier DEFINITION_ID = Lobecorp.id("example/attachment_draw");
	public static final Identifier MODEL_ID = Lobecorp.id("example/attachment_draw");
	public static final Identifier ANIMATION_ID = Lobecorp.id("example/attachment_draw");
	public static final String ANIMATION_NAME = "animation.example.attachment_draw";
	public static final String HEAD_BONE = "head";
	public static final String DRAW_BONE = "draw";
	public static final String DROP_BONE = "drop";
	public static final String FLOURISH_PARAMETER = "v.flourish";
	public static final String FLOURISH_QUERY = "q.example_flourish";
	public static final String HAND_X_PARAMETER = "v.hand_x";
	public static final String HAND_Y_PARAMETER = "v.hand_y";
	public static final String BACK_Y_PARAMETER = "v.back_y";
	public static final String BACK_Z_PARAMETER = "v.back_z";
	public static final Identifier PLAYER_RENDER_PROVIDER = Lobecorp.id("player");
	public static final String BACK_RENDER_NODE = "back";
	public static final String RIGHT_HAND_RENDER_NODE = "right_hand";
	public static final String LEFT_HAND_RENDER_NODE = "left_hand";
	public static final double MODEL_UNITS = 16;
	public static final double DURATION_SECONDS = 6;
	/// 对应手写资源的交接时间，单位为秒；调整时同步服务端与视觉覆盖的关键帧。
	public static final double HAND_TIME = 1.5;
	public static final double WORLD_TIME = 3;
	/// 头部摆动幅度，单位为度，由代码包装注入并随查询快照同步。
	public static final double DEFAULT_FLOURISH = 20;
	/// 在命令来源水平朝向前方放置白模，单位为格。
	public static final double SPAWN_DISTANCE = 2;
}
