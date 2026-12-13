package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.content.VBoxContent.HorizontalAlign;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.api.node.BindableContent;
import com.cooobird.datatip.api.node.BindingValues;
import net.minecraft.util.Mth;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/// 标签是独立子节点。主体和标签共用组合的面板、变换及可见性。
public record LabeledContent(BindableContent body, TipContent label, boolean showLabel, HorizontalAlign align)
    implements LayoutContainer, BindableContent {
    public LabeledContent {
        if (!(body instanceof ItemContent || body instanceof ProgressContent || body instanceof BlockContent
            || body instanceof EntityContent || body instanceof AtlasContent || body instanceof ImageContent)) {
            throw new IllegalArgumentException("Unsupported label host: " + body.getClass().getSimpleName());
        }
        if (label instanceof AutoLabel auto && auto.body() != body) {
            throw new IllegalArgumentException("Automatic label must belong to its host");
        }
    }

    public static LabeledContent automatic(BindableContent body, int color, boolean visible, HorizontalAlign align) {
        return new LabeledContent(body, new AutoLabel(body, color), visible, align);
    }

    @Override
    public Set<String> bindingKeys() {
        var keys = new HashSet<>(body.bindingKeys());
        keys.add("showLabel");
        if (label instanceof AutoLabel) keys.add("labelColor");
        return Set.copyOf(keys);
    }

    @Override
    public TipContent bind(BindingValues values) {
        TipContent resolved = body.bind(values);
        if (!values.flag("showLabel", showLabel)) return resolved;
        TipContent child = label instanceof AutoLabel auto
            ? new AutoLabel(resolved, values.color("labelColor", auto.color())) : label;
        return layout(List.of(resolved, child));
    }

    @Override
    public List<TipContent> children() {
        return showLabel ? List.of(body, label) : List.of(body);
    }

    @Override
    public PreparedLayout arrange(TipPrepareContext context, int padding, List<ChildLayout> children) {
        return layout(children()).arrange(context, padding, children);
    }

    private LayoutContainer layout(List<TipContent> items) {
        return body instanceof ProgressContent
            ? new VBoxContent(items, 2, 0, align)
            : new HBoxContent(items, 4, 0, HBoxContent.VerticalAlign.CENTER);
    }

    /// 从布局已绑定的主体读取数值，避免再次计算进度表达式。
    public record AutoLabel(TipContent body, int color) implements TipContent {
        public AutoLabel {
            if (!(body instanceof ItemContent || body instanceof ProgressContent)) {
                throw new IllegalArgumentException("Automatic labels require an item or progress bar");
            }
        }

        @Override
        public PreparedLayout prepare(TipPrepareContext context) {
            if (body instanceof ItemContent item) {
                var appearance = TextAppearance.of(color, BaseTextContent.TextAlign.LEFT);
                return new TextContent(null, item.stack().getHoverName(), null, null, null, appearance, 0).prepare(context);
            }
            float progress = ((ProgressContent) body).progress();
            return TextContent.of((int) (Mth.clamp(progress, 0, 1) * 100) + "%", color).prepare(context);
        }
    }
}
