package com.example.worklight;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 普通物品注册。
 */
public final class ModItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Worklight.MOD_ID);

    /**
     * 荧光素：灯具的核心材料。
     * <p>
     * 由 红染料 + 绿染料 + 蓝染料 + 红石粉 无序合成 4 个。
     */
    public static final DeferredItem<Item> FLUORESCEIN =
            ITEMS.registerSimpleItem("fluorescein", new Item.Properties());

    /**
     * 扳手：属于 {@code worklight:wrenches} 标签。
     * <p>
     * 蹲下右键循环「扳手选中的模式」，普通右键把该模式刷到灯具上，左键一碰就拆。
     */
    public static final DeferredItem<Item> WRENCH = ITEMS.registerItem("wrench", WrenchItem::new,
            new Item.Properties().stacksTo(1));

    private ModItems() {
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
