package com.cooobird.datatip.api.node;

import com.cooobird.datatip.api.TipContent;

import java.util.Set;

/// 组件声明自身可绑定的属性，并为本次布局生成内容快照。
public interface BindableContent extends TipContent {
    Set<String> bindingKeys();

    TipContent bind(BindingValues values);
}
