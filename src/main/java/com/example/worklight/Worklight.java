package com.example.worklight;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/**
 * 工装灯具（Worklights）模组主类。
 */
@Mod(Worklight.MOD_ID)
public class Worklight {

    /** 模组 ID，必须与 gradle.properties、neoforge.mods.toml 以及 assets/data 目录名一致 */
    public static final String MOD_ID = "worklight";

    public Worklight(IEventBus modEventBus, ModContainer modContainer) {
        ModDataComponents.register(modEventBus);
        ModItems.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
    }
}
