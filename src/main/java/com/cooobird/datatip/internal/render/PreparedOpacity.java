package com.cooobird.datatip.internal.render;

import com.cooobird.datatip.api.render.PreparedImageDraw;
import com.mojang.blaze3d.systems.RenderSystem;

/// 在内置纹理和模型提交期间应用透明度。第三方命令仍自行处理传入的 alpha。
public final class PreparedOpacity {
    private PreparedOpacity() {
    }

    public static PreparedImageDraw apply(PreparedImageDraw draw, boolean model) {
        return (context, x, y, alpha) -> {
            if (alpha <= 0) return;
            // 即时纹理不能越过前面的矩形。模型入口已在设置裁剪区域前提交。
            if (!model) context.graphics().flush();
            if (alpha >= 1 && RenderSystem.getShaderColor()[3] == 1) {
                draw.render(context, x, y, 1.0f);
                return;
            }
            float[] color = RenderSystem.getShaderColor().clone();
            float opacity = color[3] * Math.min(alpha, 1.0f);
            try (BlendState ignored = !model && opacity < 1 ? new BlendState() : null) {
                if (opacity < 1) {
                    RenderSystem.enableBlend();
                    RenderSystem.defaultBlendFunc();
                }
                RenderSystem.setShaderColor(color[0], color[1], color[2], opacity);
                try {
                    draw.render(context, x, y, 1.0f);
                } finally {
                    // 数量文字、耐久条等可能仍在共享缓冲中。
                    if (model) context.graphics().flush();
                }
            } finally {
                RenderSystem.setShaderColor(color[0], color[1], color[2], color[3]);
            }
        };
    }
}
