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
import com.cooobird.datatip.internal.render.TooltipModelRenderer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.Set;

/// 方块渲染内容类。
/// 在 tooltip 中渲染 3D 方块模型。
public final class BlockContent implements BindableContent {
    private final Block block;               // 方块实例
    private final ModelSettings settings;
    private final AnimationClock clock = new AnimationClock();

    public BlockContent(Block block, ModelSettings settings) {
        this.block = block;
        this.settings = settings;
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
        var item = block.asItem();
        ItemStack renderStack = item == Items.AIR ? ItemStack.EMPTY : new ItemStackTemplate(item).create();
        return PreparedVisualLayout.prepare(
            context,
            RotatingModelBounds.blockBoxSize(settings.size()),
            RotatingModelBounds.blockBoxSize(settings.size()),
            RenderPhase.ISOLATED_MODEL,
            "block",
            (graphics, x, y, scale, alpha) -> renderPreparedModel(graphics, x, y, scale, alpha, settings, renderStack)
        );
    }

    private void renderPreparedModel(TipRenderContext context, int x, int y, double scale, float alpha, ModelSettings settings, ItemStack renderStack) {
        if (alpha <= 0 || renderStack.isEmpty()) return;
        int preparedSize = ContentBounds.scaledSize(settings.size(), scale);
        float rotation = settings.autoRotate() ? clock.rotation(context, settings.rotationSpeed()) : 0.0f;
        TooltipModelRenderer.item(context.graphics(), renderStack, x, y, RotatingModelBounds.blockBoxSize(preparedSize),
            preparedSize, rotation, true, alpha);
    }
}
