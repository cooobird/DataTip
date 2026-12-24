package com.cooobird.datatip.internal.typewriter;

import com.cooobird.datatip.api.content.TypewriterContent;

import java.util.List;

/// 打字机动画状态。
public final class TypewriterState {
    private List<String> lines = List.of();
    private int currentLine;
    private int currentChar;
    private int tickCount;
    private int pauseCounter;
    private double charAccumulator;
    private boolean completed;
    private boolean wasShiftDown;
    private int lastGameTick = Integer.MIN_VALUE;

    // 与排版共享变量替换后的文本，字符推进和可见行使用同一份数据。
    void setLines(List<String> lines) {
        // 行数变化会使旧行索引失效，普通变量更新则保留打字进度。
        if (lines.size() != this.lines.size()) reset();
        this.lines = lines;
    }

    public void tick(TypewriterContent content, int tickPc, boolean shiftDown) {
        if (content.shift()) {
            if (shiftDown && !wasShiftDown && content.isLoop()) reset();
            wasShiftDown = shiftDown;
            if (!shiftDown) return;
        }
        if (tickPc == lastGameTick || lines.isEmpty()) return;
        boolean resumed = lastGameTick != Integer.MIN_VALUE && tickPc - lastGameTick > 2;
        if (resumed && completed && content.isLoop()) resetAnimation();
        int elapsed = lastGameTick == Integer.MIN_VALUE || resumed ? 1 : Math.max(1, tickPc - lastGameTick);
        lastGameTick = tickPc;
        if (completed && !content.isLoop()) return;

        tickCount += elapsed;
        if (pauseCounter > 0) {
            int paused = Math.min(pauseCounter, elapsed);
            pauseCounter -= paused;
            elapsed -= paused;
            if (pauseCounter > 0) return;
        }
        if (completed) resetAnimation();
        charAccumulator += (double) content.getCharsPerSecond() * elapsed / 20.0;
        int remaining = (int) charAccumulator;
        charAccumulator -= remaining;
        while (remaining-- > 0 && !completed && pauseCounter == 0) {
            advance(content.getPauseSeconds());
        }
    }

    public void reset() {
        resetAnimation();
        lastGameTick = Integer.MIN_VALUE;
    }

    private void resetAnimation() {
        currentLine = 0;
        currentChar = 0;
        tickCount = 0;
        pauseCounter = 0;
        charAccumulator = 0;
        completed = false;
    }

    public int currentLine() {
        return currentLine;
    }

    // 变量替换后的文本与原文长度可能不同，光标不能截断代理对。
    public int caret(String text) {
        int end = Math.min(currentChar, text.length());
        if (end > 0 && end < text.length() && Character.isSurrogatePair(text.charAt(end - 1), text.charAt(end))) {
            return end - 1;
        }
        return end;
    }

    public int tickCount() {
        return tickCount;
    }

    public boolean completed() {
        return completed;
    }

    private void advance(int pauseSeconds) {
        String line = lines.get(currentLine);
        if (currentChar < line.length()) {
            currentChar = line.offsetByCodePoints(caret(line), 1);
            if (currentChar < line.length()) return;
        }
        currentLine++;
        currentChar = 0;
        completed = currentLine == lines.size();
        // 最后一行也保留完整停顿，下一轮从首行开始。
        pauseCounter = Math.clamp(pauseSeconds * 20L, 0, Integer.MAX_VALUE);
    }
}
