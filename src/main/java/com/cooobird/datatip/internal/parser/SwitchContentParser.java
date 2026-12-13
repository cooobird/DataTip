package com.cooobird.datatip.internal.parser;

import com.cooobird.datatip.api.ContainerParser;
import com.cooobird.datatip.api.ParseContext;
import com.cooobird.datatip.api.TipContent;
import com.cooobird.datatip.api.content.SwitchContent;
import com.google.gson.JsonObject;

import java.util.List;

final class SwitchContentParser implements ContainerParser<SwitchContent> {
    @Override
    public String childKey() {
        return "cases";
    }

    @Override
    public SwitchContent assemble(JsonObject json, ParseContext context, List<TipContent> children) {
        return new SwitchContent(children);
    }
}
