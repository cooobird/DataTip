package com.cooobird.datatip.api.render;

/// 在当前局部叠放上下文中覆盖二维或模型内容的载荷。
public record OverlayCommandPayload(String token, PreparedImageDraw draw) implements RenderPayload {
}
