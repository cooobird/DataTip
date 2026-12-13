package com.cooobird.datatip.client;

import com.cooobird.datatip.internal.render.LayoutDebug;
import com.cooobird.datatip.internal.util.SchemaExporter;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

import java.util.Locale;

final class DatatipClientCommands {
    private DatatipClientCommands() {
    }

    static void register(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("datatip")
            .then(Commands.literal("debug_layout")
                .executes(context -> debug(context.getSource(), LayoutDebug.mode() == LayoutDebug.Mode.OFF
                    ? LayoutDebug.Mode.BOUNDS : LayoutDebug.Mode.OFF))
                .then(Commands.literal("off").executes(context -> debug(context.getSource(), LayoutDebug.Mode.OFF)))
                .then(Commands.literal("bounds").executes(context -> debug(context.getSource(), LayoutDebug.Mode.BOUNDS)))
                .then(Commands.literal("details").executes(context -> debug(context.getSource(), LayoutDebug.Mode.DETAILS))))
            .then(Commands.literal("export_schema").executes(context -> exportSchema(context.getSource()))));
    }

    private static int debug(CommandSourceStack source, LayoutDebug.Mode mode) {
        LayoutDebug.setMode(mode);
        source.sendSuccess(() -> Component.translatable("command.datatip.debug_layout." + mode.name().toLowerCase(Locale.ROOT)), false);
        return 1;
    }

    private static int exportSchema(CommandSourceStack source) {
        boolean success = true;
        for (SchemaExporter schema : SchemaExporter.values()) {
            String path = schema.output().toString();
            if (schema.export()) {
                source.sendSuccess(() -> Component.translatable("command.datatip.export_schema.success", path), false);
            } else {
                source.sendFailure(Component.translatable("command.datatip.export_schema.failed", path));
                success = false;
            }
        }
        return success ? 1 : 0;
    }
}
