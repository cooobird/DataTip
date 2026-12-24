package com.cooobird.datatip.event;

import com.cooobird.datatip.api.component.ScrollHintTooltipComponent;
import com.cooobird.datatip.api.component.TooltipViewportBudget;
import com.cooobird.datatip.api.theme.TooltipStyle;
import com.cooobird.datatip.config.DatatipConfig;
import com.cooobird.datatip.internal.loader.TooltipRuleLoader;
import com.cooobird.datatip.internal.render.TooltipFrameRenderer;
import com.mojang.datafixers.util.Either;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class TooltipThemeHandler {
    private final TooltipRuleLoader rules;

    public TooltipThemeHandler(TooltipRuleLoader rules) {
        this.rules = rules;
    }

    public void register(IEventBus bus) {
        bus.addListener(TagsUpdatedEvent.class, event -> rules.invalidateSelectors());
        bus.addListener(EventPriority.LOWEST, this::layout);
        bus.addListener(EventPriority.LOWEST, this::draw);
    }

    public static void registerComponents(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(Title.class, title -> title);
        event.register(Gap.class, gap -> gap);
    }

    private void layout(RenderTooltipEvent.GatherComponents event) {
        if (!DatatipConfig.ENABLED.get() || event.getItemStack().isEmpty()) return;
        var elements = event.getTooltipElements();
        if (elements.isEmpty()) return;
        var candidates = rules.candidates(event.getItemStack());
        if (!candidates.changesLayout()) return;
        TooltipStyle style = candidates.find(event.getItemStack());
        if (style == null || !style.changesLayout()) return;
        FormattedText title = elements.getFirst().left().orElse(null);
        if (style.changesTitle() && title != null && !title.getString().isEmpty()) {
            elements.set(0, Either.right(new Title(styled(title, style.titleStyle()), event.getMaxWidth(), style)));
        }
        if (style.bodyStyle() != null) {
            for (int i = 1; i < elements.size(); i++) {
                FormattedText line = elements.get(i).left().orElse(null);
                if (line != null) elements.set(i, Either.left(styled(line, style.bodyStyle())));
            }
        }
        if (style.lineSpacing() > 0) {
            var gap = Either.<FormattedText, TooltipComponent>right(new Gap(style));
            for (int i = elements.size() - 1; i > 1; i--) {
                if (!(elements.get(i).right().orElse(null) instanceof ScrollHintTooltipComponent)) elements.add(i, gap);
            }
        }
    }

    private static FormattedText styled(FormattedText text, TooltipStyle.TextStyle override) {
        if (override == null) return text;
        List<FormattedText> parts = new ArrayList<>();
        text.visit((style, value) -> {
            parts.add(FormattedText.of(value, override.apply(style)));
            return Optional.empty();
        }, Style.EMPTY);
        return FormattedText.composite(parts);
    }

    static void measureTitle(ClientTooltipComponent component, RenderTooltipEvent.Pre event) {
        if (component instanceof Title title) {
            title.measure(event.getFont(), event.getX(), event.getScreenWidth());
        }
    }

    private void draw(RenderTooltipEvent.Texture event) {
        if (!DatatipConfig.ENABLED.get() || event.getItemStack().isEmpty() || event.getComponents().isEmpty()) return;
        var components = event.getComponents();
        var candidates = rules.candidates(event.getItemStack());
        Title title = null;
        TooltipStyle style = null;
        if (candidates.changesLayout()) {
            for (var component : components) {
                if (component instanceof Title heading) {
                    title = heading;
                    style = heading.style;
                    break;
                }
                if (component instanceof Gap(TooltipStyle style1)) {
                    style = style1;
                    break;
                }
            }
        }
        if (style == null) style = candidates.find(event.getItemStack());
        if (style == null) return;
        boolean firstTitle = title != null && components.getFirst() == title;
        boolean drawFrame = TooltipFrameRenderer.needsFrame(style, firstTitle && style.separator() != null);
        if (!drawFrame && (title == null || !style.centerTitle())) return;
        int width = 0;
        int height = components.size() == 1 ? -2 : 0;
        for (var component : components) {
            width = Math.max(width, component.getWidth(event.getFont()));
            height += component.getHeight(event.getFont());
        }
        if (title != null) title.available = width;
        if (drawFrame)
            TooltipFrameRenderer.draw(event, style, width, height, firstTitle ? title.getHeight(event.getFont()) : 0);
    }

    private record Gap(TooltipStyle style) implements TooltipComponent, ClientTooltipComponent {
        @Override
        public int getWidth(Font font) {
            return 0;
        }

        @Override
        public int getHeight(Font font) {
            return style.lineSpacing();
        }
    }

    /// 复用原版文字组件，直到 Color 阶段才知道最终可居中的宽度。
    private static final class Title implements TooltipComponent, ClientTooltipComponent {
        private final TooltipStyle style;
        private final FormattedText text;
        private final int maxWidth;
        private List<ClientTooltipComponent> lines = List.of();
        private int height;
        private int width;
        private int available;

        Title(FormattedText text, int maxWidth, TooltipStyle style) {
            this.text = text;
            this.maxWidth = maxWidth;
            this.style = style;
        }

        void measure(Font font, int mouseX, int screenWidth) {
            int limit = TooltipViewportBudget.allocateWidth(mouseX, screenWidth, font.width(text), maxWidth);
            lines = font.split(text, limit).stream().map(ClientTooltipComponent::create).toList();
            width = 0;
            height = style.titleGap() + (style.separator() == null ? 0 : 2);
            for (var line : lines) {
                width = Math.max(width, line.getWidth(font));
                height += line.getHeight(font);
            }
        }

        @Override
        public int getWidth(Font font) {
            return lines.isEmpty() ? font.width(text) : width;
        }

        @Override
        public int getHeight(Font font) {
            return lines.isEmpty() ? 10 : height;
        }

        @Override
        public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
            for (var line : lines) {
                int dx = style.centerTitle() ? (available - line.getWidth(font)) / 2 : 0;
                line.extractText(graphics, font, x + dx, y);
                y += line.getHeight(font);
            }
        }
    }
}
