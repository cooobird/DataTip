package com.cooobird.datatip.internal.loader;

import com.cooobird.datatip.api.layout.OverflowPolicy;
import com.cooobird.datatip.api.node.TipAnimation;
import com.cooobird.datatip.api.node.TipModifiers;
import com.cooobird.datatip.internal.condition.ConditionJsonCodec;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Locale;

/// 解析所有组件共享的修饰符，组件解析器只负责自身属性。
final class TipModifierParser {
    private TipModifierParser() {
    }

    static TipModifiers parse(JsonObject json, TipModifiers.Margins defaults) {
        boolean shift = parseBoolean(json, "shift", false);
        var conditions = ConditionJsonCodec.parse(json);
        long offsetX = parseLong(json, "offsetX", 0);
        long offsetY = parseLong(json, "offsetY", 0);
        long offsetZ = parseLong(json, "offsetZ", 0);
        TipModifiers.SelfAlignment selfAlignX = parseSelfAlignment(json);
        TipModifiers.VerticalAlignment selfAlignY = parseVerticalAlignment(json);
        TipModifiers.Margins margins = parseMargins(json, defaults);
        TipModifiers.SizeConstraints sizeConstraints = parseSizeConstraints(json);
        double commonScale = parseDouble(json, "scale", 1.0);
        double scaleX = parseDouble(json, "scaleX", commonScale);
        double scaleY = parseDouble(json, "scaleY", commonScale);
        double rotation = parseDouble(json, "rotation", 0.0);
        double pivotX = parseDouble(json, "pivotX", 0.5);
        double pivotY = parseDouble(json, "pivotY", 0.5);
        double opacity = parseDouble(json, "opacity", 1.0);
        boolean visible = parseBoolean(json, "visible", true);
        OverflowPolicy overflow = parseOverflow(json);
        return new TipModifiers(
            shift,
            conditions,
            offsetX,
            offsetY,
            offsetZ,
            selfAlignX,
            selfAlignY,
            margins,
            sizeConstraints,
            scaleX,
            scaleY,
            rotation,
            pivotX,
            pivotY,
            opacity,
            visible,
            overflow,
            parseAnimation(json)
        );
    }

    private static TipAnimation parseAnimation(JsonObject json) {
        if (!json.has("animation")) return null;
        JsonObject animation = json.getAsJsonObject("animation");
        var easing = animation.has("easing")
            ? TipAnimation.Easing.valueOf(parseString(animation, "easing").toUpperCase(Locale.ROOT))
            : TipAnimation.Easing.EASE_OUT;
        var repeat = animation.has("repeat")
            ? TipAnimation.Repeat.valueOf(parseString(animation, "repeat").toUpperCase(Locale.ROOT))
            : TipAnimation.Repeat.ONCE;
        double duration = parseDouble(animation, "duration", 0.3);
        double delay = parseDouble(animation, "delay", 0);
        if (animation.has("keyframes")) {
            if (animation.has("from") || animation.has("to")) {
                throw new IllegalArgumentException("Choose either keyframes or from/to");
            }
            var frames = new ArrayList<TipAnimation.Keyframe>();
            for (var element : animation.getAsJsonArray("keyframes")) {
                var frame = element.getAsJsonObject();
                var curve = frame.has("easing")
                    ? TipAnimation.Easing.valueOf(parseString(frame, "easing").toUpperCase(Locale.ROOT)) : easing;
                frames.add(new TipAnimation.Keyframe(parseDouble(frame, "at", -1), parsePose(frame), curve));
            }
            return new TipAnimation(duration, delay, easing, repeat, frames);
        }
        return new TipAnimation(duration, delay, easing, repeat,
            parsePose(animation.getAsJsonObject("from")), parsePose(animation.getAsJsonObject("to")));
    }

    private static TipAnimation.Pose parsePose(JsonObject pose) {
        if (pose == null) return TipAnimation.Pose.IDENTITY;
        double scale = parseDouble(pose, "scale", 1);
        return new TipAnimation.Pose(parseDouble(pose, "offsetX", 0), parseDouble(pose, "offsetY", 0),
            parseDouble(pose, "scaleX", scale), parseDouble(pose, "scaleY", scale),
            parseDouble(pose, "rotation", 0), parseDouble(pose, "opacity", 1));
    }

    private static long parseLong(JsonObject json, String property, long defaultValue) {
        if (!json.has(property) || json.get(property).isJsonNull()) {
            return defaultValue;
        }

        JsonElement element = json.get(property);
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Property '" + property + "' must be a 64-bit integer");
        }

        try {
            BigDecimal value = element.getAsBigDecimal();
            return value.longValueExact();
        } catch (ArithmeticException | NumberFormatException exception) {
            throw new IllegalArgumentException("Property '" + property + "' must be a 64-bit integer", exception);
        }
    }

    private static TipModifiers.SelfAlignment parseSelfAlignment(JsonObject json) {
        String property = json.has("selfAlignX") ? "selfAlignX" : "selfAlign";
        if (!json.has(property) || json.get(property).isJsonNull()) {
            return TipModifiers.SelfAlignment.INHERIT;
        }

        String value = parseString(json, property).toLowerCase(Locale.ROOT);
        return switch (value) {
            case "inherit" -> TipModifiers.SelfAlignment.INHERIT;
            case "left" -> TipModifiers.SelfAlignment.LEFT;
            case "center" -> TipModifiers.SelfAlignment.CENTER;
            case "right" -> TipModifiers.SelfAlignment.RIGHT;
            default -> throw new IllegalArgumentException(
                "Property '" + property
                    + "' must be one of: inherit, left, center, right"
            );
        };
    }

    private static TipModifiers.VerticalAlignment parseVerticalAlignment(JsonObject json) {
        if (!json.has("selfAlignY") || json.get("selfAlignY").isJsonNull()) {
            return TipModifiers.VerticalAlignment.INHERIT;
        }

        String value = parseString(json, "selfAlignY").toLowerCase(Locale.ROOT);
        return switch (value) {
            case "inherit" -> TipModifiers.VerticalAlignment.INHERIT;
            case "top" -> TipModifiers.VerticalAlignment.TOP;
            case "center" -> TipModifiers.VerticalAlignment.CENTER;
            case "bottom" -> TipModifiers.VerticalAlignment.BOTTOM;
            default -> throw new IllegalArgumentException(
                "Property 'selfAlignY' must be one of: inherit, top, center, bottom"
            );
        };
    }

    private static TipModifiers.Margins parseMargins(JsonObject json, TipModifiers.Margins defaults) {
        if (json.has("margin")) {
            long common = parseLong(json, "margin", 0);
            defaults = new TipModifiers.Margins(common, common, common, common);
        }
        return new TipModifiers.Margins(
            parseLong(json, "marginTop", defaults.top()),
            parseLong(json, "marginRight", defaults.right()),
            parseLong(json, "marginBottom", defaults.bottom()),
            parseLong(json, "marginLeft", defaults.left())
        );
    }

    private static TipModifiers.SizeConstraints parseSizeConstraints(JsonObject json) {
        JsonObject source = json;
        if (json.has("constraints") && !json.get("constraints").isJsonNull()) {
            JsonElement element = json.get("constraints");
            if (!element.isJsonObject()) {
                throw new IllegalArgumentException("Property 'constraints' must be an object");
            }
            source = element.getAsJsonObject();
        } else if (!json.has("minWidth")
            && !json.has("minHeight")
            && !json.has("maxWidth")
            && !json.has("maxHeight")) {
            // 旧内容类型常用 width/height 表示自身尺寸，不能把它们误判为公共约束。
            return TipModifiers.SizeConstraints.NONE;
        }
        return new TipModifiers.SizeConstraints(
            parseOptionalSize(source, "width"),
            parseOptionalSize(source, "height"),
            parseOptionalSize(source, "minWidth"),
            parseOptionalSize(source, "minHeight"),
            parseOptionalSize(source, "maxWidth"),
            parseOptionalSize(source, "maxHeight")
        );
    }

    @Nullable
    private static Long parseOptionalSize(JsonObject json, String property) {
        if (!json.has(property) || json.get(property).isJsonNull()) return null;
        long value = parseLong(json, property, 0);
        if (value < 0) {
            throw new IllegalArgumentException("Property '" + property + "' must be greater than or equal to 0");
        }
        return value;
    }

    private static double parseDouble(JsonObject json, String property, double defaultValue) {
        if (!json.has(property) || json.get(property).isJsonNull()) {
            return defaultValue;
        }
        JsonElement element = json.get(property);
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Property '" + property + "' must be a finite number");
        }
        double value;
        try {
            value = element.getAsBigDecimal().doubleValue();
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Property '" + property + "' must be a finite number", exception);
        }
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Property '" + property + "' must be a finite number");
        }
        return value;
    }

    private static boolean parseBoolean(JsonObject json, String property, boolean defaultValue) {
        if (!json.has(property) || json.get(property).isJsonNull()) {
            return defaultValue;
        }
        JsonElement element = json.get(property);
        if (!element.isJsonPrimitive()
            || !element.getAsJsonPrimitive().isBoolean()) {
            throw new IllegalArgumentException("Property '" + property + "' must be a boolean");
        }
        return element.getAsBoolean();
    }

    private static String parseString(JsonObject json, String property) {
        JsonElement element = json.get(property);
        if (!element.isJsonPrimitive()
            || !element.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Property '" + property + "' must be a string");
        }
        return element.getAsString();
    }

    private static OverflowPolicy parseOverflow(JsonObject json) {
        if (!json.has("overflow") || json.get("overflow").isJsonNull()) {
            return OverflowPolicy.NONE;
        }
        String value = parseString(json, "overflow").toLowerCase(Locale.ROOT);
        return switch (value) {
            case "none" -> OverflowPolicy.NONE;
            case "wrap" -> OverflowPolicy.WRAP;
            case "scale_down", "scale-down" -> OverflowPolicy.SCALE_DOWN;
            case "clip" -> OverflowPolicy.CLIP;
            default -> throw new IllegalArgumentException(
                "Property 'overflow' must be one of: none, wrap, scale_down, clip"
            );
        };
    }
}
