package com.cooobird.datatip.internal.variable;

import com.cooobird.datatip.api.session.ItemStackFingerprint;
import com.cooobird.datatip.api.session.TooltipSession;
import com.cooobird.datatip.api.session.TooltipSessionContext;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/// 按数据、注册变量、事件和表达式的顺序解析，并管理会话缓存。
public final class VariablePipeline {
    private static final ThreadLocal<Usage> ACTIVE = new ThreadLocal<>();

    public record Evaluation<T>(T value, boolean dynamic) {
    }

    private static final class Usage {
        boolean dynamic;
    }

    public static <T> Evaluation<T> evaluate(Supplier<T> action) {
        Usage outer = ACTIVE.get();
        Usage usage = new Usage();
        ACTIVE.set(usage);
        try {
            return new Evaluation<>(action.get(), usage.dynamic);
        } finally {
            if (outer == null) {
                ACTIVE.remove();
            } else {
                outer.dynamic |= usage.dynamic;
                ACTIVE.set(outer);
            }
        }
    }

    private VariablePipeline() {
    }

    public static void clearCache() {
        VariableCache.clear();
    }

    public static String resolve(String text, ItemStack stack) {
        if (text == null || !text.contains("{")) {
            return text;
        }

        TooltipSession session = TooltipSessionContext.current();
        boolean itemStatic = session != null && VariableRegistry.isItemStatic(text);
        if (!itemStatic) {
            Usage usage = ACTIVE.get();
            if (usage != null) usage.dynamic = true;
        }
        ItemStackFingerprint item = null;
        if (itemStatic) {
            item = session.dependencies().itemFingerprint();
            String cached = VariableCache.get(text, item);
            if (cached != null) {
                return cached;
            }
        }

        String result = DataVariableResolver.resolve(text, stack);
        RegisteredVariableResolver.Result registered = RegisteredVariableResolver.resolve(result, stack);
        result = EventVariableResolver.resolve(registered.text(), stack);
        result = ExpressionVariableResolver.resolve(result, registered.variables());

        if (itemStatic) {
            VariableCache.put(text, item, result);
        }
        return result;
    }
}
