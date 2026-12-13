package com.cooobird.datatip.internal.chart;

import com.cooobird.datatip.api.TipRenderContext;
import com.cooobird.datatip.internal.chart.PreparedChartGeometry.Fill;
import com.cooobird.datatip.internal.chart.PreparedChartGeometry.Slice;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/// 按可见行生成饼图色段，同一布局内滚动时复用。
final class PieRaster {
    private final int width;
    private final int height;
    private final int centerX;
    private final int centerY;
    private final int radius;
    private final List<SliceBoundary> boundaries;
    private final Map<Integer, List<Fill>> rows = new HashMap<>();

    PieRaster(int width, int height, List<Slice> slices) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
        this.centerX = this.width / 2;
        this.centerY = this.height / 2;
        this.radius = Math.min(this.width, this.height) / 2 - 4;
        this.boundaries = boundaries(slices);
    }

    void render(
        TipRenderContext context,
        int x,
        int y,
        float alpha,
        int viewportX,
        int viewportY,
        int viewportWidth,
        int viewportHeight
    ) {
        if (radius <= 0 || boundaries.isEmpty()) return;
        long firstValue = Math.max(0, (long) viewportY - y);
        long lastValue = Math.min(height, (long) viewportY + viewportHeight - y);
        if (lastValue <= firstValue) return;
        int first = Math.max(centerY - radius, (int) firstValue);
        int last = Math.min(centerY + radius + 1, (int) lastValue);
        for (int row = first; row < last; row++) {
            List<Fill> spans = rows.computeIfAbsent(row, this::prepareRow);
            for (Fill fill : spans) {
                fill.render(
                    context,
                    x,
                    y,
                    alpha,
                    viewportX,
                    viewportY,
                    viewportWidth,
                    viewportHeight
                );
            }
        }
    }

    int primitiveCount() {
        int count = 0;
        int first = Math.max(0, centerY - radius);
        int last = Math.min(height, centerY + radius + 1);
        for (int row = first; row < last; row++) {
            List<Fill> spans = rows.computeIfAbsent(row, this::prepareRow);
            count += spans.size();
        }
        return count;
    }

    private List<Fill> prepareRow(int row) {
        int dy = row - centerY;
        long remaining = (long) radius * radius - (long) dy * dy;
        if (remaining < 0) return List.of();
        int extent = (int) Math.floor(Math.sqrt(remaining));
        int start = Math.max(0, centerX - extent);
        int end = Math.min(width - 1, centerX + extent);
        ArrayList<Fill> spans = new ArrayList<>();
        int spanStart = start;
        int currentColor = colorAt(start - centerX, dy);
        for (int column = start + 1; column <= end; column++) {
            int color = colorAt(column - centerX, dy);
            if (color == currentColor) continue;
            spans.add(new Fill(spanStart, row, column - spanStart, 1, currentColor));
            spanStart = column;
            currentColor = color;
        }
        spans.add(new Fill(spanStart, row, end - spanStart + 1L, 1, currentColor));
        return List.copyOf(spans);
    }

    private int colorAt(int dx, int dy) {
        double angle = Math.toDegrees(Math.atan2(dy, dx)) + 90.0;
        if (angle < 0) angle += 360.0;
        int low = 0;
        int high = boundaries.size() - 1;
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (angle < boundaries.get(middle).endAngle()) {
                high = middle;
            } else {
                low = middle + 1;
            }
        }
        return boundaries.get(low).color();
    }

    private static List<SliceBoundary> boundaries(List<Slice> slices) {
        double total = 0;
        for (Slice slice : slices) total += Math.abs(slice.value());
        if (!Double.isFinite(total) || total == 0) return List.of();
        ArrayList<SliceBoundary> result = new ArrayList<>(slices.size());
        double end = 0;
        for (Slice slice : slices) {
            double value = Math.abs(slice.value());
            if (value == 0) continue;
            end += value / total * 360.0;
            result.add(new SliceBoundary(end, slice.color()));
        }
        return List.copyOf(result);
    }

    private record SliceBoundary(double endAngle, int color) {
    }
}
