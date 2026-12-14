package com.example.worklight;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 物品数据组件。
 */
public final class ModDataComponents {

    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Worklight.MOD_ID);

    /**
     * 扳手上「当前选中的动作」（5 种模式之一，或「旋转灯具」）。
     * <p>
     * 蹲下右键扳手循环这个值；之后右键灯具就会执行选中的动作。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<WrenchAction>> SELECTED_ACTION =
            DATA_COMPONENTS.registerComponentType("selected_action", builder -> builder
                    .persistent(WrenchAction.CODEC)
                    .networkSynchronized(WrenchAction.STREAM_CODEC));

    private ModDataComponents() {
    }

    public static void register(IEventBus modEventBus) {
        DATA_COMPONENTS.register(modEventBus);
    }
}
