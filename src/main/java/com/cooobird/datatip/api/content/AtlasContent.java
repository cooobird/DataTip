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

/// 整张纹理。
public record AtlasContent(
    ResourceLocation texturePath,
    int width,
    int height
) implements BindableContent {
    public AtlasContent {
        width = ContentBounds.dimension(width);
        height = ContentBounds.dimension(height);
    }

    public static AtlasContent of(ResourceLocation texturePath, int width, int height) {
        return new AtlasContent(texturePath, width, height);
    }

    public static AtlasContent fromBlock(ResourceLocation id, int size) {
        return of(id.withPath("textures/block/" + id.getPath() + ".png"), size, size);
    }

    public static AtlasContent fromItem(ResourceLocation id, int size) {
        return of(id.withPath("textures/item/" + id.getPath() + ".png"), size, size);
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
            context, drawWidth, drawHeight, RenderPhase.VISUAL_2D, "atlas",
            (graphics, x, y, scale, alpha) -> graphics.blit(
                texturePath, x, y, ContentBounds.scaledSize(drawWidth, scale), ContentBounds.scaledSize(drawHeight, scale),
                0, 0, width, height, width, height
            )
        );
    }
}
