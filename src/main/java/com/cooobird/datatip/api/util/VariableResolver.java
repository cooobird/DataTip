package com.cooobird.datatip.api.util;

import com.cooobird.datatip.api.expression.ExpressionParser;
import com.cooobird.datatip.internal.variable.VariablePipeline;
import com.cooobird.datatip.internal.variable.VariableRegistry;
import net.minecraft.world.item.ItemStack;

import java.util.function.Function;

/// 变量解析器。
///
/// 支持在文本中使用变量占位符，例如 {durability}、{count}、{component:path} 和表达式。
///
/// @author cooobird
/// @see ExpressionParser
/// @since 1.2.0
public class VariableResolver {
    /// 清空变量解析缓存。
    public static void clearCache() {
        VariablePipeline.clearCache();
    }

    /// 解析文本中的变量。
    ///
    /// @param text  包含变量或表达式的文本
    /// @param stack 物品栈
    /// @return 替换后的文本
    public static String resolve(String text, ItemStack stack) {
        return VariablePipeline.resolve(text, stack);
    }

    /// 注册自定义变量。
    ///
    /// @param name     变量名，不含大括号
    /// @param resolver 解析函数
    public static void registerVariable(String name, Function<ItemStack, String> resolver) {
        VariableRegistry.register(name, resolver);
    }
}
