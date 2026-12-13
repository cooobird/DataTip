package com.cooobird.datatip.datagen;

import com.cooobird.datatip.api.content.BaseTextContent;
import com.cooobird.datatip.api.content.TypewriterContent;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/// TypewriterContent 的可复用选项；未设置的属性保留来源值，apply 创建新内容。
public final class TypewriterOptions extends TextStyleOptions<TypewriterOptions> {
    public TypewriterOptions clearLangLines() {
        return langLines(null);
    }

    public TypewriterOptions clearLangStyledLines() {
        return langStyledLines(null);
    }

    private List<String> lines;
    private Map<String, List<String>> langLines;
    private boolean langLinesSet;
    private Map<String, List<BaseTextContent.LangStyle>> langStyledLines;
    private boolean langStyledLinesSet;
    private Integer charsPerSecond;
    private Integer pauseSeconds;
    private Boolean loop;

    @Override
    TypewriterOptions self() {
        return this;
    }

    public TypewriterOptions lines(List<String> value) {
        lines = List.copyOf(value);
        return this;
    }

    public TypewriterOptions langLines(Map<String, List<String>> value) {
        langLines = value == null ? null : value.entrySet().stream().collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> List.copyOf(entry.getValue())));
        langLinesSet = true;
        return this;
    }

    public TypewriterOptions langStyledLines(Map<String, List<BaseTextContent.LangStyle>> value) {
        langStyledLines = value == null ? null : value.entrySet().stream().collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> List.copyOf(entry.getValue())));
        langStyledLinesSet = true;
        return this;
    }

    public TypewriterOptions charsPerSecond(int value) {
        charsPerSecond = value;
        return this;
    }

    public TypewriterOptions pauseSeconds(int value) {
        pauseSeconds = value;
        return this;
    }

    public TypewriterOptions loop(boolean value) {
        loop = value;
        return this;
    }

    public TypewriterContent apply(TypewriterContent source) {
        return new TypewriterContent(
            lines != null ? lines : source.getLines(),
            langLinesSet ? langLines : source.getLangLines(),
            langStyledLinesSet ? langStyledLines : source.getLangStyledLines(),
            charsPerSecond != null ? charsPerSecond : source.getCharsPerSecond(),
            pauseSeconds != null ? pauseSeconds : source.getPauseSeconds(),
            loop != null ? loop : source.isLoop(),
            appearance(source.appearance())
        );
    }
}
