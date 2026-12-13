package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.TipRenderContext;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.api.node.BindableContent;
import com.cooobird.datatip.api.node.BindingValues;
import com.cooobird.datatip.internal.layout.PreparedTextLayout;
import com.cooobird.datatip.internal.text.CyclingTextColor;
import com.cooobird.datatip.internal.text.FormattedTextStyles;
import net.minecraft.network.chat.FormattedText;

import java.util.List;
import java.util.Set;

/// 按调色板让整段文本随时间循环变色。
public final class CyclingTextContent implements BindableContent {
    private static final Set<String> BINDINGS = Set.of("maxWidth", "lineHeight", "bold", "italic",
        "underlined", "strikethrough", "shadow", "cycleSeconds", "phase");

    public enum Transition {
        SMOOTH,
        STEP
    }

    private final TextContent text;
    private final List<Integer> colors;
    private final double cycleSeconds;
    private final Transition transition;
    private final double phase;

    public CyclingTextContent(
        TextContent text,
        List<Integer> colors,
        double cycleSeconds,
        Transition transition,
        double phase
    ) {
        this.text = text;
        this.colors = List.copyOf(colors);
        if (this.colors.isEmpty()) {
            throw new IllegalArgumentException("Cycling text requires at least one color");
        }
        if (!Double.isFinite(cycleSeconds) || cycleSeconds <= 0.0) {
            throw new IllegalArgumentException("cycleSeconds must be a positive finite number");
        }
        if (!Double.isFinite(phase)) {
            throw new IllegalArgumentException("phase must be a finite number");
        }
        this.cycleSeconds = cycleSeconds;
        this.transition = transition;
        this.phase = phase;
    }

    public TextContent textContent() {
        return text;
    }

    public List<Integer> colors() {
        return colors;
    }

    public double cycleSeconds() {
        return cycleSeconds;
    }

    public Transition transition() {
        return transition;
    }

    public double phase() {
        return phase;
    }

    @Override
    public boolean hasContent() {
        return text.hasContent();
    }

    @Override
    public boolean isAnimated() {
        return true;
    }

    @Override
    public Set<String> bindingKeys() {
        return BINDINGS;
    }

    @Override
    public CyclingTextContent bind(BindingValues values) {
        double seconds = values.number("cycleSeconds", cycleSeconds);
        return new CyclingTextContent(text.bind(values), colors, seconds > 0 ? seconds : cycleSeconds,
            transition, values.number("phase", phase));
    }

    @Override
    public PreparedLayout prepare(TipPrepareContext context) {
        var stack = context.requireLayoutContext().itemStack();
        FormattedText formatted = FormattedTextStyles.withoutColor(text.formattedText(stack));
        return PreparedTextLayout.prepareDynamic(text, context, formatted, this::color);
    }

    private int color(TipRenderContext context) {
        double seconds = (context.tickCount() + context.partialTick()) / 20.0;
        double progress = phase + seconds / cycleSeconds;
        return CyclingTextColor.at(colors, progress, transition == Transition.SMOOTH);
    }
}
