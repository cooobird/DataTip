package com.cooobird.datatip.datagen;

import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.TipContentEntry;
import com.cooobird.datatip.api.content.*;
import com.cooobird.datatip.api.node.BindableContent;
import com.cooobird.datatip.api.node.TipModifiers;
import com.cooobird.datatip.api.node.TipNode;
import com.cooobird.datatip.api.text.LocalizedText;
import com.cooobird.datatip.internal.datagen.factory.*;
import com.cooobird.datatip.internal.datagen.json.TipContentJsonSerializer;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.Map;

/// 运行时内容与 Datagen 共用的构建入口。
/// 同一组件的快捷方法、可复用选项和完整参数重载放在一起。
///
/// @author cooobird
/// @since 1.2.0
public final class TipContentBuilder {
    private TipContentBuilder() {
    }

    // 文本与本地化
    public static TextOptions textOptions() {
        return new TextOptions();
    }

    public static TextContent text(String text) {
        return TipTextContentFactory.text(text);
    }

    public static TextContent text(String text, String color) {
        return TipTextContentFactory.text(text, color);
    }

    public static TextContent text(String text, TextOptions options) {
        return options.apply(text(text));
    }

    public static TextContent text(String text, String color, String font) {
        return TipTextContentFactory.text(text, color, font);
    }

    public static TextContent translate(String key) {
        return TextContent.of(Component.translatable(key));
    }

    public static TextContent translate(String key, String color) {
        return translate(key, textOptions().color(color));
    }

    public static TextContent translate(String key, TextOptions options) {
        return options.apply(translate(key));
    }

    public static TextContent langText(Map<String, String> langText) {
        return TipTextContentFactory.langText(langText);
    }

    public static TextContent langText(Map<String, String> langText, String color) {
        return TipTextContentFactory.langText(langText, color);
    }

    public static TextContent langText(Map<String, String> langText, TextOptions options) {
        return options.apply(langText(langText));
    }

    public static TextContent langText(Map<String, String> langText, String color, String font) {
        return TipTextContentFactory.langText(langText, color, font);
    }

    public static TextContent langStyledText(Map<String, BaseTextContent.LangStyle> langText, TextOptions options) {
        return options.apply(TextContent.ofLangStyled(langText));
    }

    public static TextContent centered(String text) {
        return TipTextContentFactory.centered(text);
    }

    public static TextContent centered(String text, String color) {
        return TipTextContentFactory.centered(text, color);
    }

    public static TextContent centered(String text, TextOptions options) {
        return options.apply(centered(text));
    }

    public static TextContent rightAligned(String text) {
        return TipTextContentFactory.rightAligned(text);
    }

    public static TextContent rightAligned(String text, String color) {
        return TipTextContentFactory.rightAligned(text, color);
    }

    public static TextContent rightAligned(String text, TextOptions options) {
        return options.apply(rightAligned(text));
    }

    public static Map<String, String> languages(String zhCn, String enUs) {
        return Map.of("zh_cn", zhCn, "en_us", enUs);
    }

    public static Map<String, List<String>> languageLines(List<String> zhCn, List<String> enUs) {
        return Map.of("zh_cn", List.copyOf(zhCn), "en_us", List.copyOf(enUs));
    }

    // 文字动画
    public static CycleTextOptions cycleTextOptions() {
        return new CycleTextOptions();
    }

    public static CyclingTextContent cycleText(TextContent text, CycleTextOptions options) {
        return options.apply(new CyclingTextContent(text, List.of(text.color()), 2.0,
            CyclingTextContent.Transition.SMOOTH, 0.0));
    }

    public static TypewriterOptions typewriterOptions() {
        return new TypewriterOptions();
    }

    public static TypewriterContent typewriter(String... lines) {
        return TipCommonContentFactory.typewriter(lines);
    }

    public static TypewriterContent typewriter(int color, String... lines) {
        return TipCommonContentFactory.typewriter(color, lines);
    }

    public static TypewriterContent typewriter(int color, String font, String... lines) {
        return TipCommonContentFactory.typewriter(color, font, lines);
    }

    public static TypewriterContent typewriter(TypewriterOptions options, String... lines) {
        return options.apply(typewriter(lines));
    }

    public static TypewriterContent typewriter(Map<String, List<String>> lines, TypewriterOptions options) {
        return options.apply(new TypewriterContent(null, lines, null, 2, 1, false, TextAppearance.defaults()));
    }

    public static TypewriterContent typewriterStyled(Map<String, List<BaseTextContent.LangStyle>> lines,
                                                     TypewriterOptions options) {
        return options.apply(new TypewriterContent(null, null, lines, 2, 1, false, TextAppearance.defaults()));
    }

    // 间距、分隔线和进度条
    public static SpacerOptions spacerOptions() {
        return new SpacerOptions();
    }

    public static SpacerContent spacer(int height) {
        return TipCommonContentFactory.spacer(height);
    }

    public static SpacerContent spacer(int height, SpacerOptions options) {
        return options.apply(spacer(height));
    }

    public static DividerOptions dividerOptions() {
        return new DividerOptions();
    }

    public static DividerContent divider() {
        return TipCommonContentFactory.divider();
    }

    public static DividerContent divider(String color) {
        return TipCommonContentFactory.divider(color);
    }

    public static DividerContent divider(DividerOptions options) {
        return options.apply(divider());
    }

    public static DividerContent divider(String color, String style) {
        return TipCommonContentFactory.divider(color, style);
    }

    public static ProgressOptions progressOptions() {
        return new ProgressOptions();
    }

    public static ProgressContent progress(float progress, int width) {
        return TipCommonContentFactory.progress(progress, width);
    }

    public static ProgressContent progress(float progress, int width, ProgressOptions options) {
        return options.apply(progress(progress, width));
    }

    // 布局与对齐
    public static VBoxOptions vboxOptions() {
        return new VBoxOptions();
    }

    public static VBoxContent vbox(TipContent... children) {
        return TipLayoutContentFactory.vbox(children);
    }

    public static VBoxContent vbox(int gap, TipContent... children) {
        return TipLayoutContentFactory.vbox(gap, children);
    }

    public static VBoxContent vbox(VBoxOptions options, TipContent... children) {
        return options.build(children);
    }

    public static SwitchContent switchOf(TipContent... cases) {
        return new SwitchContent(List.of(cases));
    }

    public static GridOptions gridOptions() {
        return new GridOptions();
    }

    public static GridContent grid(int columns, TipContent... children) {
        return gridOptions().columns(columns).build(children);
    }

    public static GridContent grid(GridOptions options, TipContent... children) {
        return options.build(children);
    }

    public static HBoxOptions hboxOptions() {
        return new HBoxOptions();
    }

    public static HBoxContent hbox(TipContent... children) {
        return TipLayoutContentFactory.hbox(children);
    }

    public static HBoxContent hbox(int gap, TipContent... children) {
        return TipLayoutContentFactory.hbox(gap, children);
    }

    public static HBoxContent hbox(HBoxOptions options, TipContent... children) {
        return options.build(children);
    }

    public static StackOptions stackOptions() {
        return new StackOptions();
    }

    public static StackContent stack(TipContent... children) {
        return TipLayoutContentFactory.stack(children);
    }

    public static StackContent stack(StackOptions options, TipContent... children) {
        return options.build(children);
    }

    public static CarouselOptions carouselOptions() {
        return new CarouselOptions();
    }

    public static CarouselContent carousel(int intervalSeconds, TipContent... frames) {
        return TipLayoutContentFactory.carousel(intervalSeconds, frames);
    }

    public static CarouselContent carousel(CarouselOptions options, TipContent... frames) {
        return options.build(frames);
    }

    public static CarouselContent carousel(int intervalSeconds, String transition, TipContent... frames) {
        return TipLayoutContentFactory.carousel(intervalSeconds, transition, frames);
    }

    public static CarouselContent carousel(int intervalSeconds, CarouselContent.TransitionType transition,
                                           TipContent... frames) {
        return new CarouselContent(List.of(frames), intervalSeconds, transition);
    }

    // 节点修饰符
    public static ModifierOptions modifierOptions() {
        return new ModifierOptions();
    }

    public static TipNode modifiers(TipContent content, TipModifiers modifiers) {
        return TipNode.wrap(content, modifiers);
    }

    public static TipNode modifiers(TipContent content, ModifierOptions options) {
        return options.apply(content);
    }

    // 物品、模型和纹理
    public static ItemOptions itemOptions() {
        return new ItemOptions();
    }

    public static LabeledContent labeled(BindableContent body, TipContent label) {
        return labeled(body, label, VBoxContent.HorizontalAlign.LEFT);
    }

    public static LabeledContent labeled(BindableContent body, TipContent label, VBoxContent.HorizontalAlign align) {
        return new LabeledContent(body, label, true, align);
    }

    public static LabeledContent autoLabeled(BindableContent body) {
        return LabeledContent.automatic(body, 0xFFFFFFFF, true, VBoxContent.HorizontalAlign.LEFT);
    }

    public static ItemContent item(String itemId) {
        return TipCommonContentFactory.item(itemId);
    }

    public static ItemContent item(String itemId, ItemOptions options) {
        return options.apply(item(itemId));
    }

    public static ItemContent item(ItemStack stack, ItemOptions options) {
        return options.apply(ItemContent.of(stack));
    }

    public static ModelOptions modelOptions() {
        return new ModelOptions();
    }

    public static EntityContent entity(String entityId, int size) {
        return TipVisualContentFactory.entity(entityId, size);
    }

    public static EntityContent entity(String entityId, ModelOptions options) {
        return entity(entityId, ModelSettings.ENTITY.size(), options);
    }

    public static EntityContent entity(EntityType<?> entityType, ModelOptions options) {
        return options.apply(EntityContent.of(entityType));
    }

    public static EntityContent entity(String entityId, int size, ModelOptions options) {
        return options.apply(entity(entityId, size));
    }

    public static BlockContent block(String blockId, int size) {
        return TipVisualContentFactory.block(blockId, size);
    }

    public static BlockContent block(Block block, ModelOptions options) {
        return options.apply(BlockContent.of(block));
    }

    public static BlockContent block(String blockId, ModelOptions options) {
        return block(blockId, ModelSettings.BLOCK.size(), options);
    }

    public static BlockContent block(String blockId, int size, ModelOptions options) {
        return options.apply(block(blockId, size));
    }

    public static AtlasOptions atlasOptions() {
        return new AtlasOptions();
    }

    public static AtlasContent atlas(String itemId, int size) {
        return TipVisualContentFactory.atlas(itemId, size);
    }

    public static AtlasContent atlas(String itemId, int size, AtlasOptions options) {
        return options.apply(atlas(itemId, size));
    }

    public static AtlasContent atlas(ResourceLocation texture, int width, int height, AtlasOptions options) {
        return options.apply(AtlasContent.of(texture, width, height));
    }

    public static ImageOptions imageOptions() {
        return new ImageOptions();
    }

    public static ImageContent image(String texture, int width, int height) {
        return TipVisualContentFactory.image(texture, width, height);
    }

    public static ImageContent image(String texture, int width, int height, ImageOptions options) {
        return options.apply(image(texture, width, height));
    }

    public static ImageContent image(ResourceLocation texture, int width, int height, ImageOptions options) {
        return options.apply(ImageContent.of(texture, width, height));
    }

    // 图表
    public static ChartOptions chartOptions() {
        return new ChartOptions();
    }

    public static ChartContent chart(String chartType, int width, int height) {
        return TipChartContentFactory.chart(chartType, width, height);
    }

    public static ChartContent chart(String type, int width, int height, ChartOptions options,
                                     ChartContent.ChartEntry... entries) {
        ChartContent base = chart(type, width, height);
        return options.apply(new ChartContent(base.type(), List.of(entries), width, height, null,
            base.showLabels(), base.showValues(), base.titleColor(), base.labelColor(),
            base.valueColor(), base.zeroLineColor()));
    }

    public static ChartEntryOptions chartEntryOptions() {
        return new ChartEntryOptions();
    }

    public static ChartContent.ChartEntry chartEntry(String label, double value, String color) {
        return TipChartContentFactory.chartEntry(label, value, color);
    }

    public static ChartContent.ChartEntry chartEntry(String label, String valueExpr, String color) {
        return TipChartContentFactory.chartEntry(label, valueExpr, color);
    }

    public static ChartContent.ChartEntry chartEntry(LocalizedText label, String valueExpr, int color) {
        return new ChartContent.ChartEntry(label, valueExpr, color);
    }

    public static ChartContent.ChartEntry chartEntry(String label, double value, ChartEntryOptions options) {
        return chartEntry(label, Double.toString(value), options);
    }

    public static ChartContent.ChartEntry chartEntry(String label, String valueExpr, ChartEntryOptions options) {
        return options.apply(new ChartContent.ChartEntry(label, valueExpr, 0xFFFFFFFF));
    }

    public static ChartContent.ChartEntry chartEntry(Map<String, String> label, String valueExpr, String color) {
        return TipChartContentFactory.chartEntry(label, valueExpr, color);
    }

    public static ChartContent.ChartEntry chartEntry(LocalizedText label, String valueExpr, ChartEntryOptions options) {
        return options.apply(new ChartContent.ChartEntry(label, valueExpr, 0xFFFFFFFF));
    }

    public static ChartContent.ChartEntry chartEntry(Map<String, String> label, String valueExpr, ChartEntryOptions options) {
        return chartEntry(OptionText.languages(label), valueExpr, options);
    }

    // 数据生成
    public static JsonObject toJson(TipContent content) {
        return TipContentJsonSerializer.toJson(content);
    }

    public static JsonObject entry(TipContentEntry entry) {
        return TipContentJsonSerializer.entry(entry);
    }

    public static JsonObject entry(TipContent content, Map<String, ?> conditions) {
        return TipContentJsonSerializer.entry(content, conditions);
    }
}
