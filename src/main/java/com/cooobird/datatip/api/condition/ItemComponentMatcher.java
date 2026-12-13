package com.cooobird.datatip.api.condition;

import com.cooobird.datatip.internal.condition.BuiltInComponentReaders;
import com.cooobird.datatip.internal.condition.CustomDataPathReader;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/// 物品数据组件读取门面。
///
/// Minecraft 1.21.1 的物品数据是 Data Components。这里保留常用入口，
/// 具体读取逻辑拆分到内置读取器、扩展读取器注册表和 custom_data 路径读取器。
public final class ItemComponentMatcher {
    private ItemComponentMatcher() {
    }

    public static boolean hasComponent(ItemStack stack, String componentName) {
        String normalizedName = ComponentReaderRegistry.normalizeName(componentName);
        Boolean builtInResult = BuiltInComponentReaders.hasComponent(stack, normalizedName);
        if (builtInResult != null) {
            return builtInResult;
        }
        return ComponentReaderRegistry.read(stack, normalizedName) != null;
    }

    public static String getComponentValue(ItemStack stack, String componentName) {
        String normalizedName = ComponentReaderRegistry.normalizeName(componentName);
        String builtInValue = BuiltInComponentReaders.getComponentValue(stack, normalizedName);
        if (builtInValue != null) {
            return builtInValue;
        }

        String value = ComponentReaderRegistry.read(stack, normalizedName);
        return value != null ? value : "";
    }

    public static boolean hasCustomData(ItemStack stack, String path) {
        return CustomDataPathReader.has(stack, path);
    }

    @Nullable
    public static String getCustomDataValue(ItemStack stack, String path) {
        return CustomDataPathReader.get(stack, path);
    }

    public static boolean matchesCustomData(ItemStack stack, @Nullable Map<String, Object> conditions) {
        return CustomDataPathReader.matches(stack, conditions);
    }
}
