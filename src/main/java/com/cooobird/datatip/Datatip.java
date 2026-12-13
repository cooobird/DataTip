package com.cooobird.datatip;

import com.cooobird.datatip.config.DatatipConfig;
import com.cooobird.datatip.internal.parser.BuiltInParsers;
import com.mojang.logging.LogUtils;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(Datatip.MODID)
public class Datatip {
    public static final String MODID = "datatip";
    private static final Logger LOGGER = LogUtils.getLogger();

    public Datatip(ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, DatatipConfig.SPEC);
        BuiltInParsers.register();

        LOGGER.info("DataTip loaded");
    }
}
