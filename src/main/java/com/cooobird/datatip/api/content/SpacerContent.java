package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.api.node.BindableContent;
import com.cooobird.datatip.api.node.BindingValues;
import com.cooobird.datatip.internal.layout.ContentBounds;
import com.cooobird.datatip.internal.layout.PreparedLeafSupport;

import java.util.Set;

/// 固定间距，或参与父容器的剩余宽度分配。
public record SpacerContent(int width, int height, boolean fillWidth) implements BindableContent {
    public SpacerContent {
        width = ContentBounds.spacing(width);
        height = ContentBounds.spacing(height);
    }

    public static SpacerContent of(int height) {
        return new SpacerContent(0, height, false);
    }

    private static final Set<String> BINDINGS = Set.of("width", "height", "fillWidth");

    @Override
    public Set<String> bindingKeys() {
        return BINDINGS;
    }

    @Override
    public TipContent bind(BindingValues values) {
        return new SpacerContent(values.pixels("width", width, 0), values.pixels("height", height, 0),
            values.flag("fillWidth", fillWidth));
    }

    @Override
    public PreparedLayout prepare(TipPrepareContext context) {
        int allocated = (int) Math.min(width, context.measureSpec().hardMaxWidth());
        var layout = PreparedLeafSupport.empty(allocated, height);
        return fillWidth ? layout.withFillWidth(w -> PreparedLeafSupport.empty(w, height)) : layout;
    }
}
