package com.example.worklight;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/**
 * 方块与方块物品的注册。
 */
public final class ModBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Worklight.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Worklight.MOD_ID);

    /** 平板灯：薄方形面板，天花灯池用（主照明，15 级） */
    public static final DeferredBlock<LampBlock> PANEL_LIGHT = register("panel_light", LampKind.PANEL, 15);
    /** 长条灯管：细长条形，走廊 / 机库用（主照明，15 级） */
    public static final DeferredBlock<LampBlock> TUBE_LIGHT = register("tube_light", LampKind.TUBE, 15);
    /** 吸顶筒灯：圆形筒状，区域照明（13 级） */
    public static final DeferredBlock<LampBlock> CAN_LIGHT = register("can_light", LampKind.CAN, 13);
    /** 吸顶射灯：点光装饰（7 级，5 格高时地面正好是十字光斑） */
    public static final DeferredBlock<LampBlock> SPOT_LIGHT = register("spot_light", LampKind.SPOT, 7);

    private ModBlocks() {
    }

    private static DeferredBlock<LampBlock> register(String name, LampKind kind, int lightLevel) {
        DeferredBlock<LampBlock> block = BLOCKS.registerBlock(name,
                props -> new LampBlock(kind, props),
                BlockBehaviour.Properties.of()
                        // 硬度参考灯笼（3.5）；空手挖不动，必须拿工具（见 LampBlock#getDestroyProgress）
                        .strength(3.5f)
                        .sound(SoundType.COPPER)
                        .noOcclusion()
                        .lightLevel(state -> LampBlock.isLit(state) ? lightLevel : 0));
        ITEMS.registerSimpleBlockItem(block);
        return block;
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
    }

    /** 客户端：玻璃面按状态染色（熄灭时自动压暗） */
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> tintIndex != 0 ? -1
                        : LampColors.forState(LampBlock.dyeIndex(state), LampBlock.isLit(state)),
                PANEL_LIGHT.get(), TUBE_LIGHT.get(), CAN_LIGHT.get(), SPOT_LIGHT.get());
    }

    /** 客户端：物品形态统一显示为白色（可以在工作台里用染料改色） */
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tintIndex == 0 ? LampColors.WHITE : -1,
                PANEL_LIGHT.get(), TUBE_LIGHT.get(), CAN_LIGHT.get(), SPOT_LIGHT.get());
    }

    public static List<DeferredBlock<LampBlock>> all() {
        return List.of(PANEL_LIGHT, TUBE_LIGHT, CAN_LIGHT, SPOT_LIGHT);
    }
}
