package com.cooobird.datatip.api.content;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.TipRenderContext;
import com.cooobird.datatip.api.layout.PreparedLayout;
import com.cooobird.datatip.api.layout.TipPrepareContext;
import com.cooobird.datatip.api.node.BindableContent;
import com.cooobird.datatip.api.node.BindingValues;
import com.cooobird.datatip.api.render.RenderPhase;
import com.cooobird.datatip.api.session.TooltipInvalidation;
import com.cooobird.datatip.api.session.TooltipSession;
import com.cooobird.datatip.api.session.TooltipSessionContext;
import com.cooobird.datatip.internal.layout.ContentBounds;
import com.cooobird.datatip.internal.layout.PreparedVisualLayout;
import com.cooobird.datatip.internal.layout.RotatingModelBounds;
import com.cooobird.datatip.internal.render.AnimationClock;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/// 实体渲染内容类。
/// 在 tooltip 中渲染 3D 实体模型。
public final class EntityContent implements BindableContent {
    private static final float ENTITY_BOX_PADDING = 0.9f;

    private final EntityType<?> entityType;  // 实体类型
    private final ModelSettings settings;
    private final AnimationClock clock = new AnimationClock();

    public EntityContent(EntityType<?> entityType, ModelSettings settings) {
        this.entityType = entityType;
        this.settings = settings;
    }

    public EntityType<?> entityType() {
        return entityType;
    }

    public ModelSettings settings() {
        return settings;
    }

    public static EntityContent of(EntityType<?> entityType) {
        return new EntityContent(entityType, ModelSettings.ENTITY);
    }

    public static EntityContent of(EntityType<?> entityType, int size) {
        return new EntityContent(entityType, ModelSettings.ENTITY.withSize(size));
    }

    @Override
    public boolean isAnimated() {
        return settings.autoRotate() && settings.rotationSpeed() != 0;
    }

    // 渲染实体到 GUI
    private static void renderEntity(GuiGraphics graphics, Entity entity, int x, int y, int size, float rotation) {
        // 在修改实体阴影和 GUI 光照前提交原版 Tooltip 缓冲，避免共享状态交叉影响。
        graphics.flush();
        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        boolean previousShadow = dispatcher.shouldRenderShadow;
        try {
            poseStack.translate(x, y, 100);
            float scale = calculateEntityScale(entity, size);
            poseStack.scale(scale, -scale, scale);
            poseStack.mulPose(Axis.YP.rotationDegrees(rotation));

            dispatcher.setRenderShadow(false);
            Lighting.setupForFlatItems();

            MultiBufferSource.BufferSource bufferSource = graphics.bufferSource();
            dispatcher.render(entity, 0, 0, 0, 0, 1.0f, poseStack, bufferSource, 15728880);
            bufferSource.endBatch();
        } finally {
            dispatcher.setRenderShadow(previousShadow);
            Lighting.setupFor3DItems();
            poseStack.popPose();
        }
    }

    private static float calculateEntityScale(Entity entity, int size) {
        float width = Math.max(entity.getBbWidth(), 0.1f);
        float height = Math.max(entity.getBbHeight(), 0.1f);
        float rotatedWidth = width * 1.4142136f;
        float maxDimension = Math.max(rotatedWidth, height);
        return size * ENTITY_BOX_PADDING / maxDimension;
    }

    @Nullable
    private EntityLease acquireEntityLease(Level level) {
        TooltipSession session = TooltipSessionContext.current();
        if (session == null) {
            Entity entity = entityType.create(level);
            return entity != null ? new EntityLease(entity) : null;
        }

        EntityLease cached = session.cached(TooltipInvalidation.ENTITY, this, EntityLease.class);
        if (cached != null && !cached.entity().isRemoved()) {
            return cached;
        }
        if (cached != null) {
            cached.close();
        }

        Entity entity = entityType.create(level);
        if (entity == null) return null;
        EntityLease created = new EntityLease(entity);
        session.cache(TooltipInvalidation.ENTITY, this, created);
        session.own(TooltipInvalidation.ENTITY, created);
        return created;
    }

    private static final class EntityLease implements AutoCloseable {
        private final Entity entity;
        private boolean closed;

        private EntityLease(Entity entity) {
            this.entity = entity;
        }

        private Entity entity() {
            return entity;
        }

        @Override
        public void close() {
            if (closed) return;
            closed = true;
            entity.discard();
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
            RotatingModelBounds.boxSize(settings.size()),
            RotatingModelBounds.entityHeight(settings.size()),
            RenderPhase.ISOLATED_MODEL,
            "entity",
            (graphics, x, y, scale, alpha) -> renderPreparedModel(graphics, x, y, scale, alpha, settings)
        );
    }

    private void renderPreparedModel(TipRenderContext context, int x, int y, double scale, float alpha, ModelSettings settings) {
        if (alpha <= 0) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        EntityLease lease = acquireEntityLease(minecraft.level);
        if (lease == null) return;
        try {
            float rotation = settings.autoRotate() ? clock.rotation(context, settings.rotationSpeed()) : 0.0f;
            int preparedSize = ContentBounds.scaledSize(settings.size(), scale);
            int horizontalInset = RotatingModelBounds.inset(preparedSize);
            int verticalInset = RotatingModelBounds.entityVerticalInset(preparedSize);
            renderEntity(
                context.graphics(),
                lease.entity(),
                ContentBounds.coordinate(
                    x,
                    horizontalInset,
                    preparedSize / 2L
                ),
                ContentBounds.coordinate(
                    y,
                    verticalInset,
                    preparedSize
                ),
                preparedSize,
                rotation
            );
        } finally {
            if (TooltipSessionContext.current() == null) {
                lease.close();
            }
        }
    }
}
