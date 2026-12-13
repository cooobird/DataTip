package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.api.node.BindableContent;
import com.cooobird.datatip.api.node.BindingValues;
import com.cooobird.datatip.internal.layout.ContentBounds;
import com.cooobird.datatip.internal.layout.PreparedTextLayout;
import com.cooobird.datatip.internal.text.LanguageTextSelector;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/// 文本内容类。
///
/// 这是 DataTip 中最基础也是最常用的内容类型，用于在 tooltip 中显示文本。
/// 支持多种文本来源和丰富的样式控制。
///
/// 继承自 BaseTextContent
///
/// 通用样式属性（color、font、bold、italic、underlined、strikethrough、align、shadow、lineHeight、shift）
/// 和方法（resolveColor、buildStyle）由基类提供。
///
/// @author cooobird
/// @see BaseTextContent 基类
/// @since 1.2.0
public class TextContent extends BaseTextContent implements BindableContent {
    private static final Set<String> BINDINGS = Set.of("color", "maxWidth", "lineHeight", "bold", "italic", "underlined", "strikethrough", "shadow");

    private final @Nullable String text;
    private final @Nullable Component component;
    private final @Nullable FormattedText formattedText;
    private final @Nullable Map<String, String> langText;
    private final @Nullable Map<String, LangStyle> langStyledText;
    private final int maxWidth;

    /// 构造函数
    public TextContent(@Nullable String text, @Nullable Component component, @Nullable FormattedText formattedText,
                       @Nullable Map<String, String> langText, @Nullable Map<String, LangStyle> langStyledText,
                       TextAppearance appearance, int maxWidth) {
        super(appearance);
        this.text = text;
        this.component = component;
        this.formattedText = formattedText;
        this.langText = copyNonNullMap(langText);
        this.langStyledText = copyNonNullMap(langStyledText);
        this.maxWidth = ContentBounds.spacing(maxWidth);
    }

    public @Nullable String text() {
        return text;
    }

    public @Nullable Component component() {
        return component;
    }

    public @Nullable FormattedText formattedText() {
        return formattedText;
    }

    public @Nullable Map<String, String> langText() {
        return langText;
    }

    public @Nullable Map<String, LangStyle> langStyledText() {
        return langStyledText;
    }

    public int maxWidth() {
        return maxWidth;
    }

    @Nullable
    private static <T> Map<String, T> copyNonNullMap(@Nullable Map<String, T> source) {
        if (source == null) return null;
        Map<String, T> copy = new LinkedHashMap<>();
        source.forEach((language, value) -> {
            if (language != null && value != null) copy.put(language, value);
        });
        return Map.copyOf(copy);
    }

    public static TextContent of(String text) {
        return of(text, TextAppearance.defaults());
    }

    public static TextContent of(String text, int color) {
        return of(text, TextAppearance.of(color, TextAlign.LEFT));
    }

    public static TextContent of(String text, TextAppearance appearance) {
        return new TextContent(text, null, null, null, null, appearance, 0);
    }

    public static TextContent centered(String text) {
        return centered(text, TextContentDefaults.color());
    }

    public static TextContent centered(String text, int color) {
        return of(text, TextAppearance.of(color, TextAlign.CENTER));
    }

    public static TextContent rightAligned(String text) {
        return rightAligned(text, TextContentDefaults.color());
    }

    public static TextContent rightAligned(String text, int color) {
        return of(text, TextAppearance.of(color, TextAlign.RIGHT));
    }

    public static TextContent of(Component component) {
        return new TextContent(null, component, null, null, null, TextAppearance.defaults(), 0);
    }

    public static TextContent ofLang(Map<String, String> languages) {
        return ofLang(languages, TextAppearance.defaults());
    }

    public static TextContent ofLang(Map<String, String> languages, int color) {
        return ofLang(languages, TextAppearance.of(color, TextAlign.LEFT));
    }

    public static TextContent ofLang(Map<String, String> languages, TextAppearance appearance) {
        return new TextContent(null, null, null, languages, null, appearance, 0);
    }

    public static TextContent ofLangStyled(Map<String, LangStyle> languages) {
        return new TextContent(null, null, null, null, languages, TextAppearance.defaults(), 0);
    }

    public static TextContent wrapped(String text, int maxWidth) {
        return new TextContent(text, null, null, null, null, TextAppearance.defaults(), maxWidth);
    }

    public static TextContent of(FormattedText formattedText, int maxWidth) {
        return new TextContent(null, null, formattedText, null, null, TextAppearance.defaults(), maxWidth);
    }

    public static TextContent styled(String text, Style style) {
        return of(Component.literal(text).withStyle(style));
    }

    FormattedText formattedText(@Nullable ItemStack stack) {
        return TextFormattedTextResolver.resolve(this, stack);
    }

    @Override
    public boolean hasContent() {
        return formattedText(null) != FormattedText.EMPTY;
    }

    @Override
    public PreparedLayout prepare(TipPrepareContext context) {
        var stack = context.requireLayoutContext().itemStack();
        return PreparedTextLayout.prepare(this, context, formattedText(stack), resolveColor(stack));
    }

    @Override
    public Set<String> bindingKeys() {
        return BINDINGS;
    }

    @Override
    public TextContent bind(BindingValues values) {
        LangStyle local = langStyledText == null ? null : LanguageTextSelector.selectCurrent(langStyledText);
        TextAppearance resolved = boundAppearance(values, local);
        return new TextContent(local == null ? text : local.text(), component, formattedText, langText, null,
            resolved, values.pixels("maxWidth", maxWidth, 0));
    }
}
