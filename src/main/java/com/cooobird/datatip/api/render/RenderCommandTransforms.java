package com.cooobird.datatip.api.render;

import com.cooobird.datatip.api.layout.TipRect;

import java.util.ArrayList;
import java.util.List;

/// 在不修改绘制载荷的前提下平移命令树。
public final class RenderCommandTransforms {
    private RenderCommandTransforms() {
    }

    public static RenderCommandGroup translate(RenderCommandGroup group, long offsetX, long offsetY) {
        return RenderCommandGroup.translatedLayer(
            group.offsetZ(),
            group.sourceIndex(),
            offsetX,
            offsetY,
            List.of(group)
        );
    }

    public static List<RenderCommand> translate(List<RenderCommand> commands, long offsetX, long offsetY) {
        return translate(commands, offsetX, offsetY, false);
    }

    public static List<RenderCommand> translateInPaintOrder(List<RenderCommand> commands, long offsetX, long offsetY) {
        return translate(commands, offsetX, offsetY, true);
    }

    private static List<RenderCommand> translate(List<RenderCommand> commands, long dx, long dy, boolean reindex) {
        ArrayList<RenderCommand> translated = new ArrayList<>(commands.size());
        for (RenderCommand command : commands) {
            TipRect clip = command.clipBounds();
            translated.add(RenderCommand.positioned(command.phase(), reindex ? 0 : command.offsetZ(),
                reindex ? translated.size() : command.sourceIndex(), command.bounds().translate(dx, dy),
                clip == null ? null : clip.translate(dx, dy), command.payload()));
        }
        return List.copyOf(translated);
    }

    public static TipRect translate(TipRect bounds, long offsetX, long offsetY) {
        return bounds.translate(offsetX, offsetY);
    }
}
