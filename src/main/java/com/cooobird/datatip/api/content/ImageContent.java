package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.api.node.BindableContent;
import com.cooobird.datatip.api.node.BindingValues;
import com.cooobird.datatip.api.render.RenderPhase;
import com.cooobird.datatip.internal.layout.ContentBounds;
import com.cooobird.datatip.internal.layout.PreparedVisualLayout;
import net.minecraft.resources.ResourceLocation;

import java.util.Set;

/// 图片内容，渲染自定义纹理图片。
public record ImageContent(
    ResourceLocation texture,  // 纹理资源路径
    int width,                 // 渲染宽度
    int height,                // 渲染高度
    int u,                     // 纹理 U 偏移
    int v,                     // 纹理 V 偏移
    int textureWidth,          // 纹理总宽度
    int textureHeight
) implements BindableContent {
    public ImageContent {
        width = ContentBounds.dimension(width);
        height = ContentBounds.dimension(height);
        textureWidth = ContentBounds.dimension(textureWidth);
        textureHeight = ContentBounds.dimension(textureHeight);
    }

    public static ImageContent of(ResourceLocation texture, int width, int height) {
        return new ImageContent(texture, width, height, 0, 0, width, height);
    }

    private static final Set<String> BINDINGS = Set.of("width", "height");

    @Override
    public Set<String> bindingKeys() {
        return BINDINGS;
    }

    @Override
    public TipContent bind(BindingValues values) {
        int drawWidth = values.pixels("width", width, 1);
        int drawHeight = values.pixels("height", height, 1);
        return context -> prepare(context, drawWidth, drawHeight);
    }

    @Override
    public PreparedLayout prepare(TipPrepareContext context) {
        return prepare(context, width, height);
    }

    private PreparedLayout prepare(TipPrepareContext context, int drawWidth, int drawHeight) {
        return PreparedVisualLayout.prepare(
            context, drawWidth, drawHeight, RenderPhase.VISUAL_2D, "image",
            (graphics, x, y, scale, alpha) -> graphics.blit(
                texture, x, y, ContentBounds.scaledSize(drawWidth, scale), ContentBounds.scaledSize(drawHeight, scale),
                u, v, width, height, textureWidth, textureHeight
            )
        );
    }
}
