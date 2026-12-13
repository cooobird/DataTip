package com.cooobird.datatip.api.condition;

import com.cooobird.datatip.api.session.ItemStackFingerprint;
import com.cooobird.datatip.api.session.TooltipSession;
import com.cooobird.datatip.api.session.TooltipSessionContext;
import com.cooobird.datatip.internal.condition.BuiltInConditions;
import com.cooobird.datatip.internal.condition.ConditionCache;
import com.cooobird.datatip.internal.variable.VariablePipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/// 条件检查器。
///
/// 根据游戏状态决定是否显示 tooltip。入口保留在此类中，具体的缓存和内置条件判断拆到包内辅助类。
///
/// @author cooobird
/// @see Condition 条件记录
/// @since 1.2.0
public class ConditionChecker {
    /// 自定义条件注册表。
    private static final Map<String, CustomCondition> CUSTOM_CONDITIONS = new ConcurrentHashMap<>();
    private static final AtomicLong REVISION = new AtomicLong();

    /// 自定义条件接口。
    /// 其他 mod 可以实现此接口来注册自定义条件。
    @FunctionalInterface
    public interface CustomCondition {
        /// 检查条件是否满足。
        ///
        /// @param value  条件值
        /// @param stack  物品栈
        /// @param player 玩家
        /// @param level  世界
        /// @return true 如果条件满足
        boolean check(Object value, ItemStack stack, Player player, Level level);
    }

    /// 注册自定义条件。
    ///
    /// @param type      条件类型名
    /// @param condition 条件检查实现
    public static void registerCondition(String type, CustomCondition condition) {
        String normalizedType = normalizeType(type);
        if (CUSTOM_CONDITIONS.put(normalizedType, condition) != condition) {
            REVISION.incrementAndGet();
            clearCache();
        }
    }

    /// 注销自定义条件。内置条件不在自定义注册表中，因此不会被此方法移除。
    public static boolean unregisterCondition(String type) {
        boolean removed = CUSTOM_CONDITIONS.remove(normalizeType(type)) != null;
        if (removed) {
            REVISION.incrementAndGet();
            clearCache();
        }
        return removed;
    }

    public static long getRevision() {
        return REVISION.get();
    }

    /// 检查所有条件是否满足。
    ///
    /// @param conditions 条件列表
    /// @param stack      物品栈
    /// @return true 如果所有条件都满足
    public static boolean checkAll(List<Condition> conditions, ItemStack stack) {
        if (conditions.isEmpty()) return true;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        Level level = mc.level;

        if (player == null || level == null) return false;
        TooltipSession session = TooltipSessionContext.current();
        ItemStackFingerprint item = session != null
            ? session.dependencies().itemFingerprint()
            : ItemStackFingerprint.capture(stack);

        try {
            return matches(conditions, stack, item, player, level);
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    private static boolean matches(List<Condition> conditions, ItemStack stack, ItemStackFingerprint item,
                                   Player player, Level level) {
        for (Condition condition : conditions) {
            if (!check(condition, stack, item, player, level)) return false;
        }
        return true;
    }

    /// 清空条件缓存。
    public static void clearCache() {
        ConditionCache.clear();
    }

    private static boolean check(
        Condition condition,
        ItemStack stack,
        ItemStackFingerprint item,
        Player player,
        Level level
    ) {
        if (condition.value() instanceof Group group) {
            var branches = group.branches();
            if (condition.type().equals("not"))
                return !matches(branches.get(0), stack, item, player, level);
            boolean any = condition.type().equals("or");
            for (var branch : branches) {
                if (matches(branch, stack, item, player, level) == any) return any;
            }
            return !any;
        }
        if (condition.type().equals("expression")) {
            String resolved = VariablePipeline.resolve("{=" + condition.value() + "}", stack);
            if ("true".equalsIgnoreCase(resolved)) return true;
            if ("false".equalsIgnoreCase(resolved)) return false;
            throw new IllegalArgumentException("Expected a boolean expression");
        }
        Boolean cached = ConditionCache.get(condition, item);
        if (cached != null) return cached;
        boolean result = checkCondition(condition, stack, player, level);
        ConditionCache.put(condition, item, result);
        return result;
    }

    private static boolean checkCondition(Condition condition, ItemStack stack, Player player, Level level) {
        Boolean builtInResult = BuiltInConditions.check(condition, stack, player, level);
        if (builtInResult != null) return builtInResult;

        CustomCondition custom = CUSTOM_CONDITIONS.get(condition.type());
        if (custom == null) throw new IllegalArgumentException("Unknown condition " + condition.type());
        return custom.check(condition.value(), stack, player, level);
    }

    /// 每个分支内的条件同时满足，分支间的关系由外层条件决定。
    public record Group(List<List<Condition>> branches) {
        public Group {
            if (branches.isEmpty() || branches.stream().anyMatch(List::isEmpty)) {
                throw new IllegalArgumentException("Condition groups require nonempty branches");
            }
            branches = branches.stream().map(List::copyOf).toList();
        }
    }

    /// 条件记录。
    ///
    /// @param type  条件类型，如 "dimension"、"health"
    /// @param value 条件值
    public record Condition(String type, Object value) {
        public Condition(String type, Object value) {
            this.type = normalizeType(type);
            this.value = value;
            if (value instanceof Group group) {
                var branches = group.branches();
                switch (this.type) {
                    case "and", "or" -> {
                    }
                    case "not" -> {
                        if (branches.size() != 1) throw new IllegalArgumentException("not expects one branch");
                    }
                    default -> throw new IllegalArgumentException("Unknown condition group: " + this.type);
                }
            }
        }

        public static Condition allOf(Condition... conditions) {
            return group("and", conditions);
        }

        public static Condition anyOf(Condition... conditions) {
            return group("or", conditions);
        }

        public static Condition not(Condition condition) {
            return group("not", condition);
        }

        public static Condition expression(String expression) {
            if (expression.isBlank()) throw new IllegalArgumentException("Empty condition expression");
            return new Condition("expression", expression);
        }

        private static Condition group(String type, Condition... conditions) {
            return new Condition(type, new Group(Arrays.stream(conditions).map(List::of).toList()));
        }
    }

    private static String normalizeType(String type) {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("Condition type must not be blank");
        }
        return type.trim().toLowerCase(Locale.ROOT);
    }
}
