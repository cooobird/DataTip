package com.cooobird.datatip.datagen;

import com.cooobird.datatip.api.TipContent;
import com.google.gson.JsonObject;

/// 自定义组件可实现此接口参与 Datagen。返回包含已注册 type 和组件自身字段的 JSON 对象。
public interface JsonTipContent extends TipContent {
    JsonObject toJson();
}
