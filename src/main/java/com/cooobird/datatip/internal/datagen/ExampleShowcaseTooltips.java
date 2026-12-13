package com.cooobird.datatip.internal.datagen;

import com.cooobird.datatip.api.TipContentEntry;
import com.cooobird.datatip.api.content.VBoxContent.HorizontalAlign;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.List;

import static com.cooobird.datatip.datagen.TipContentBuilder.*;

/// 使用 TipContentBuilder 覆盖全部内容类型及代表性布局、文本和动画组合。
public final class ExampleShowcaseTooltips {
    private ExampleShowcaseTooltips() {
    }

    public static JsonObject create() {
        JsonObject root = new JsonObject();

        root.add("minecraft:diamond", toJson(vbox(vboxOptions().gap(3).padding(2).align("center"),
            langText(languages("DataTip 全内容展示", "DataTip Complete Showcase"), textOptions().color("aqua").bold(true)),
            text("Bold · Italic · Underline · Strike", textOptions().color("white").bold(true).italic(true).underlined(true).strikethrough(true)),
            text("Custom font", "gray", "minecraft:uniform"),
            divider(dividerOptions().color("#35C9E8").thickness(2).width(160)
                .marginTop(1).marginBottom(1).style("solid").widthMode("fixed")),
            hbox(hboxOptions().gap(7).padding(1).align("center"),
                modifiers(labeled(item("minecraft:diamond", itemOptions().count(16).size(32)), langText(languages("物品渲染", "Item rendering"), "#55FFFF")), modifierOptions().offsetX(1).offsetY(1)),
                vbox(1,
                    langText(languages("名称：{item_name}", "Name: {item_name}"), "white"),
                    text("ID: {item_id}", textOptions().color("gray").italic(true)),
                    text("Count: {count}/{max_stack_size}", "yellow")
                )
            ),
            labeled(progress(0.78f, 160, progressOptions().height(7).colorFg("#35E8A0").colorBg("#252A34")
                    .colorFgLight("#B8FFE2").colorBgDark("#11151B").style("gradient").animSpeed(0)),
                langText(languages("渐变 · 居中", "Gradient · Center"), "white"), HorizontalAlign.CENTER),
            modifiers(atlas("minecraft:diamond", 16), modifierOptions().selfAlignX("center")),
            modifiers(text("Right aligned", "dark_gray"), modifierOptions().selfAlignX("right")),
            text("按住 Shift / Hold Shift", textOptions().color("green").shift(true))
        )));

        root.add("minecraft:diamond_sword", entry(TipContentEntry.prepended(vbox(2,
            langText(languages("数据组件变量", "Data component variables"), textOptions().color("yellow").bold(true)),
            text("Name: {component:custom_name}", "white"),
            text("Damage: {component:damage}/{component:max_damage}", "gray"),
            text("Quality: {custom_data:quality}", "gold")
        ))));

        root.add("minecraft:diamond_pickaxe", toJson(vbox(3,
            labeled(progress(0.25f, 150, progressOptions().height(6).colorFg("#55FF55").colorBg("#222222")
                    .colorFgLight("#88FF88").colorBgDark("#111111").style("flat").animSpeed(0)),
                langText(languages("平面 · 左", "Flat · Left"), "white"), HorizontalAlign.LEFT),
            labeled(progress(0.5f, 150, progressOptions().height(6).colorFg("#55FF55").colorBg("#222222")
                    .colorFgLight("#88FF88").colorBgDark("#111111").style("gradient").animSpeed(0)),
                langText(languages("渐变 · 居中", "Gradient · Center"), "white"), HorizontalAlign.CENTER),
            labeled(progress(0.75f, 150, progressOptions().height(6).colorFg("#55FF55").colorBg("#222222")
                    .colorFgLight("#88FF88").colorBgDark("#111111").style("segmented").animSpeed(0)),
                langText(languages("分段 · 右", "Segmented · Right"), "white"), HorizontalAlign.RIGHT),
            labeled(progress(0.9f, 150, progressOptions().height(6).colorFg("#55FFFF").colorBg("#222222")
                    .colorFgLight("#DDFFFF").colorBgDark("#111111").style("animated").animSpeed(2)),
                langText(languages("流光动画", "Animated"), "white"), HorizontalAlign.CENTER)
        )));

        root.add("minecraft:clock", toJson(carousel(4, "fade",
            langText(languages("Fade · 文本", "Fade · Text"), textOptions().color("gold").bold(true)),
            labeled(item("minecraft:clock", itemOptions().count(1).size(28).showCount(false).showDurability(false)), langText(languages("Fade · 物品", "Fade · Item"), "#FFAA00")),
            modifiers(image("minecraft:textures/item/clock_00.png", 16, 16), modifierOptions().scale(1.5f)),
            labeled(block("minecraft:redstone_block", 34, modelOptions().rotationSpeed(1.2f).autoRotate(true)), langText(languages("Fade · 方块", "Fade · Block"), "white"))
        )));

        root.add("minecraft:compass", toJson(carousel(4, "slide",
            modifiers(labeled(entity("minecraft:pig", 38, modelOptions().rotationSpeed(-1.5f).autoRotate(true)), langText(languages("Slide · 实体", "Slide · Entity"), "white")), modifierOptions().offsetY(2)),
            modifiers(labeled(atlas("minecraft:compass", 32), langText(languages("Slide · 图集", "Slide · Atlas"), "white")), modifierOptions().offsetX(2))
        )));

        root.add("minecraft:recovery_compass", toJson(carousel(4, "none",
            text("None · Frame A", "aqua"),
            labeled(block("minecraft:iron_block", 30, modelOptions().rotationSpeed(0.0f).autoRotate(false)), langText(languages("静止方块", "Static block"), "white"))
        )));

        root.add("minecraft:enchanted_book", toJson(typewriter(
            languageLines(List.of("多语言打字机", "循环、样式与行高"),
                List.of("Localized typewriter", "Loop, style and line height")),
            typewriterOptions().charsPerSecond(8).pauseSeconds(2).loop(true).color("light_purple")
                .font("minecraft:uniform").bold(true).italic(true).underlined(true).align("center").shadow(false).lineHeight(14)
        )));

        root.add("minecraft:honeycomb", toJson(cycleText(
            langText(languages("整段循环变色", "Whole-text color cycle"), textOptions().color("white").bold(true)),
            cycleTextOptions().cycleSeconds(3.0).transition("smooth")
                .colors("red", "gold", "yellow", "green", "aqua", "light_purple")
        )));

        JsonObject customHints = toJson(vbox(2,
            text("JSON newline A\\nJSON newline B", "white"),
            text("Only this row is folded", textOptions().color("aqua").shift(true))
        ));
        customHints.add("shiftHint", customShiftHint());
        customHints.add("scrollHint", customScrollHint());
        root.add("minecraft:book", customHints);

        root.add("minecraft:emerald", toJson(chart("bar", 150, 48,
            chartOptions().title(languages("柱状图", "Bar chart")).showLabels(true).showValues(true)
                .titleColor("#55FFFF").labelColor("#AAAAAA").valueColor("#FFFFFF").zeroLineColor("#888888"),
            chartEntry(languages("数量", "Count"), "{count}", "#55FF55"),
            chartEntry("Fixed", 18, "#55FFFF")
        )));

        root.add("minecraft:ender_eye", toJson(chart("pie", 96, 96,
            chartOptions().title(languages("饼图", "Pie chart")).showLabels(true).showValues(false)
                .titleColor("#FFFFFF").labelColor("#AAAAAA").valueColor("#FFFFFF").zeroLineColor("#888888"),
            chartEntry("A", 55, "#55FF55"), chartEntry("B", 30, "#FF5555"),
            chartEntry("C", 15, "#AA55FF")
        )));

        root.add("minecraft:wheat_seeds", toJson(chart("line", 150, 52,
            chartOptions().title(languages("折线图", "Line chart")).showLabels(false).showValues(true)
                .titleColor("#FFFFFF").labelColor("#AAAAAA").valueColor("#FFFFFF").zeroLineColor("#888888"),
            chartEntry("1", 4, "#55FF55"), chartEntry("2", 12, "#55FFFF"),
            chartEntry("3", 8, "#FFAA00")
        )));

        root.add("minecraft:brick", toJson(vbox(2,
            divider(dividerOptions().color("#FF5555").width(0).marginTop(1).marginBottom(1).style("solid").widthMode("fill")),
            divider(dividerOptions().color("#55FF55").width(120).marginTop(1).marginBottom(1).style("dashed").widthMode("fixed")),
            divider(dividerOptions().color("#55FFFF").width(80).marginTop(1).marginBottom(1).style("dotted").widthMode("centered")),
            spacer(8), rightAligned("Spacer: 8px", "gray")
        )));

        root.add("minecraft:filled_map", toJson(modifiers(image(
            "minecraft:textures/map/map_background.png", 64, 64,
            imageOptions().textureWidth(128).textureHeight(128)), modifierOptions().scale(0.75f).offsetX(2).offsetY(2))));
        root.add("minecraft:nether_star", toJson(stack(stackOptions().padding(2).horizontalAlign("center").verticalAlign("center"),
            modifiers(block("minecraft:obsidian", 42), modifierOptions().selfAlignX("center").offsetZ(-20)),
            modifiers(item("minecraft:nether_star"), modifierOptions().selfAlignX("center")),
            modifiers(translate("datatip.example.stack_foreground"), modifierOptions().selfAlignX("center").offsetZ(20).shift(true))
        )));
        root.add("#minecraft:swords", toJson(langText(languages("标签匹配", "Tag match"), "aqua")));
        root.add("minecraft:*_axe", toJson(langText(languages("通配符匹配", "Wildcard match"), "yellow")));
        return root;
    }

    private static JsonObject customShiftHint() {
        JsonObject hint = new JsonObject();
        hint.addProperty("type", "vbox");
        hint.addProperty("gap", 1);
        JsonArray children = new JsonArray();
        children.add(toJson(divider("#55FFFF", "dashed")));
        children.add(keyHint("tooltip.datatip.hold_shift", "key.datatip.show_tip"));
        hint.add("children", children);
        return hint;
    }

    private static JsonObject customScrollHint() {
        return keyHint("tooltip.datatip.scroll_hint", "key.datatip.scroll_tooltip");
    }

    private static JsonObject keyHint(String translation, String keybind) {
        JsonObject text = new JsonObject();
        text.addProperty("type", "cycle_text");
        text.addProperty("translate", translation);
        JsonArray arguments = new JsonArray();
        JsonObject key = new JsonObject();
        key.addProperty("keybind", keybind);
        arguments.add(key);
        text.add("with", arguments);
        JsonArray colors = new JsonArray();
        colors.add("aqua");
        colors.add("light_purple");
        text.add("colors", colors);
        text.addProperty("cycleSeconds", 2);
        return text;
    }
}
