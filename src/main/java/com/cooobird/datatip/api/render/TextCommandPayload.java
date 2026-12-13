package com.cooobird.datatip.api.render;

/// 使用字体缓冲区绘制的文字载荷，与其他命令共同排序。
public record TextCommandPayload(String token, PreparedTextDraw draw) implements RenderPayload {
}
