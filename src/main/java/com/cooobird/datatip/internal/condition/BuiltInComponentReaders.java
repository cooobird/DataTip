package com.cooobird.datatip.internal.condition;

import com.cooobird.datatip.internal.nbt.NbtPathReader;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.stream.Collectors;

/// 将跨版本组件名称映射到 Forge 1.20.1 的物品属性和 NBT。
public final class BuiltInComponentReaders {
    private BuiltInComponentReaders() {
    }

    @Nullable
    public static Boolean hasComponent(ItemStack stack, String name) {
        var tag = stack.getTag();
        return switch (name) {
            case "custom_name" -> stack.hasCustomHoverName();
            case "item_name" -> !stack.isEmpty();
            case "lore" -> NbtPathReader.has(stack, "display.Lore");
            case "damage", "max_damage" -> stack.isDamageableItem();
            case "repair_cost" -> tag != null && tag.contains("RepairCost");
            case "enchantments" -> !EnchantmentHelper.getEnchantments(stack).isEmpty();
            case "unbreakable" -> tag != null && tag.getBoolean("Unbreakable");
            case "color" -> NbtPathReader.has(stack, "display.color");
            case "trim" -> tag != null && tag.contains("Trim");
            case "custom_data" -> tag != null && !tag.isEmpty();
            default -> null;
        };
    }

    @Nullable
    public static String getComponentValue(ItemStack stack, String name) {
        var tag = stack.getTag();
        return switch (name) {
            case "custom_name" -> stack.hasCustomHoverName() ? stack.getHoverName().getString() : "";
            case "item_name" -> stack.getItem().getName(stack).getString();
            case "lore" -> {
                var display = stack.getTagElement("display");
                if (display == null) yield "";
                yield display.getList("Lore", Tag.TAG_STRING).stream()
                    .map(line -> loreText(line.getAsString())).collect(Collectors.joining(", "));
            }
            case "damage" -> String.valueOf(stack.getDamageValue());
            case "max_damage" -> String.valueOf(stack.getMaxDamage());
            case "repair_cost" -> String.valueOf(stack.getBaseRepairCost());
            case "enchantments" -> EnchantmentHelper.getEnchantments(stack).entrySet().stream()
                .map(entry -> entry.getKey().getFullname(entry.getValue()).getString()).collect(Collectors.joining(", "));
            case "unbreakable" -> String.valueOf(tag != null && tag.getBoolean("Unbreakable"));
            case "color" -> {
                var display = stack.getTagElement("display");
                yield display != null && display.contains("color")
                    ? String.format(Locale.ROOT, "#%06X", display.getInt("color") & 0xFFFFFF) : "";
            }
            case "trim" -> {
                var trim = stack.getTagElement("Trim");
                yield trim == null ? "" : trim.getString("pattern") + " / " + trim.getString("material");
            }
            case "custom_data" -> tag == null ? "" : tag.toString();
            default -> null;
        };
    }

    private static String loreText(String line) {
        try {
            Component text = Component.Serializer.fromJson(line);
            return text == null ? "" : text.getString();
        } catch (RuntimeException malformed) {
            return line;
        }
    }
}
