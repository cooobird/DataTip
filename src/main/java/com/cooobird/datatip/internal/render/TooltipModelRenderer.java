package com.cooobird.datatip.internal.render;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

/// 提取阶段保存模型快照。独立深度缓冲只参与模型内部遮挡，最终按 GUI 图层合成。
public final class TooltipModelRenderer extends PictureInPictureRenderer<TooltipModelRenderer.State> {
    private TooltipModelRenderer(MultiBufferSource.BufferSource buffers) {
        super(buffers);
    }

    public static void register(RegisterPictureInPictureRenderersEvent event) {
        event.register(State.class, TooltipModelRenderer::new);
    }

    public static void entity(GuiGraphicsExtractor graphics, Entity entity, int x, int y, int width, int height,
                              float scale, float rotation, float alpha) {
        var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        var snapshot = dispatcher.getRenderer(entity).createRenderState(entity, 1.0F);
        snapshot.shadowPieces.clear();
        snapshot.outlineColor = 0;
        submit(graphics, x, y, width, height, scale, alpha, pose -> {
            var game = Minecraft.getInstance().gameRenderer;
            game.getLighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
            pose.translate(0, height / (2 * scale), 0);
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            pose.mulPose(Axis.YP.rotationDegrees(rotation));
            var features = game.getFeatureRenderDispatcher();
            dispatcher.submit(snapshot, new CameraRenderState(), 0, 0, 0, pose, features.getSubmitNodeStorage());
            features.renderAllFeatures();
        });
    }

    public static void item(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, int box, int size,
                            float rotation, boolean block, float alpha) {
        var client = Minecraft.getInstance();
        var snapshot = new ItemStackRenderState();
        client.getItemModelResolver().updateForTopItem(snapshot, stack, ItemDisplayContext.GUI, client.level, client.player, 0);
        submit(graphics, x, y, box, box, size, alpha, pose -> {
            var game = client.gameRenderer;
            game.getLighting().setupFor(snapshot.usesBlockLight() ? Lighting.Entry.ITEMS_3D : Lighting.Entry.ITEMS_FLAT);
            pose.scale(1, -1, -1);
            if (block) {
                pose.mulPose(Axis.YP.rotationDegrees(45 + rotation));
                pose.mulPose(Axis.XP.rotationDegrees(-35));
            }
            var features = game.getFeatureRenderDispatcher();
            snapshot.submit(pose, features.getSubmitNodeStorage(), 15728880, OverlayTexture.NO_OVERLAY, 0);
            features.renderAllFeatures();
        });
    }

    private static void submit(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                               float scale, float alpha, Model model) {
        var pose = new Matrix3x2f(graphics.pose());
        var clip = graphics.peekScissorStack();
        var bounds = new ScreenRectangle(x, y, width, height).transformMaxBounds(pose);
        if (clip != null) bounds = bounds.intersection(clip);
        if (bounds != null) graphics.submitPictureInPictureRenderState(
            new State(x, y, x + width, y + height, scale, pose, clip, bounds, alpha, model));
    }

    @FunctionalInterface
    interface Model {
        void draw(PoseStack pose);
    }

    record State(int x0, int y0, int x1, int y1, float scale, Matrix3x2f pose, @Nullable ScreenRectangle scissorArea,
                 ScreenRectangle bounds, float alpha, Model model) implements PictureInPictureRenderState {
    }

    @Override
    public Class<State> getRenderStateClass() {
        return State.class;
    }

    @Override
    protected void renderToTexture(State state, PoseStack pose) {
        state.model.draw(pose);
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2f;
    }

    @Override
    protected String getTextureLabel() {
        return "datatip_model";
    }

    @Override
    protected void blitTexture(State state, GuiRenderState gui) {
        // 预乘透明度管线要求四个通道同时衰减。
        int tint = Math.round(255 * state.alpha) * 0x01010101;
        gui.addBlitToCurrentLayer(new BlitRenderState(RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA,
            TextureSetup.singleTexture(textureView, RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST)),
            state.pose, state.x0, state.y0, state.x1, state.y1, 0, 1, 1, 0, tint, state.scissorArea, state.bounds));
    }
}
