package com.example.worklight;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * 模组自定义标签。
 */
public final class ModTags {

    private ModTags() {
    }

    public static final class Items {

        private Items() {
        }

        /**
         * 扳手类物品：拿着拥有该标签的物品右键灯具，会在
         * 常开 → 常闭 → 红石信号 三种模式间循环。
         * <p>
         * 数据包标签文件已内置 #c:tools/wrench 与 create:wrench，
         * 想加别的工具时改 {@code data/worklight/tags/item/wrenches.json} 即可。
         */
        public static final TagKey<Item> WRENCHES = TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath(Worklight.MOD_ID, "wrenches"));

        /**
         * 能挖掉灯具的物品：剑 / 斧 / 镐 / 锹 / 锄 + 各模组的工具（含 #c:tools）。
         * <p>
         * 空手或手持非工具物品时，灯具的挖掘进度恒为 0 —— 防止"空手右键切开关"时误挖。
         * 想放宽时改 {@code data/worklight/tags/item/breaking_tools.json}。
         */
        public static final TagKey<Item> BREAKING_TOOLS = TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath(Worklight.MOD_ID, "breaking_tools"));
    }
}
