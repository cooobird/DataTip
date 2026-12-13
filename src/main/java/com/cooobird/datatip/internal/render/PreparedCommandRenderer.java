package com.cooobird.datatip.internal.render;

import com.cooobird.datatip.api.TipRenderContext;
import com.cooobird.datatip.api.layout.TipMath;
import com.cooobird.datatip.api.layout.TipRect;
import com.cooobird.datatip.api.render.*;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/// 每次执行绘制计划时记录宿主坐标系，子视口只在进入裁剪栈时转换到屏幕坐标。
final class PreparedCommandRenderer implements RenderCommandVisitor {
    private static final ThreadLocal<RenderTransform> VIEWPORT_TRANSFORM = new ThreadLocal<>();

    private final TipRenderContext context;
    private final Matrix4f hostTooltipPose;
    private final TipRect viewport;
    private final LayoutDebug debug;
    private final RenderTransform parent;
    private RenderPhase previous;

    PreparedCommandRenderer(TipRenderContext context, TipRect viewport) {
        this.context = context;
        this.viewport = viewport;
        parent = VIEWPORT_TRANSFORM.get();
        debug = LayoutDebug.current();
        if (debug != null) debug.viewport(screenBounds(viewport));
        hostTooltipPose = new Matrix4f(context.graphics().pose().last().pose());
    }

    void pushScissor(TipRect bounds) {
        TipRect screen = screenBounds(bounds);
        context.graphics().flush();
        context.graphics().enableScissor(dimension(screen.x()), dimension(screen.y()),
            dimension(screen.right()), dimension(screen.bottom()));
    }

    void popScissor() {
        try {
            context.graphics().flush();
        } finally {
            context.graphics().disableScissor();
        }
    }

    private TipRect screenBounds(TipRect bounds) {
        return parent == null ? bounds : parent.transformBounds(bounds);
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
        // 仅已进入视口的命令参与批次切换，裁剪切换和模型恢复已负责刷新缓冲。
        if (narrowed) pushScissor(clip);
        else if (model || previous != null && previous != command.phase()) context.graphics().flush();
        try {
            if (transform.isTranslationOnly() && transform.m02() == Math.rint(transform.m02())
                && transform.m12() == Math.rint(transform.m12())) {
                draw(command.payload(), bounds, clip, RenderTransform.IDENTITY, alpha);
            } else {
                drawTransformed(command, transform, clip, alpha);
            }
        } finally {
            previous = narrowed || model ? null : command.phase();
            if (narrowed) popScissor();
        }
    }

    private void drawTransformed(RenderCommand command, RenderTransform transform, TipRect clip, float alpha) {
        var pose = context.graphics().pose();
        pose.pushPose();
        try {
            pose.last().pose().mul(transform.matrix());
            draw(command.payload(), command.bounds(), clip, transform, alpha);
        } finally {
            pose.popPose();
        }
    }

    private void draw(RenderPayload payload, TipRect bounds, TipRect clip, RenderTransform transform, float alpha) {
        TipRect localViewport = transform == RenderTransform.IDENTITY ? clip : bounds;
        int x = dimension(bounds.x());
        int y = dimension(bounds.y());
        if (payload instanceof TextCommandPayload text) {
            text.draw().render(context.font(), x, y, context.graphics().pose().last().pose(),
                context.graphics().bufferSource(), alpha);
        } else if (payload instanceof Visual2DCommandPayload visual) {
            drawImage(visual.draw(), x, y, localViewport, transform, alpha);
        } else if (payload instanceof OverlayCommandPayload overlay) {
            drawImage(overlay.draw(), x, y, localViewport, transform, alpha);
        } else if (payload instanceof ModelCommandPayload model) {
            try (ModelRenderState ignored = ModelRenderState.capture()) {
                try {
                    drawImage(model.draw(), x, y, localViewport, transform, alpha);
                } finally {
                    restoreHostTooltipDepth(clip);
                }
            }
        }
    }

    private void drawImage(PreparedImageDraw draw, int x, int y, TipRect localViewport,
                           RenderTransform transform, float alpha) {
        if (!(draw instanceof PreparedViewportDraw nested)) {
            draw.render(context, x, y, alpha);
            return;
        }
        boolean transformed = transform != RenderTransform.IDENTITY;
        if (transformed) VIEWPORT_TRANSFORM.set(parent == null ? transform : parent.compose(transform));
        try {
            nested.render(context, x, y, alpha, dimension(localViewport.x()), dimension(localViewport.y()),
                dimension(localViewport.width()), dimension(localViewport.height()));
        } finally {
            if (transformed) {
                if (parent == null) VIEWPORT_TRANSFORM.remove();
                else VIEWPORT_TRANSFORM.set(parent);
            }
        }
    }

    private static int dimension(long value) {
        return TipMath.clamp(value, Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    /// 用原版 Tooltip 的宿主平面覆盖当前模型留下的局部三维深度。
    /// 该屏障只写深度，不清理共享缓冲，也不改变已经完成的颜色结果。
    private void restoreHostTooltipDepth(TipRect clip) {
        int viewportX = dimension(clip.x());
        int viewportY = dimension(clip.y());
        int right = dimension(clip.right());
        int bottom = dimension(clip.bottom());
        if (right <= viewportX || bottom <= viewportY) return;

        context.graphics().flush();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(
            VertexFormat.Mode.QUADS,
            DefaultVertexFormat.POSITION_COLOR
        );
        buffer.vertex(hostTooltipPose, viewportX, viewportY, 0)
            .color(0xFFFFFFFF).endVertex();
        buffer.vertex(hostTooltipPose, viewportX, bottom, 0)
            .color(0xFFFFFFFF).endVertex();
        buffer.vertex(hostTooltipPose, right, bottom, 0)
            .color(0xFFFFFFFF).endVertex();
        buffer.vertex(hostTooltipPose, right, viewportY, 0)
            .color(0xFFFFFFFF).endVertex();

        // 用宿主 Tooltip 平面覆盖模型深度，不触碰屏幕上其他 GUI 的深度。
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.depthFunc(GL11.GL_ALWAYS);
        RenderSystem.colorMask(false, false, false, false);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(buffer.end());
    }
}
