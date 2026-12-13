package com.cooobird.datatip.internal.util;

import com.cooobird.datatip.Datatip;
import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/// 将编辑器 JSON Schema 导出到游戏目录，方便资源包作者直接引用。
public enum SchemaExporter {
    CONTENT("datatip.schema.json"),
    THEME("datatip.theme.schema.json"),
    THEME_RULES("datatip.theme_rules.schema.json");

    private static final Logger LOGGER = LogUtils.getLogger();
    private final String fileName;

    SchemaExporter(String fileName) {
        this.fileName = fileName;
    }

    public Path output() {
        return FMLPaths.GAMEDIR.get().resolve(fileName).toAbsolutePath();
    }

    public boolean export() {
        Path output = output();
        try (InputStream stream = Datatip.class.getResourceAsStream("/" + fileName)) {
            if (stream == null) {
                LOGGER.warn("Missing DataTip schema in mod jar: {}", fileName);
                return false;
            }
            byte[] bytes = stream.readAllBytes();
            if (!Files.exists(output) || !Arrays.equals(Files.readAllBytes(output), bytes)) {
                Files.write(output, bytes);
                LOGGER.info("Exported DataTip JSON schema to {}", output);
            }
            return true;
        } catch (IOException e) {
            LOGGER.warn("Failed to export DataTip JSON schema to {}", output, e);
            return false;
        }
    }
}
