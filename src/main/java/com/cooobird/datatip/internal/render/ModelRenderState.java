package com.cooobird.datatip.internal.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.ShaderInstance;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryStack;

/// 只在进入三维模型绘制时读取状态，避免为每段文字查询 GPU。
final class ModelRenderState implements AutoCloseable {
    private final boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
    private final boolean writeDepth = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
    private final int depthFunc = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
    private final BlendState blend = new BlendState();
    private final boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
    private final ShaderInstance shader = RenderSystem.getShader();
    private final float[] color = RenderSystem.getShaderColor().clone();
    private final int colorMask;

    private ModelRenderState() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var mask = stack.malloc(4);
            GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, mask);
            colorMask = mask.get(0) | mask.get(1) << 1 | mask.get(2) << 2 | mask.get(3) << 3;
        }
    }

    static ModelRenderState capture() {
        return new ModelRenderState();
    }

    @Override
    public void close() {
        RenderSystem.colorMask((colorMask & 1) != 0, (colorMask & 2) != 0,
            (colorMask & 4) != 0, (colorMask & 8) != 0);
        RenderSystem.depthFunc(depthFunc);
        RenderSystem.depthMask(writeDepth);
        if (depth) RenderSystem.enableDepthTest();
        else RenderSystem.disableDepthTest();
        if (cull) RenderSystem.enableCull();
        else RenderSystem.disableCull();
        blend.close();
        RenderSystem.setShaderColor(color[0], color[1], color[2], color[3]);
        RenderSystem.setShader(() -> shader);
    }
}
