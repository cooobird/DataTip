package com.cooobird.datatip.api;

import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.api.node.TipModifiers;

/// 组件在 prepare 中一次性确定布局和绘制命令，父容器负责定位。
@FunctionalInterface
public interface TipContent {
    PreparedLayout prepare(TipPrepareContext context);

    default TipModifiers modifiers() {
        return TipModifiers.DEFAULT;
    }

    default boolean isShiftCollapsed() {
        return false;
    }

    /// 获取当前父级叠放上下文中的绘制顺序。
    ///
    /// 此值只用于稳定的 painter-order，不会写入 GPU 深度缓冲。
    default long offsetZ() {
        return modifiers().offsetZ();
    }

    /// 获取节点自身的水平对齐方式。
    default TipModifiers.SelfAlignment selfAlignX() {
        return modifiers().selfAlignX();
    }

    /// 获取节点自身的垂直对齐方式。
    default TipModifiers.VerticalAlignment selfAlignY() {
        return modifiers().selfAlignY();
    }

    default boolean visible() {
        return modifiers().visible();
    }

    /// 在当前语言环境下是否有可显示的内容。
    ///
    /// 多语言文本若当前语言无对应翻译则返回 false。
    /// 容器在判断折叠合并时应跳过无内容的子元素。
    ///
    /// @return true 表示当前语言有可显示内容
    default boolean hasContent() {
        return true;
    }

    /// 此内容是否需要每帧更新（动画）。
    ///
    /// 返回 true 时，`#tick(int)` 方法会在每 tick 被调用。
    /// 用于实现旋转、闪烁等动画效果。
    ///
    /// @return true 表示需要动画更新，false 表示静态内容
    default boolean isAnimated() {
        return false;
    }

    /// 每 tick 调用一次，用于动画更新。
    /// 仅当 `#isAnimated()` 返回 true 时调用。
    ///
    /// @param tickCount 当前 tick 计数
    default void tick(int tickCount) {
        // 默认空实现
    }
}
