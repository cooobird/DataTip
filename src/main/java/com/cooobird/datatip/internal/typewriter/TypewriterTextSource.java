package com.cooobird.datatip.internal.typewriter;

import com.cooobird.datatip.api.content.BaseTextContent;
import com.cooobird.datatip.api.content.TypewriterContent;
import com.cooobird.datatip.internal.text.LanguageTextSelector;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/// 打字机当前语言文本选择。
public final class TypewriterTextSource {
    private TypewriterTextSource() {
    }

    public static List<String> currentLines(TypewriterContent content) {
        if (content.getLangStyledLines() != null && !content.getLangStyledLines().isEmpty()) {
            return styledTextLines(content);
        }
        if (content.getLangLines() != null && !content.getLangLines().isEmpty()) {
            List<String> langLinesList = LanguageTextSelector.selectCurrent(content.getLangLines());
            return langLinesList != null ? langLinesList : List.of();
        }
        return content.getLines();
    }

    @Nullable
    public static BaseTextContent.LangStyle currentLineStyle(TypewriterContent content, int lineIndex) {
        if (content.getLangStyledLines() == null || content.getLangStyledLines().isEmpty()) {
            return null;
        }

        List<BaseTextContent.LangStyle> styledLines =
            LanguageTextSelector.selectCurrent(content.getLangStyledLines());
        if (styledLines != null && lineIndex >= 0 && lineIndex < styledLines.size()) {
            return styledLines.get(lineIndex);
        }
        return null;
    }

    private static List<String> styledTextLines(TypewriterContent content) {
        List<BaseTextContent.LangStyle> styledLines =
            LanguageTextSelector.selectCurrent(content.getLangStyledLines());
        if (styledLines == null) return List.of();

        List<String> result = new ArrayList<>();
        for (BaseTextContent.LangStyle line : styledLines) {
            result.add(line.text());
        }
        return result;
    }
}
