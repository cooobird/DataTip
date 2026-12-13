package com.cooobird.datatip.api.node;

import com.cooobird.datatip.api.layout.TipMath;

import com.cooobird.datatip.api.util.ColorParser;
import com.cooobird.datatip.api.util.VariableResolver;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/// 在当前物品栈上解析节点属性，缺省或类型不匹配时保留静态值。
public record BindingValues(Map<String, String> expressions, ItemStack stack) {
    public BindingValues {
        expressions = Map.copyOf(expressions);
    }

    private String resolve(String key) {
        String expression = expressions.get(key);
        return expression == null ? null : VariableResolver.resolve("{=" + expression + "}", stack);
    }

    public double number(String key, double fallback) {
        String text = resolve(key);
        if (text == null) return fallback;
        try {
            double value = Double.parseDouble(text);
            return Double.isFinite(value) ? value : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    public int pixels(String key, int fallback, int minimum) {
        return TipMath.clamp(Math.round(number(key, fallback)), minimum, Integer.MAX_VALUE);
    }

    public int color(String key, int fallback) {
        String text = resolve(key);
        return text == null ? fallback : ColorParser.parse(text, fallback);
    }

    public boolean flag(String key, boolean fallback) {
        String text = resolve(key);
        if ("true".equalsIgnoreCase(text)) return true;
        if ("false".equalsIgnoreCase(text)) return false;
        return fallback;
    }

    double positive(String key, double fallback) {
        double value = number(key, fallback);
        return value > 0 ? value : fallback;
    }

    long offset(String key, long fallback) {
        return expressions.containsKey(key) ? Math.round(number(key, fallback)) : fallback;
    }
}
