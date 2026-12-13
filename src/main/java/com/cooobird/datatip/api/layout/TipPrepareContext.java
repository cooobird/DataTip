package com.cooobird.datatip.api.layout;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.TipLayoutContext;
import org.jetbrains.annotations.Nullable;

/// 准备单个内容节点时使用的不可变上下文。
public record TipPrepareContext(@Nullable TipLayoutContext layoutContext, TipMeasureSpec measureSpec) {
    public TipPrepareContext(@Nullable TipLayoutContext layoutContext, TipMeasureSpec measureSpec) {
        this.layoutContext = layoutContext;
        this.measureSpec = measureSpec;
    }

    /// 为不依赖 Minecraft 字体和物品栈的纯布局测试创建上下文。
    public TipPrepareContext(TipMeasureSpec measureSpec) {
        this(null, measureSpec);
    }

    public TipLayoutContext requireLayoutContext() {
        if (layoutContext == null) {
            throw new IllegalStateException("Tip layout context is required for this content");
        }
        return layoutContext;
    }

    public TipPrepareContext withSpec(TipMeasureSpec spec) {
        TipLayoutContext layout = layoutContext == null ? null : layoutContext.withMaxWidth(spec.fillWidthLimit());
        return new TipPrepareContext(layout, spec);
    }

    public PreparedLayout prepareRoot(TipContent content) {
        PreparedLayout layout = content.prepare(this);
        return layout.allocateWidth(measureSpec.fillWidthLimit());
    }
}
