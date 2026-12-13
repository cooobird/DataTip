package com.cooobird.datatip.event;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.TipContentEntry;
import com.cooobird.datatip.api.TipEventManager;
import com.cooobird.datatip.api.component.ScrollHintTooltipComponent;
import com.cooobird.datatip.api.component.TipContentTooltipComponent;
import com.cooobird.datatip.api.component.TooltipViewportBudget;
import com.cooobird.datatip.api.content.VBoxContent;
import com.cooobird.datatip.api.node.TipNode;
import com.cooobird.datatip.api.session.TooltipHit;
import com.cooobird.datatip.api.session.TooltipInvalidation;
import com.cooobird.datatip.config.DatatipConfig;
import com.mojang.datafixers.util.Either;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/// Tooltip 元素插入工具。
final class TipTooltipElements {
    private static final Object PREPEND_SCROLL_KEY = new Object();
    private static final Object NORMAL_SCROLL_KEY = new Object();

    private final List<Either<FormattedText, TooltipComponent>> body;

    TipTooltipElements(RenderTooltipEvent.GatherComponents event) {
        var elements = event.getTooltipElements();
        int end = findBodyEnd(elements, event.getItemStack());
        // 视图直接写回事件列表，所有追加操作共享正文末尾，页脚保持原序。
        body = elements.subList(0, end);
    }

    private static int findBodyEnd(List<Either<FormattedText, TooltipComponent>> elements, ItemStack stack) {
        if (elements.size() <= 1) return elements.size();
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String itemId = id.toString();
        String namespace = id.getNamespace();
        String modName = ModList.get().getModContainerById(namespace)
            .map(mod -> mod.getModInfo().getDisplayName()).orElse(namespace);

        int end = elements.size();
        for (int i = elements.size() - 1; i > 0; i--) {
            FormattedText line = elements.get(i).left().orElse(null);
            if (line == null) continue;
            if (line instanceof Component component
                && component.getContents() instanceof TranslatableContents translation
                && translation.getKey().equals("item.components")) {
                end = i;
                continue;
            }
            String text = line.getString().strip();
            if (text.equals(itemId)) {
                // 原版在受损物品的注册名上一行显示耐久度。
                var previous = elements.get(i - 1).left().orElse(null);
                if (i > 1 && previous instanceof Component component
                    && component.getContents() instanceof TranslatableContents translation
                    && translation.getKey().equals("item.durability")) return i - 1;
                return i;
            }
            if (i == end - 1 && (text.equalsIgnoreCase(namespace) || text.equalsIgnoreCase(modName))) {
                end = i;
            }
        }
        return end;
    }

    @Nullable
    TooltipViewportBudget insertContentEntries(
        RenderTooltipEvent.GatherComponents event,
        List<TipContentEntry> entries,
        TooltipHit hit,
        boolean shiftDown
    ) {
        List<TipContent> prependContents = new ArrayList<>();
        List<TipContent> normalContents = new ArrayList<>();
        collectVisibleContents(entries, shiftDown, hit.stackSnapshot(), prependContents, normalContents);
        // Gather 阶段原版尚未换行，先按原版背景外扩保留边界；
        // 最终预算会在 Pre 阶段按真实组件高度覆盖。
        TooltipViewportBudget budget = TooltipViewportBudget.forScreen(
            event.getScreenWidth(),
            event.getScreenHeight()
        );
        insertPrependContents(prependContents, hit, budget);
        appendNormalContents(normalContents, hit, budget);
        return prependContents.isEmpty() && normalContents.isEmpty()
            ? null
            : budget;
    }

    void appendShiftHint(
        List<TipContentEntry> entries,
        boolean shiftDown,
        KeyMapping showTipKey,
        TooltipHit hit
    ) {
        ShiftHintSelection selection = ShiftHintSelection.select(entries, shiftDown, hit.stackSnapshot());
        if (selection.visible()) {
            addShiftHint(selection.custom(), showTipKey, hit,
                selection.insertionIndex(body.size()));
        }
    }

    private void addShiftHint(
        @Nullable TipContent custom,
        KeyMapping showTipKey,
        TooltipHit hit,
        int insertionIndex
    ) {
        if (custom != null) {
            body.add(insertionIndex, Either.right(
                new TipContentTooltipComponent(custom, hit.stackSnapshot(), hit)
            ));
            return;
        }
        Component hint = Component.translatable(
            "tooltip.datatip.hold_shift",
            showTipKey.getTranslatedKeyMessage()
        ).withStyle(style -> style
            .withColor(DatatipConfig.shiftHintColor())
            .withItalic(true));
        body.add(insertionIndex, Either.left(hint));
    }

    private static void collectVisibleContents(
        List<TipContentEntry> entries,
        boolean shiftDown,
        ItemStack stack,
        List<TipContent> prependContents,
        List<TipContent> normalContents
    ) {
        for (TipContentEntry entry : entries) {
            if (entry.shift() && !shiftDown) continue;
            if (entry.content() instanceof TipNode node && !node.visible(stack)) continue;

            if (entry.prepend()) {
                prependContents.add(entry.content());
            } else {
                normalContents.add(entry.content());
            }
        }
    }

    private void insertPrependContents(
        List<TipContent> prependContents,
        TooltipHit hit,
        TooltipViewportBudget budget
    ) {
        if (prependContents.isEmpty()) return;
        TipContent content = group(prependContents, hit, PREPEND_SCROLL_KEY);
        body.add(
            Math.min(1, body.size()),
            Either.right(prepareComponent(content, hit, budget, PREPEND_SCROLL_KEY))
        );
    }

    private void appendNormalContents(
        List<TipContent> normalContents,
        TooltipHit hit,
        TooltipViewportBudget budget
    ) {
        if (normalContents.isEmpty()) return;
        TipContent content = group(normalContents, hit, NORMAL_SCROLL_KEY);
        body.add(Either.right(prepareComponent(content, hit, budget, NORMAL_SCROLL_KEY)));
    }

    private static TipContent group(List<TipContent> contents, TooltipHit hit, Object slot) {
        if (contents.size() == 1) return contents.getFirst();
        VBoxContent cached = hit.session().cached(TooltipInvalidation.LAYOUT, slot, VBoxContent.class);
        if (cached != null && sameChildren(cached.children(), contents)) return cached;
        VBoxContent group = new VBoxContent(contents, 0, 0, VBoxContent.HorizontalAlign.LEFT);
        hit.session().cache(TooltipInvalidation.LAYOUT, slot, group);
        return group;
    }

    private static boolean sameChildren(List<TipContent> previous, List<TipContent> current) {
        if (previous.size() != current.size()) return false;
        for (int i = 0; i < current.size(); i++) {
            if (previous.get(i) != current.get(i)) return false;
        }
        return true;
    }

    private static TipContentTooltipComponent prepareComponent(
        TipContent content,
        TooltipHit hit,
        TooltipViewportBudget budget,
        Object scrollKey
    ) {
        return new TipContentTooltipComponent(content, hit.stackSnapshot(), hit, budget, scrollKey);
    }

    static List<Component> collectExtraLines(ItemStack stack) {
        TipEventManager.AppendLinesEvent appendEvent = TipEventManager.fireAppendLines(stack);
        ArrayList<Component> result = new ArrayList<>();
        for (String line : appendEvent.getLines()) {
            result.add(Component.literal(line));
        }
        return List.copyOf(result);
    }

    void appendExtraLines(List<Component> lines) {
        for (Component line : lines) {
            body.add(Either.left(line));
        }
    }

    void appendScrollHint(
        @Nullable TooltipViewportBudget budget,
        KeyMapping scrollKey,
        List<TipContentEntry> entries,
        TooltipHit hit
    ) {
        if (budget == null) return;
        TipContent custom = firstScrollHint(entries);
        body.add(
            Either.right(custom != null
                ? new ScrollHintTooltipComponent(budget, custom, hit)
                : new ScrollHintTooltipComponent(
                budget,
                scrollKey.getTranslatedKeyMessage()
            ))
        );
    }

    @Nullable
    private static TipContent firstScrollHint(List<TipContentEntry> entries) {
        for (TipContentEntry entry : entries) {
            TipContent hint = entry.scrollHint();
            if (hint != null) return hint;
        }
        return null;
    }
}
