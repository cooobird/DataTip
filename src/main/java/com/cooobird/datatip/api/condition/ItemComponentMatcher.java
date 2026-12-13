package com.cooobird.datatip.api.condition;

import com.cooobird.datatip.internal.condition.BuiltInComponentReaders;
import com.cooobird.datatip.internal.nbt.NbtPathReader;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/// 物品数据组件读取门面。
///
/// 1.20.1 的内置名称映射到物品属性与 NBT，其他名称交由扩展读取器。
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
        return NbtPathReader.has(stack, path);
    }

    @Nullable
    public static String getCustomDataValue(ItemStack stack, String path) {
        return NbtPathReader.readAsString(stack, path);
    }

    public static boolean matchesCustomData(ItemStack stack, @Nullable Map<String, Object> conditions) {
        return NbtPathReader.matches(stack, conditions);
    }
}
