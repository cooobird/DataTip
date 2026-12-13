package com.cooobird.datatip.api.session;

import net.minecraft.world.item.ItemStack;

/// 一次 Tooltip 命中中所有内容共享的会话、物品快照和指纹。
public record TooltipHit(TooltipSession session, ItemStack stackSnapshot, ItemStackFingerprint itemFingerprint) {
    public TooltipHit(TooltipSession session, ItemStack stackSnapshot, ItemStackFingerprint itemFingerprint) {
        this.session = session;
        this.stackSnapshot = stackSnapshot;
        this.itemFingerprint = itemFingerprint;
    }
}
