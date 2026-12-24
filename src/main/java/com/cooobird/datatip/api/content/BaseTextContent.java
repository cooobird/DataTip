package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.expression.ExpressionParser;
import com.cooobird.datatip.api.node.BindingValues;
import com.cooobird.datatip.api.util.ColorParser;
import com.cooobird.datatip.api.util.VariableResolver;
import com.cooobird.datatip.event.TipRenderEventHandler;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/// 文本内容基类。
///
/// 包含 TextContent 和 TypewriterContent 的公共样式属性和方法。
///
/// @author cooobird
/// @since 1.2.0
public abstract class BaseTextContent implements TipContent {
    /// 多语言样式记录。
    public record LangStyle(
        String text,
        int color,
        boolean bold,
        boolean italic,
        boolean underlined,
        boolean strikethrough,
        TextAlign align,
        boolean shift
    ) {
        public LangStyle(
            String text,
            int color,
            boolean bold,
            boolean italic,
            boolean underlined,
            boolean strikethrough,
            TextAlign align,
            boolean shift
        ) {
            this.text = text != null ? text : "";
            this.color = color;
            this.bold = bold;
            this.italic = italic;
            this.underlined = underlined;
            this.strikethrough = strikethrough;
            this.align = align != null ? align : TextAlign.LEFT;
            this.shift = shift;
        }

        public LangStyle(String text, int color, boolean bold, boolean italic, boolean underlined, boolean strikethrough) {
            this(text, color, bold, italic, underlined, strikethrough, TextAlign.LEFT, false);
        }
    }

    /// 文本对齐方式。
    public enum TextAlign {
        LEFT,
        CENTER,
        RIGHT
    }

    private final TextAppearance appearance;

    protected BaseTextContent(TextAppearance appearance) {
        this.appearance = appearance;
    }

    public TextAppearance appearance() {
        return appearance;
    }

    public @Nullable Identifier font() {
        return appearance.font();
    }

    public int color() {
        return appearance.color();
    }

    public @Nullable String colorExpression() {
        return appearance.colorExpression();
    }

    public boolean shadow() {
        return appearance.shadow();
    }

    public TextAlign align() {
        return appearance.align();
    }

    public int lineHeight() {
        return appearance.lineHeight();
    }

    public boolean bold() {
        return appearance.bold();
    }

    public boolean italic() {
        return appearance.italic();
    }

    public boolean underlined() {
        return appearance.underlined();
    }

    public boolean strikethrough() {
        return appearance.strikethrough();
    }

    public boolean shift() {
        return appearance.shift();
    }

    /// 解析颜色，支持变量和简单表达式。
    protected TextAppearance boundAppearance(BindingValues values, @Nullable LangStyle local) {
        return new TextAppearance(font(),
            values.color("color", local == null ? resolveColor(values.stack()) : local.color()), null,
            values.flag("shadow", shadow()), align(), values.pixels("lineHeight", lineHeight(), 1),
            values.flag("bold", local == null ? bold() : local.bold()),
            values.flag("italic", local == null ? italic() : local.italic()),
            values.flag("underlined", local == null ? underlined() : local.underlined()),
            values.flag("strikethrough", local == null ? strikethrough() : local.strikethrough()), shift());
    }

    protected int resolveColor(ItemStack stack) {
        if (colorExpression() == null || colorExpression().isEmpty()) return color();

        String resolved = stack != null && !stack.isEmpty()
            ? VariableResolver.resolve(colorExpression(), stack)
            : colorExpression();
        if (resolved == null || resolved.isEmpty()) return color();

        if (resolved.contains("?") || resolved.contains(">") || resolved.contains("<")) {
            Object result = ExpressionParser.evaluate(resolved, Map.of());
            if (result instanceof String value) return ColorParser.parse(value, color());
        }
        return ColorParser.parse(resolved, color());
    }

    /// 构建当前文本样式。
    protected Style buildStyle() {
        return buildStyle(color());
    }

    /// 构建指定颜色的文本样式。
    protected Style buildStyle(int customColor) {
        Style style = Style.EMPTY.withColor(customColor);
        if (font() != null) style = style.withFont(new FontDescription.Resource(font()));
        if (bold()) style = style.withBold(true);
        if (italic()) style = style.withItalic(true);
        if (underlined()) style = style.withUnderlined(true);
        if (strikethrough()) style = style.withStrikethrough(true);
        return style;
    }

    /// 检查 Shift 键是否按下。
    protected static boolean isShowTipDown() {
        return TipRenderEventHandler.isShowTipDown();
    }

    /// 是否因为 Shift 折叠而显示为提示行。
    @Override
    public boolean isShiftCollapsed() {
        return shift() && !isShowTipDown();
    }
}
