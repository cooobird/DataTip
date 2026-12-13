package com.cooobird.datatip.internal.loader;

import com.cooobird.datatip.api.*;
import com.cooobird.datatip.api.content.LabeledContent;
import com.cooobird.datatip.api.content.PanelContent;
import com.cooobird.datatip.api.node.BindableContent;
import com.cooobird.datatip.api.node.TipModifiers;
import com.cooobird.datatip.api.node.TipNode;
import com.cooobird.datatip.api.theme.PanelStyle;
import com.cooobird.datatip.internal.legacy.LabelFormat;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/// 按子节点优先的顺序组装组件，统一应用主题、面板、修饰符和绑定。
public final class TipTreeParser {
    private TipTreeParser() {
    }

    @Nullable
    public static TipContent parse(JsonObject json, ParseContext context) {
        ContentParser parser = resolveParser(json, context);
        if (parser == null) return null;
        ArrayDeque<ParseFrame> work = new ArrayDeque<>();
        Set<String> inheritedLabels = new HashSet<>();
        work.push(new ParseFrame(context.forNode(json), json, parser, inheritedLabels));
        while (true) {
            ParseFrame frame = work.peek();
            if (frame.children.hasNext()) {
                JsonElement element = frame.children.next();
                ParseContext path = frame.scope.at(frame.label != null ? "label" : frame.childKey + "[" + frame.index++ + "]");
                if (!element.isJsonObject()) {
                    path.addWarning("Expected a component object");
                    continue;
                }
                JsonObject child = element.getAsJsonObject();
                ContentParser childParser = resolveParser(child, path);
                if (childParser == null) continue;
                work.push(new ParseFrame(path.forNode(child), child, childParser, inheritedLabels));
                continue;
            }
            work.pop();
            if (frame.inheritedLabel != null) inheritedLabels.remove(frame.inheritedLabel);
            TipContent result = parseNode(frame);
            if (work.isEmpty()) return result;
            work.peek().add(result);
        }
    }

    @Nullable
    private static ContentParser resolveParser(JsonObject json, ParseContext context) {
        if (!json.has("type")) {
            context.addWarning("JSON object missing 'type' field");
            return null;
        }

        JsonElement element = json.get("type");
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString() || element.getAsString().isBlank()) {
            context.addWarning("Expected a nonempty string for 'type'");
            return null;
        }
        String type = element.getAsString();
        ContentParser parser = TipContentRegistry.getParser(type);
        if (parser == null) {
            context.addWarning("Unknown content type: '" + type + "'");
            return null;
        }

        return parser;
    }

    @Nullable
    private static TipContent parseNode(ParseFrame frame) {
        JsonObject json = frame.source;
        ParseContext context = frame.scope;
        ContentParser parser = frame.parser;
        String type = json.get("type").getAsString();
        try {
            Map<String, String> bindings = context.bindings(json);
            LabelDefinition label = frame.label;
            if (label != null && label.child() != null && frame.parsed.isEmpty()) label = null;
            if (LabelFormat.supports(json) && !bindings.isEmpty()) {
                boolean removeColor = bindings.containsKey("labelColor") && (label == null || label.child() != null);
                boolean removeVisibility = bindings.containsKey("showLabel") && label == null;
                if (removeColor || removeVisibility) {
                    bindings = new HashMap<>(bindings);
                    if (removeColor) bindings.remove("labelColor");
                    if (removeVisibility) bindings.remove("showLabel");
                }
            }
            if (json.has("bindings") || label != null) {
                JsonObject definition = new JsonObject();
                for (var field : json.entrySet()) {
                    String key = field.getKey();
                    if (key.equals("bindings") || label != null && (key.equals("label") || key.equals("showLabel")))
                        continue;
                    definition.add(key, field.getValue());
                }
                json = definition;
            }
            TipModifiers modifiers = TipModifierParser.parse(json, parser.defaultMargins());
            TipContent content = parser instanceof ContainerParser<?> container
                ? container.assemble(json, context, frame.parsed)
                : parser.parse(json, context);
            if (content == null) {
                context.addWarning("Parser returned null for type: '" + type + "'");
                return null;
            }

            if (label != null && content instanceof BindableContent body) {
                if (label.child() == null) {
                    content = LabeledContent.automatic(body, label.color(), label.visible(), label.align());
                } else {
                    content = new LabeledContent(body, frame.parsed.getFirst(), label.visible(), label.align());
                }
            }
            if (json.has("panel")) {
                try {
                    content = new PanelContent(content, PanelStyle.parse(json.getAsJsonObject("panel")));
                } catch (RuntimeException e) {
                    context.addWarning("Ignored invalid panel on " + type + ": " + e.getMessage());
                }
            }
            return bindings.isEmpty() ? TipNode.wrap(content, modifiers) : new TipNode(content, modifiers, bindings);
        } catch (Exception e) {
            context.addWarning("Failed to parse type '" + type + "': " + e.getMessage());
            return null;
        }
    }

    /// 使用显式堆栈做后序解析，内置和扩展容器共享同一条路径。
    private static final class ParseFrame {
        private final ParseContext scope;
        private final JsonObject source;
        private final ContentParser parser;
        private final String childKey;
        private final LabelDefinition label;
        private final String inheritedLabel;
        private int index;
        private final Iterator<JsonElement> children;
        private final List<TipContent> parsed;

        private ParseFrame(ParseContext scope, JsonObject source, ContentParser parser, Set<String> inheritedLabels) {
            this.scope = scope;
            this.source = LabelFormat.normalize(scope.applyStyle(source));
            this.parser = parser;
            if (parser instanceof ContainerParser<?> container) {
                parsed = new ArrayList<>();
                label = null;
                inheritedLabel = null;
                childKey = container.childKey();
                JsonArray elements = scope.getArray(source, childKey);
                children = elements == null ? Collections.emptyIterator() : elements.iterator();
            } else {
                childKey = "label";
                LabelDefinition definition = LabelDefinition.read(this.source, scope);
                // 主题可能为物品配置一个也包含物品的标签，只阻断当前路径上的循环继承。
                if (definition != null && definition.child() != null && !source.has("label")) {
                    String type = source.get("type").getAsString().trim().toLowerCase(Locale.ROOT);
                    if (inheritedLabels.add(type)) {
                        inheritedLabel = type;
                    } else {
                        scope.at("label").addWarning("Skipped recursive theme label for " + type);
                        inheritedLabel = null;
                        definition = null;
                    }
                } else {
                    inheritedLabel = null;
                }
                label = definition;
                JsonElement child = label == null ? null : label.child();
                parsed = child != null ? new ArrayList<>(1) : List.of();
                children = child != null ? Collections.singleton(child).iterator() : Collections.emptyIterator();
            }
        }

        private void add(@Nullable TipContent child) {
            if (child != null) parsed.add(child);
        }
    }
}
