package com.cooobird.datatip.api.layout;

/// 将作者偏好宽度与物理视口边界分开的测量约束。
///
/// @param softMaxWidth  作者建议的换行宽度，0 表示没有建议
/// @param hardMaxWidth  物理可分配宽度
/// @param hardMaxHeight 物理可分配高度
public record TipMeasureSpec(long softMaxWidth, long hardMaxWidth, long hardMaxHeight) {
    public TipMeasureSpec {
        if (softMaxWidth < 0) {
            throw new IllegalArgumentException("Soft maximum width must not be negative");
        }
        if (hardMaxWidth <= 0 || hardMaxHeight <= 0) {
            throw new IllegalArgumentException("Hard viewport dimensions must be positive");
        }
    }

    /// 只有物理边界是强制上限，建议宽度用于换行和填充。
    public int preferredWidthLimit() {
        long limit = softMaxWidth > 0 ? Math.min(softMaxWidth, hardMaxWidth) : hardMaxWidth;
        return TipMath.clamp(limit, 1, Integer.MAX_VALUE);
    }

    /// 无界测量只取固有尺寸，不能把哨兵值作为填充像素数。
    public int fillWidthLimit() {
        int limit = preferredWidthLimit();
        return limit == Integer.MAX_VALUE ? 0 : limit;
    }

    public TipMeasureSpec insetHorizontally(long inset) {
        long hard = hardMaxWidth >= Integer.MAX_VALUE ? hardMaxWidth : Math.max(1, hardMaxWidth - inset);
        long soft = softMaxWidth == 0 ? 0 : Math.max(1, softMaxWidth - inset);
        return new TipMeasureSpec(soft, hard, hardMaxHeight);
    }
}
