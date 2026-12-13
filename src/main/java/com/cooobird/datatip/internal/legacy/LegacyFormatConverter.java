package com.cooobird.datatip.internal.legacy;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.internal.datagen.json.TipContentJsonSerializer;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayDeque;
import java.util.Map;

/// 老版本格式转换器。
/// 将老版本 datatip.json 格式转换为新版本 TipContent 格式。
///
/// 老版本格式：
/// ```
/// {
///   "minecraft:diamond": ["Line 1", "Line 2"],
///   "minecraft:diamond_sword": {
///     "text": {"zh_cn": ["削铁如泥"], "en_us": ["Cuts through iron"]},
///     "color": "gold",
///     "shift": true,
///     "prepend": true
///   }
/// }
/// ```
///
/// 新版本格式：
/// ```
/// {
///   "minecraft:diamond": {
///     "type": "vbox",
///     "children": [
///       {"type": "text", "text": "Line 1"},
///       {"type": "text", "text": "Line 2"}
///     ]
///   }
/// }
/// ```
///
/// @author cooobird
/// @since 1.2.0
public final class LegacyFormatConverter {
    private static final String[] ENTRY_FIELDS = {
        "shift", "prepend", "showShiftHint", "shiftHint", "scrollHint", "conditions", "theme"
    };

    private static final Logger LOGGER = LogUtils.getLogger();

    private LegacyFormatConverter() {
    }

    /// 检测是否为老版本格式。
    /// 带 type 的节点属于现代格式。
    public static boolean isLegacyFormat(JsonObject json) {
        return LegacyFormatDetector.isLegacyFormat(json);
    }

    /// 将老版本格式转换为新版本格式。
    /// 保留 shift、prepend、conditions 等顶层属性。
    /// 同时将转换结果写入输出目录。
    public static JsonObject convert(JsonObject legacyJson, ResourceLocation location) {
        JsonObject result = new JsonObject();

        for (Map.Entry<String, JsonElement> entry : legacyJson.entrySet()) {
            String key = entry.getKey();
            JsonElement value = entry.getValue();

            if (LegacyFormatDetector.isMetadataKey(key)) {
                result.add(key, value);
                continue;
            }

            try {
                JsonObject node = normalizeEntry(value);
                if (node == null) continue;
                normalizeHint(node, "shiftHint");
                normalizeHint(node, "scrollHint");
                result.add(key, node);
            } catch (RuntimeException e) {
                LOGGER.warn("Skipped invalid legacy DataTip entry '{}'", key, e);
            }
        }

        LegacyConvertedJsonWriter.write(location, result);
        return result;
    }

    @Nullable
    private static JsonObject normalizeEntry(JsonElement value) {
        if (value instanceof JsonObject node && node.has("type")) return normalizeModernKeys(node).getAsJsonObject();
        TipContent content = LegacyContentConverter.convertEntry(value);
        if (content == null) return null;
        JsonObject result = TipContentJsonSerializer.toJson(content);
        if (value instanceof JsonObject original) {
            for (String key : ENTRY_FIELDS) {
                if (original.has(key)) result.add(key, original.get(key));
            }
        }
        return result;
    }

    private static void normalizeHint(JsonObject node, String key) {
        JsonElement hint = node.get(key);
        if (hint == null || hint.isJsonNull()) return;
        if (hint instanceof JsonArray lines) {
            JsonArray converted = new JsonArray();
            for (JsonElement line : lines) {
                JsonObject child = normalizeEntry(line);
                if (child != null) converted.add(child);
            }
            node.add(key, converted);
        } else {
            node.add(key, normalizeEntry(hint));
        }
    }

    static JsonElement normalizeModernKeys(JsonElement value) {
        JsonElement result = emptyCopy(value);
        if (!value.isJsonArray() && !value.isJsonObject()) return result;

        ArrayDeque<NormalizationFrame> work = new ArrayDeque<>();
        work.push(new NormalizationFrame(value, result));
        while (!work.isEmpty()) {
            NormalizationFrame frame = work.pop();
            if (frame.source().isJsonArray()) {
                var destination = frame.destination().getAsJsonArray();
                for (JsonElement child : frame.source().getAsJsonArray()) {
                    JsonElement copy = emptyCopy(child);
                    destination.add(copy);
                    if (child.isJsonArray() || child.isJsonObject()) {
                        work.push(new NormalizationFrame(child, copy));
                    }
                }
                continue;
            }

            JsonObject destination = frame.destination().getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry
                : LabelFormat.normalize(frame.source().getAsJsonObject()).entrySet()) {
                String key = entry.getKey().equals("trans")
                    ? "translate"
                    : entry.getKey();
                JsonElement copy = emptyCopy(entry.getValue());
                destination.add(key, copy);
                if (entry.getValue().isJsonArray()
                    || entry.getValue().isJsonObject()) {
                    work.push(new NormalizationFrame(entry.getValue(), copy));
                }
            }
        }
        return result;
    }

    private static JsonElement emptyCopy(JsonElement value) {
        if (value.isJsonArray()) return new JsonArray();
        if (value.isJsonObject()) return new JsonObject();
        return value.deepCopy();
    }

    private record NormalizationFrame(JsonElement source, JsonElement destination) {
    }
}
