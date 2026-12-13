package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.api.node.BindableContent;
import com.cooobird.datatip.api.node.BindingValues;
import com.cooobird.datatip.api.session.TooltipInvalidation;
import com.cooobird.datatip.api.session.TooltipSession;
import com.cooobird.datatip.api.session.TooltipSessionContext;
import com.cooobird.datatip.internal.layout.ContentBounds;
import com.cooobird.datatip.internal.text.FormattedTextLineBreaks;
import com.cooobird.datatip.internal.text.LanguageTextSelector;
import com.cooobird.datatip.internal.typewriter.PreparedTypewriterLayout;
import com.cooobird.datatip.internal.typewriter.TypewriterState;
import com.cooobird.datatip.internal.typewriter.TypewriterTextSource;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/// 打字机效果内容。
/// 逐字显示文本，支持与 TextContent 相同的样式和多语言。
///
/// @author cooobird
/// @see BaseTextContent 基类
/// @since 1.2.0
public class TypewriterContent extends BaseTextContent implements BindableContent {
    private static final Set<String> BINDINGS = Set.of("color", "lineHeight", "bold", "italic", "underlined",
        "strikethrough", "shadow");
    private final List<String> lines;
    @Nullable
    private final Map<String, List<String>> langLines;
    @Nullable
    private final Map<String, List<LangStyle>> langStyledLines;
    private final int charsPerSecond;
    private final int pauseSeconds;
    private final boolean loop;
    private final TypewriterState fallbackState;

    public TypewriterContent(@Nullable List<String> lines, @Nullable Map<String, List<String>> langLines,
                             @Nullable Map<String, List<LangStyle>> langStyledLines, int charsPerSecond,
                             int pauseSeconds, boolean loop, TextAppearance appearance) {
        super(appearance);
        this.lines = copyLines(lines);
        this.langLines = copyTextLineMap(langLines);
        this.langStyledLines = copyStyledLineMap(langStyledLines);
        this.charsPerSecond = ContentBounds.dimension(charsPerSecond);
        this.pauseSeconds = ContentBounds.spacing(pauseSeconds);
        this.loop = loop;
        this.fallbackState = new TypewriterState();
    }

    private TypewriterContent(TypewriterContent source, BindingValues values) {
        super(source.boundAppearance(values, null));
        lines = source.lines;
        langLines = source.langLines;
        charsPerSecond = source.charsPerSecond;
        pauseSeconds = source.pauseSeconds;
        loop = source.loop;
        fallbackState = source.fallbackState;
        String language = LanguageTextSelector.currentLanguage();
        var styles = source.langStyledLines == null ? null : source.langStyledLines.get(language);
        if (styles == null) {
            langStyledLines = source.langStyledLines;
        } else {
            langStyledLines = Map.of(language, styles.stream().map(line -> {
                TextAppearance style = source.boundAppearance(values, line);
                return new LangStyle(line.text(), style.color(), style.bold(), style.italic(), style.underlined(),
                    style.strikethrough(), line.align(), line.shift());
            }).toList());
        }
    }

    @Override
    public Set<String> bindingKeys() {
        return BINDINGS;
    }

    @Override
    public TypewriterContent bind(BindingValues values) {
        return new TypewriterContent(this, values);
    }

    public static TypewriterContent of(String... lines) {
        return new TypewriterContent(List.of(lines), null, null, 2, 1, false, TextAppearance.defaults());
    }

    public static TypewriterContent of(int color, String... lines) {
        return new TypewriterContent(List.of(lines), null, null, 2, 1, false, TextAppearance.of(color, TextAlign.LEFT));
    }

    public List<String> getLines() {
        return List.copyOf(lines);
    }

    public int getCharsPerSecond() {
        return charsPerSecond;
    }

    public int getPauseSeconds() {
        return pauseSeconds;
    }

    @Nullable
    public Map<String, List<String>> getLangLines() {
        return langLines;
    }

    @Nullable
    public Map<String, List<LangStyle>> getLangStyledLines() {
        return langStyledLines;
    }

    public boolean isLoop() {
        return loop;
    }

    @Override
    public boolean hasContent() {
        return !TypewriterTextSource.currentLines(this).isEmpty();
    }

    @Override
    public boolean isAnimated() {
        return true;
    }

    @Override
    public void tick(int tickPc) {
        state().tick(this, tickPc, isShowTipDown());
    }

    public void reset() {
        state().reset();
    }

    @Nullable
    private static Map<String, List<String>> copyTextLineMap(@Nullable Map<String, List<String>> source) {
        if (source == null) return null;
        Map<String, List<String>> copy = new HashMap<>();
        source.forEach((language, values) -> {
            if (language == null || values == null) return;
            copy.put(language, copyLines(values));
        });
        return Map.copyOf(copy);
    }

    @Nullable
    private static Map<String, List<LangStyle>> copyStyledLineMap(@Nullable Map<String, List<LangStyle>> source) {
        if (source == null) return null;
        Map<String, List<LangStyle>> copy = new HashMap<>();
        source.forEach((language, values) -> {
            if (language == null || values == null) return;
            ArrayList<LangStyle> lines = new ArrayList<>();
            for (LangStyle value : values) {
                if (value == null) continue;
                for (String line : splitLines(value.text())) {
                    lines.add(new LangStyle(
                        line,
                        value.color(),
                        value.bold(),
                        value.italic(),
                        value.underlined(),
                        value.strikethrough(),
                        value.align(),
                        value.shift()
                    ));
                }
            }
            copy.put(language, List.copyOf(lines));
        });
        return Map.copyOf(copy);
    }

    private static List<String> copyLines(@Nullable List<String> source) {
        if (source == null) return List.of();
        List<String> copy = new ArrayList<>();
        for (String value : source) {
            if (value != null) copy.addAll(splitLines(value));
        }
        return List.copyOf(copy);
    }

    private static List<String> splitLines(String value) {
        return List.of(FormattedTextLineBreaks.decode(value).split("\n", -1));
    }

    @Override
    public PreparedLayout prepare(TipPrepareContext context) {
        int color = resolveColor(context.requireLayoutContext().itemStack());
        return PreparedTypewriterLayout.prepare(this, context, state(), color, buildStyle(color));
    }

    private TypewriterState state() {
        TooltipSession session = TooltipSessionContext.current();
        if (session == null) return fallbackState;
        TypewriterState state = session.cached(TooltipInvalidation.ANIMATION, fallbackState, TypewriterState.class);
        if (state != null) return state;
        TypewriterState created = new TypewriterState();
        session.cache(TooltipInvalidation.ANIMATION, fallbackState, created);
        return created;
    }
}
