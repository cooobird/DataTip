package com.cooobird.datatip.internal.render;

import com.cooobird.datatip.api.TipRenderContext;
import com.cooobird.datatip.api.layout.TipRect;
import com.cooobird.datatip.api.render.*;

/// 每次执行绘制计划时记录宿主坐标系，子视口只在进入裁剪栈时转换到屏幕坐标。
final class PreparedCommandRenderer implements RenderCommandVisitor {
    private final TipRenderContext context;
    private final TipRect viewport;
    private final LayoutDebug debug;
    private final RenderTransform parent;
    private RenderPhase previous;

    PreparedCommandRenderer(TipRenderContext context, TipRect viewport) {
        this.context = context;
        this.viewport = viewport;
        // 宿主界面和嵌套视口的变换都已累积到当前 GUI 矩阵。
        var pose = context.pose();
        parent = new RenderTransform(pose.m00(), pose.m10(), pose.m20(), pose.m01(), pose.m11(), pose.m21());
        debug = LayoutDebug.current();
        if (debug != null) debug.viewport(screenBounds(viewport));
    }

    void pushScissor(TipRect bounds) {
        if (parent.isIdentity()) {
            enableScissor(bounds);
            return;
        }
        TipRect screen = screenBounds(bounds);
        // 旋转后的裁剪框已经是屏幕坐标，避免原版二次变换对角点。
        var pose = context.graphics().pose();
        pose.pushMatrix();
        try {
            pose.identity();
            enableScissor(screen);
        } finally {
            pose.popMatrix();
        }
    }

    private void enableScissor(TipRect screen) {
        context.graphics().enableScissor(dimension(screen.x()), dimension(screen.y()),
            dimension(screen.right()), dimension(screen.bottom()));
    }

    void popScissor() {
        context.graphics().disableScissor();
    }

    private TipRect screenBounds(TipRect bounds) {
        return parent.isIdentity() ? bounds : parent.transformBounds(bounds);
    }

    @Override
    public void visitLayer(RenderCommandGroup group, RenderTransform transform, TipRect clip) {
        if (debug != null) {
            debug.layer(group, screenBounds(transform.transformBounds(group.allocation())), screenBounds(clip));
        }
    }

    @Override
    public void visit(RenderCommand command, RenderTransform transform, TipRect bounds, float alpha, TipRect clip) {
        if (debug != null) debug.command(command, screenBounds(bounds), screenBounds(clip));
        boolean model = command.phase() == RenderPhase.ISOLATED_MODEL;
        boolean narrowed = !clip.equals(viewport);
        if (narrowed) pushScissor(clip);
        if (model || previous != null && previous != command.phase()) context.graphics().nextStratum();
        try {
            if (transform.isTranslationOnly() && transform.m02() == Math.rint(transform.m02())
                && transform.m12() == Math.rint(transform.m12())) {
                draw(command.payload(), bounds, clip, RenderTransform.IDENTITY, alpha);
            } else {
                drawTransformed(command, transform, clip, alpha);
            }
        } finally {
            previous = command.phase();
            if (narrowed) popScissor();
        }
    }

    private void drawTransformed(RenderCommand command, RenderTransform transform, TipRect clip, float alpha) {
        var pose = context.graphics().pose();
        pose.pushMatrix();
        try {
            pose.mul(transform.matrix());
            draw(command.payload(), command.bounds(), clip, transform, alpha);
        } finally {
            pose.popMatrix();
        }
    }

    private void draw(RenderPayload payload, TipRect bounds, TipRect clip, RenderTransform transform, float alpha) {
        TipRect localViewport = transform == RenderTransform.IDENTITY ? clip : bounds;
        int x = dimension(bounds.x());
        int y = dimension(bounds.y());
        switch (payload) {
            case TextCommandPayload text -> text.draw().render(context.graphics(), context.font(), x, y, alpha);
            case ModelCommandPayload model -> drawImage(model.draw(), x, y, localViewport, alpha);
            case Visual2DCommandPayload visual -> drawImage(visual.draw(), x, y, localViewport, alpha);
            case OverlayCommandPayload overlay -> drawImage(overlay.draw(), x, y, localViewport, alpha);
        }
    }

    private void drawImage(PreparedImageDraw draw, int x, int y, TipRect localViewport, float alpha) {
        if (!(draw instanceof PreparedViewportDraw nested)) {
            draw.render(context, x, y, alpha);
            return;
        }
        nested.render(context, x, y, alpha, dimension(localViewport.x()), dimension(localViewport.y()),
            dimension(localViewport.width()), dimension(localViewport.height()));
    }

    private static int dimension(long value) {
        return Math.clamp(value, Integer.MIN_VALUE, Integer.MAX_VALUE);
    }
}
