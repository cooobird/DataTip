package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.internal.layout.ContainerLayout;
import com.cooobird.datatip.internal.layout.LayoutTreePreparer;

import java.util.List;

/// 框架先测量可见子节点，再调用 arrange。坐标相对于容器左上角，包含内边距。
public interface LayoutContainer extends CompositeContent {
    default int padding() {
        return 0;
    }

    /// context 已扣除左右内边距，padding 是本次布局实际允许的单侧内边距。
    /// children 为本次布局独享的可修改列表，sourceIndex 保留原始子节点序号。
    PreparedLayout arrange(TipPrepareContext context, int padding, List<ChildLayout> children);

    @Override
    default PreparedLayout prepare(TipPrepareContext context) {
        return LayoutTreePreparer.prepare(this, context);
    }

    record ChildLayout(TipContent content, PreparedLayout layout, int sourceIndex) {
        public long flowWidth() {
            return layout.flowBounds().width();
        }

        public long flowHeight() {
            return layout.flowBounds().height();
        }

        public ChildLayout allocateWidth(long width) {
            return new ChildLayout(content, layout.allocateWidth(width), sourceIndex);
        }

        public PlacedChild at(long x, long y) {
            return new PlacedChild(this, x, y);
        }
    }

    record PlacedChild(ChildLayout child, long x, long y) {
    }

    /// 按逻辑占位框放置子节点，保留越界视觉区域和各子树的局部图层。
    static PreparedLayout compose(long width, long height, List<PlacedChild> children) {
        return ContainerLayout.compose(width, height, children);
    }
}
