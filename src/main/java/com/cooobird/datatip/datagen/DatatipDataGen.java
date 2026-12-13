package com.cooobird.datatip.datagen;

import com.cooobird.datatip.Datatip;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/// DataTip 客户端资源数据生成入口。
///
/// 示例内容全部通过 `TipContentBuilder` 构造，并分别生成完整内容展示与全部条件示例。
@Mod.EventBusSubscriber(modid = Datatip.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class DatatipDataGen {
    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
//        var generator = event.getGenerator();
//        var output = generator.getPackOutput();
//        generator.addProvider(event.includeClient(), new ExampleTooltipProvider(output));
    }
}
