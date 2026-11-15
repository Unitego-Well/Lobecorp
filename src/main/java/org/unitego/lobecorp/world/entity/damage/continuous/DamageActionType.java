package org.unitego.lobecorp.world.entity.damage.continuous;

/// 允许客户端报告的行为仍由服务端限定为发送者自身，客户端不能指定目标或伤害量。
public record DamageActionType(boolean clientReportable, boolean countedCharacters) {
}
