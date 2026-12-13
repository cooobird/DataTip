package com.cooobird.datatip.api.render;

/// 图片阶段的普通二维绘制载荷。
public record Visual2DCommandPayload(String token, PreparedImageDraw draw) implements RenderPayload {
}
