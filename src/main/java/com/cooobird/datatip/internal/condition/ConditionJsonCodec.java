package com.cooobird.datatip.internal.condition;

import com.cooobird.datatip.api.condition.ConditionChecker;
import com.cooobird.datatip.api.condition.ConditionChecker.Group;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.*;

/// 条件对象与 JSON 之间的共享转换器。
public final class ConditionJsonCodec {
    private static final Gson GSON = new Gson();

    private ConditionJsonCodec() {
    }

    public static List<ConditionChecker.Condition> parse(JsonObject owner) {
        if (!owner.has("conditions") || owner.get("conditions").isJsonNull()) {
            return List.of();
        }
        JsonElement element = owner.get("conditions");
        if (!element.isJsonObject()) {
            throw new IllegalArgumentException("Property 'conditions' must be an object");
        }
        return parseObject(element.getAsJsonObject(), 0);
    }

    private static List<ConditionChecker.Condition> parseObject(JsonObject object, int depth) {
        if (depth > 64) throw new IllegalArgumentException("Conditions exceed 64 nested groups");
        List<ConditionChecker.Condition> conditions = new ArrayList<>();
        for (var entry : object.entrySet()) {
            String key = entry.getKey().trim().toLowerCase(Locale.ROOT);
            JsonElement value = entry.getValue();
            Object parsed = switch (key) {
                case "and", "or" -> {
                    if (!value.isJsonArray() || value.getAsJsonArray().isEmpty()) {
                        throw new IllegalArgumentException(key + " requires a nonempty array of condition objects");
                    }
                    List<List<ConditionChecker.Condition>> branches = new ArrayList<>();
                    for (JsonElement child : value.getAsJsonArray()) branches.add(branch(child, depth));
                    yield new Group(branches);
                }
                case "not" -> new Group(List.of(branch(value, depth)));
                case "expression" -> {
                    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString() || value.getAsString().isBlank()) {
                        throw new IllegalArgumentException("Expected a nonempty condition expression");
                    }
                    yield value.getAsString();
                }
                default -> parseValue(value);
            };
            conditions.add(new ConditionChecker.Condition(key, parsed));
        }
        return List.copyOf(conditions);
    }

    private static List<ConditionChecker.Condition> branch(JsonElement value, int depth) {
        if (!value.isJsonObject() || value.getAsJsonObject().size() == 0) {
            throw new IllegalArgumentException("Expected a nonempty condition object");
        }
        return parseObject(value.getAsJsonObject(), depth + 1);
    }

    /// 追加条目条件时保留节点原有条件。
    public static void append(JsonObject owner, JsonObject additional) {
        if (additional.size() == 0) return;
        if (!owner.has("conditions")) {
            owner.add("conditions", additional);
            return;
        }
        JsonArray branches = new JsonArray();
        branches.add(owner.get("conditions"));
        branches.add(additional);
        owner.add("conditions", conjunction(branches));
    }

    private static JsonObject conjunction(JsonArray branches) {
        JsonObject combined = new JsonObject();
        combined.add("and", branches);
        return combined;
    }

    public static JsonObject write(List<ConditionChecker.Condition> conditions) {
        JsonObject result = new JsonObject();
        for (var condition : conditions) {
            if (result.has(condition.type())) {
                JsonArray branches = new JsonArray(conditions.size());
                for (var child : conditions) branches.add(write(List.of(child)));
                return conjunction(branches);
            }
            if (condition.value() instanceof Group group) {
                var branches = group.branches();
                if (condition.type().equals("not")) {
                    result.add("not", write(branches.get(0)));
                } else {
                    JsonArray children = new JsonArray();
                    for (var branch : branches) children.add(write(branch));
                    result.add(condition.type(), children);
                }
            } else {
                result.add(condition.type(), GSON.toJsonTree(condition.value()));
            }
        }
        return result;
    }

    private static Object parseValue(JsonElement element) {
        Object root = emptyValue(element);
        if (!element.isJsonArray() && !element.isJsonObject()) {
            return root;
        }

        ArrayDeque<ValueFrame> work = new ArrayDeque<>();
        work.push(new ValueFrame(element, root));
        while (!work.isEmpty()) {
            ValueFrame frame = work.pop();
            if (frame.source().isJsonArray()) {
                @SuppressWarnings("unchecked")
                List<Object> destination = (List<Object>) frame.destination();
                for (JsonElement child : frame.source().getAsJsonArray()) {
                    Object converted = emptyValue(child);
                    destination.add(converted);
                    if (child.isJsonArray() || child.isJsonObject()) {
                        work.push(new ValueFrame(child, converted));
                    }
                }
                continue;
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> destination = (Map<String, Object>) frame.destination();
            for (var entry : frame.source().getAsJsonObject().entrySet()) {
                Object converted = emptyValue(entry.getValue());
                destination.put(entry.getKey(), converted);
                if (entry.getValue().isJsonArray()
                    || entry.getValue().isJsonObject()) {
                    work.push(new ValueFrame(entry.getValue(), converted));
                }
            }
        }
        return root;
    }

    private static Object emptyValue(JsonElement element) {
        if (element.isJsonPrimitive()) {
            var primitive = element.getAsJsonPrimitive();
            if (primitive.isBoolean()) return primitive.getAsBoolean();
            if (primitive.isNumber()) return primitive.getAsNumber();
            return primitive.getAsString();
        }
        if (element.isJsonArray()) return new ArrayList<>();
        if (element.isJsonObject()) {
            return new LinkedHashMap<String, Object>();
        }
        return null;
    }

    private record ValueFrame(JsonElement source, Object destination) {
    }
}
