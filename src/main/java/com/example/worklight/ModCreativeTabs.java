package com.example.worklight;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 创造模式标签页。
 */
public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Worklight.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> LAMPS = TABS.register("lamps",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.lumen.lamps"))
                    .icon(() -> new ItemStack(ModBlocks.PANEL_LIGHT.get()))
                    .displayItems((params, output) -> {
                        for (var block : ModBlocks.all()) {
                            output.accept(block.get());
                        }
                        output.accept(ModItems.FLUORESCEIN);
                        output.accept(ModItems.WRENCH);
                    })
                    .build());

    private ModCreativeTabs() {
    }

    public static void register(IEventBus modEventBus) {
        TABS.register(modEventBus);
    }
}
