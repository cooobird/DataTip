package com.cooobird.datatip.api.render;

/// 需要独立维护三维渲染状态的模型载荷。
public record ModelCommandPayload(String token, PreparedImageDraw draw) implements RenderPayload {
}
