package com.cooobird.datatip.internal.variable;

import com.cooobird.datatip.api.session.ItemStackFingerprint;
import com.cooobird.datatip.api.session.TooltipInvalidation;
import com.cooobird.datatip.api.session.TooltipSession;
import com.cooobird.datatip.api.session.TooltipSessionContext;

/// 当前悬停会话内的物品静态变量缓存。
final class VariableCache {
    private VariableCache() {
    }

    static String get(String text, ItemStackFingerprint item) {
        TooltipSession session = TooltipSessionContext.current();
        return session != null
            ? session.cached(TooltipInvalidation.VARIABLES, new CacheKey(text, item), String.class)
            : null;
    }

    static void put(String text, ItemStackFingerprint item, String result) {
        TooltipSession session = TooltipSessionContext.current();
        if (session != null) {
            session.cache(TooltipInvalidation.VARIABLES, new CacheKey(text, item), result);
        }
    }

    static void clear() {
        TooltipSession session = TooltipSessionContext.current();
        if (session != null) {
            session.invalidate(TooltipInvalidation.VARIABLES);
        }
    }

    private record CacheKey(String text, ItemStackFingerprint item) {
    }
}
