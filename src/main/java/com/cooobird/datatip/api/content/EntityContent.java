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
import com.cooobird.datatip.internal.render.TooltipModelRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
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
            Entity entity = entityType.create(level, EntitySpawnReason.COMMAND);
            return entity != null ? new EntityLease(entity) : null;
        }

        EntityLease cached = session.cached(TooltipInvalidation.ENTITY, this, EntityLease.class);
        if (cached != null && !cached.entity().isRemoved()) {
            return cached;
        }
        if (cached != null) {
            cached.close();
        }

        Entity entity = entityType.create(level, EntitySpawnReason.COMMAND);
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
            TooltipModelRenderer.entity(context.graphics(), lease.entity(), x, y, RotatingModelBounds.boxSize(preparedSize),
                preparedSize, calculateEntityScale(lease.entity(), preparedSize), rotation, alpha);
        } finally {
            if (TooltipSessionContext.current() == null) {
                lease.close();
            }
        }
    }
}
