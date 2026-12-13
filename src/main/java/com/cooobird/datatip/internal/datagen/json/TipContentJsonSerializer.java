package com.cooobird.datatip.internal.datagen.json;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.TipContentEntry;
import com.cooobird.datatip.api.content.*;
import com.cooobird.datatip.api.layout.OverflowPolicy;
import com.cooobird.datatip.api.node.TipAnimation;
import com.cooobird.datatip.api.node.TipModifiers;
import com.cooobird.datatip.api.node.TipNode;
import com.cooobird.datatip.datagen.JsonTipContent;
import com.cooobird.datatip.internal.condition.ConditionJsonCodec;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.Locale;
import java.util.Map;

/// TipContent JSON 序列化调度器。
public final class TipContentJsonSerializer {
    private static final Gson GSON = new Gson();

    private TipContentJsonSerializer() {
    }

    public static JsonObject entry(TipContentEntry entry) {
        JsonObject json = toJson(entry.content());
        ConditionJsonCodec.append(json, ConditionJsonCodec.write(entry.conditions()));
        if (entry.shift()) json.addProperty("shift", true);
        if (entry.prepend()) json.addProperty("prepend", true);
        if (entry.shiftHint() != null) json.add("shiftHint", toJson(entry.shiftHint()));
        if (entry.scrollHint() != null) json.add("scrollHint", toJson(entry.scrollHint()));
        if (!entry.showShiftHint()) json.addProperty("showShiftHint", false);
        return json;
    }

    public static JsonObject entry(TipContent content, Map<String, ?> conditions) {
        JsonObject json = toJson(content);
        if (conditions != null && !conditions.isEmpty()) {
            ConditionJsonCodec.append(json, GSON.toJsonTree(conditions).getAsJsonObject());
        }
        return json;
    }

    public static JsonObject toJson(TipContent content) {
        if (content instanceof TipNode node) {
            JsonObject nodeJson = toJson(node.inner());
            writeModifiers(nodeJson, node.modifiers());
            if (!node.bindings().isEmpty()) {
                JsonObject bindings = nodeJson.has("bindings") ? nodeJson.getAsJsonObject("bindings") : new JsonObject();
                node.bindings().forEach(bindings::addProperty);
                nodeJson.add("bindings", bindings);
            }
            return nodeJson;
        }
        if (content instanceof LabeledContent labeled) {
            JsonObject node = toJson(labeled.body());
            if (labeled.label() instanceof LabeledContent.AutoLabel auto) {
                JsonObject label = new JsonObject();
                label.addProperty("type", "auto");
                if (auto.color() != 0xFFFFFFFF) label.addProperty("color", DatagenJsonUtils.colorToHex(auto.color()));
                node.add("label", label);
            } else {
                node.add("label", toJson(labeled.label()));
            }
            if (labeled.align() != VBoxContent.HorizontalAlign.LEFT) {
                node.addProperty("labelAlign", labeled.align().name().toLowerCase(Locale.ROOT));
            }
            if (!labeled.showLabel()) node.addProperty("showLabel", false);
            return node;
        }
        if (content instanceof PanelContent panel) {
            JsonObject node = toJson(panel.inner());
            node.add("panel", panel.style().toJson());
            return node;
        }
        if (content instanceof JsonTipContent custom) {
            JsonObject definition = custom.toJson();
            var type = definition.get("type");
            if (type == null || !type.isJsonPrimitive() || !type.getAsJsonPrimitive().isString() || type.getAsString().isBlank()) {
                throw new IllegalArgumentException("Missing content type for " + content.getClass().getName());
            }
            return definition.deepCopy();
        }
        JsonObject json = new JsonObject();

        if (content instanceof TextContent textContent) {
            TipTextJsonWriter.write(json, textContent);
        } else if (content instanceof CyclingTextContent cycling) {
            TipTextJsonWriter.writeCycling(json, cycling);
        } else if (content instanceof SpacerContent value) {
            json.addProperty("type", "spacer");
            if (value.width() != 0) json.addProperty("width", value.width());
            if (value.fillWidth()) json.addProperty("fillWidth", true);
            json.addProperty("height", value.height());
        } else if (content instanceof DividerContent value) {
            TipCommonJsonWriter.writeDivider(json, value.color(), value.thickness(), value.width(), value.marginTop(), value.marginBottom(), value.style(), value.widthMode());
        } else if (content instanceof ItemContent item) {
            TipCommonJsonWriter.writeItem(json, item);
        } else if (content instanceof ProgressContent progress) {
            TipCommonJsonWriter.writeProgress(json, progress);
        } else if (content instanceof TypewriterContent typewriter) {
            TipCommonJsonWriter.writeTypewriter(json, typewriter);
        } else if (content instanceof VBoxContent value) {
            TipLayoutJsonWriter.writeVBox(json, value.children(), value.gap(), value.padding(), value.horizontalAlign());
        } else if (content instanceof SwitchContent branch) {
            json.addProperty("type", "switch");
            json.add("cases", DatagenJsonUtils.childrenToJson(branch.children()));
        } else if (content instanceof GridContent grid) {
            TipLayoutJsonWriter.writeGrid(json, grid);
        } else if (content instanceof HBoxContent value) {
            TipLayoutJsonWriter.writeHBox(json, value.children(), value.gap(), value.padding(), value.verticalAlign(), value.equalWidth(), value.columns());
        } else if (content instanceof StackContent stack) {
            TipLayoutJsonWriter.writeStack(json, stack.children(), stack.padding(), stack.horizontalAlign(), stack.verticalAlign());
        } else if (content instanceof CarouselContent carousel) {
            TipLayoutJsonWriter.writeCarousel(json, carousel);
        } else if (content instanceof EntityContent entity) {
            TipVisualJsonWriter.writeEntity(json, entity);
        } else if (content instanceof BlockContent block) {
            TipVisualJsonWriter.writeBlock(json, block);
        } else if (content instanceof AtlasContent atlas) {
            TipVisualJsonWriter.writeAtlas(json, atlas.texturePath(), atlas.width(), atlas.height());
        } else if (content instanceof ImageContent value) {
            TipVisualJsonWriter.writeImage(json, value.texture(), value.width(), value.height(), value.u(), value.v(), value.textureWidth(), value.textureHeight());
        } else if (content instanceof ChartContent value) {
            TipChartJsonWriter.write(json, value.type(), value.entries(), value.width(), value.height(), value.title(), value.showLabels(), value.showValues(), value.titleColor(), value.labelColor(), value.valueColor(), value.zeroLineColor());
        } else {
            throw new IllegalArgumentException("No DataTip JSON writer for " + content.getClass().getName());
        }

        return json;
    }

    private static void writeModifiers(JsonObject json, TipModifiers modifiers) {
        if (modifiers.shift()) json.addProperty("shift", true);
        if (!modifiers.conditions().isEmpty()) {
            ConditionJsonCodec.append(json, ConditionJsonCodec.write(modifiers.conditions()));
        }
        writeNonZero(json, "offsetX", modifiers.offsetX());
        writeNonZero(json, "offsetY", modifiers.offsetY());
        writeNonZero(json, "offsetZ", modifiers.offsetZ());
        if (modifiers.selfAlignX() != TipModifiers.SelfAlignment.INHERIT) {
            json.addProperty("selfAlignX", enumName(modifiers.selfAlignX()));
        }
        if (modifiers.selfAlignY() != TipModifiers.VerticalAlignment.INHERIT) {
            json.addProperty("selfAlignY", enumName(modifiers.selfAlignY()));
        }
        writeMargins(json, modifiers.margins());
        writeSizeConstraints(json, modifiers.sizeConstraints());
        if (Double.compare(modifiers.scaleX(), modifiers.scaleY()) == 0
            && Double.compare(modifiers.scaleX(), 1.0) != 0) {
            json.addProperty("scale", modifiers.scaleX());
        } else {
            writeNonDefault(json, "scaleX", modifiers.scaleX(), 1.0);
            writeNonDefault(json, "scaleY", modifiers.scaleY(), 1.0);
        }
        writeNonDefault(json, "rotation", modifiers.rotation(), 0.0);
        writeNonDefault(json, "pivotX", modifiers.pivotX(), 0.5);
        writeNonDefault(json, "pivotY", modifiers.pivotY(), 0.5);
        writeNonDefault(json, "opacity", modifiers.opacity(), 1.0);
        if (modifiers.animation() != null) json.add("animation", writeAnimation(modifiers.animation()));
        if (!modifiers.visible()) json.addProperty("visible", false);
        if (modifiers.overflow() != OverflowPolicy.NONE) {
            json.addProperty("overflow", enumName(modifiers.overflow()));
        }
    }

    private static JsonObject writeAnimation(TipAnimation animation) {
        JsonObject json = new JsonObject();
        json.addProperty("duration", animation.duration());
        writeNonDefault(json, "delay", animation.delay(), 0);
        json.addProperty("easing", enumName(animation.easing()));
        json.addProperty("repeat", enumName(animation.repeat()));
        var frames = animation.keyframes();
        if (frames.size() == 2 && frames.get(0).easing() == animation.easing() && frames.get(frames.size() - 1).easing() == animation.easing()) {
            json.add("from", writePose(frames.get(0).pose()));
            json.add("to", writePose(frames.get(frames.size() - 1).pose()));
        } else {
            JsonArray array = new JsonArray();
            for (var frame : frames) {
                var entry = writePose(frame.pose());
                entry.addProperty("at", frame.at());
                if (frame.easing() != animation.easing()) entry.addProperty("easing", enumName(frame.easing()));
                array.add(entry);
            }
            json.add("keyframes", array);
        }
        return json;
    }

    private static JsonObject writePose(TipAnimation.Pose pose) {
        JsonObject json = new JsonObject();
        writeNonDefault(json, "offsetX", pose.offsetX(), 0);
        writeNonDefault(json, "offsetY", pose.offsetY(), 0);
        writeNonDefault(json, "scaleX", pose.scaleX(), 1);
        writeNonDefault(json, "scaleY", pose.scaleY(), 1);
        writeNonDefault(json, "rotation", pose.rotation(), 0);
        writeNonDefault(json, "opacity", pose.opacity(), 1);
        return json;
    }

    private static void writeMargins(JsonObject json, TipModifiers.Margins margins) {
        if (margins.equals(TipModifiers.Margins.ZERO)) return;
        if (margins.top() == margins.right()
            && margins.top() == margins.bottom()
            && margins.top() == margins.left()) {
            json.remove("marginTop");
            json.remove("marginRight");
            json.remove("marginBottom");
            json.remove("marginLeft");
            json.addProperty("margin", margins.top());
            return;
        }
        writeNonZero(json, "marginTop", margins.top());
        writeNonZero(json, "marginRight", margins.right());
        writeNonZero(json, "marginBottom", margins.bottom());
        writeNonZero(json, "marginLeft", margins.left());
    }

    private static void writeSizeConstraints(JsonObject json, TipModifiers.SizeConstraints constraints) {
        if (constraints.equals(TipModifiers.SizeConstraints.NONE)) return;
        JsonObject constraintJson = new JsonObject();
        writeNullable(constraintJson, "width", constraints.width());
        writeNullable(constraintJson, "height", constraints.height());
        writeNullable(constraintJson, "minWidth", constraints.minWidth());
        writeNullable(constraintJson, "minHeight", constraints.minHeight());
        writeNullable(constraintJson, "maxWidth", constraints.maxWidth());
        writeNullable(constraintJson, "maxHeight", constraints.maxHeight());
        json.add("constraints", constraintJson);
    }

    private static void writeNullable(JsonObject json, String property, Long value) {
        if (value != null) json.addProperty(property, value);
    }

    private static void writeNonZero(JsonObject json, String property, long value) {
        if (value != 0) json.addProperty(property, value);
    }

    private static void writeNonDefault(JsonObject json, String property, double value, double defaultValue) {
        if (Double.compare(value, defaultValue) != 0) {
            json.addProperty(property, value);
        }
    }

    private static String enumName(Enum<?> value) {
        return value.toString().toLowerCase(Locale.ROOT);
    }
}
