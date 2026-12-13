package com.cooobird.datatip.internal.render;

import com.cooobird.datatip.api.TipRenderContext;
import com.cooobird.datatip.api.session.TooltipInvalidation;
import com.cooobird.datatip.api.session.TooltipSession;
import com.cooobird.datatip.api.session.TooltipSessionContext;
import net.minecraft.util.Mth;

/// 组件只持有时钟标识，动画起点由本次悬停会话保存。
public final class AnimationClock {
    public long elapsed(int tick) {
        TooltipSession session = TooltipSessionContext.current();
        if (session == null) return Integer.toUnsignedLong(tick);
        Integer start = session.cached(TooltipInvalidation.ANIMATION, this, Integer.class);
        if (start == null) {
            session.cache(TooltipInvalidation.ANIMATION, this, tick);
            return 0;
        }
        return Integer.toUnsignedLong(tick - start);
    }

    public float rotation(TipRenderContext context, float speed) {
        double ticks = (double) elapsed(context.tickCount()) + context.partialTick();
        return (float) Mth.wrapDegrees(ticks * speed);
    }
}
