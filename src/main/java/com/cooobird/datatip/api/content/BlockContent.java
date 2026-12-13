package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.TipRenderContext;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.api.node.BindableContent;
import com.cooobird.datatip.api.node.BindingValues;
import com.cooobird.datatip.api.render.RenderPhase;
import com.cooobird.datatip.internal.layout.ContentBounds;
import com.cooobird.datatip.internal.layout.PreparedVisualLayout;
import com.cooobird.datatip.internal.layout.RotatingModelBounds;
import com.cooobird.datatip.internal.render.AnimationClock;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.Set;

/// 方块渲染内容类。
/// 在 tooltip 中渲染 3D 方块模型。
public final class BlockContent implements BindableContent {
    private final Block block;               // 方块实例
    private final ModelSettings settings;
    private final AnimationClock clock = new AnimationClock();
    private final ItemStack renderStack;

    public BlockContent(Block block, ModelSettings settings) {
        this.block = block;
        this.settings = settings;
        renderStack = new ItemStack(block);
    }

    public Block block() {
        return block;
    }

    public ModelSettings settings() {
        return settings;
    }

    public static BlockContent of(Block block) {
        return new BlockContent(block, ModelSettings.BLOCK);
    }

    public static BlockContent of(Block block, int size) {
        return new BlockContent(block, ModelSettings.BLOCK.withSize(size));
    }

    @Override
    public boolean isAnimated() {
        return settings.autoRotate() && settings.rotationSpeed() != 0;
    }

    // 使用物品渲染方式渲染方块
    private static void renderBlockAsItem(GuiGraphics graphics, ItemStack stack, int x, int y, int size, float rotation) {
        // 原版 Tooltip 文字仍可能位于共享缓冲区中，先在默认光照状态下提交。
        graphics.flush();
        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();
        try {
            poseStack.translate(x, y, 100);
            poseStack.scale((float) size, -(float) size, (float) size);
            poseStack.mulPose(Axis.YP.rotationDegrees(45 + rotation));
            poseStack.mulPose(Axis.XP.rotationDegrees(-35));
            Lighting.setupForFlatItems();

            Minecraft mc = Minecraft.getInstance();
            mc.getItemRenderer().renderStatic(stack,
                ItemDisplayContext.GUI,
                15728880,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                graphics.bufferSource(),
                mc.level,
                0);
            graphics.bufferSource().endBatch();
        } finally {
            Lighting.setupFor3DItems();
            poseStack.popPose();
        }
    }

    private static final Set<String> BINDINGS = Set.of("size", "rotationSpeed", "autoRotate");

    @Override
    public Set<String> bindingKeys() {
        return BINDINGS;
    }

    @Override
    public TipContent bind(BindingValues values) {
        ModelSettings snapshot = settings.bind(values);
        return context -> prepare(context, snapshot);
    }

    @Override
    public PreparedLayout prepare(TipPrepareContext context) {
        return prepare(context, settings);
    }

    private PreparedLayout prepare(TipPrepareContext context, ModelSettings settings) {
        return PreparedVisualLayout.prepare(
            context,
            RotatingModelBounds.blockBoxSize(settings.size()),
            RotatingModelBounds.blockBoxSize(settings.size()),
            RenderPhase.ISOLATED_MODEL,
            "block",
            (graphics, x, y, scale, alpha) -> renderPreparedModel(graphics, x, y, scale, alpha, settings)
        );
    }

    private void renderPreparedModel(TipRenderContext context, int x, int y, double scale, float alpha, ModelSettings settings) {
        if (alpha <= 0) return;
        int preparedSize = ContentBounds.scaledSize(settings.size(), scale);
        int renderX = ContentBounds.coordinate(x, RotatingModelBounds.blockInset(preparedSize));
        int renderY = ContentBounds.coordinate(y, RotatingModelBounds.blockInset(preparedSize));
        float smoothRotation = settings.autoRotate() ? clock.rotation(context, settings.rotationSpeed()) : 0.0f;
        renderBlockAsItem(
            context.graphics(),
            renderStack,
            ContentBounds.coordinate(renderX, preparedSize / 2L),
            ContentBounds.coordinate(renderY, preparedSize / 2L),
            preparedSize,
            smoothRotation
        );
    }
}
