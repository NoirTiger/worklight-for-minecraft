package com.example.worklight;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;

/**
 * 通用灯具方块。
 * <p>
 * 状态：朝向 / 颜色(0-15) / 模式(常开·常闭·红石) / 是否点亮 / 是否含水。
 * <ul>
 *     <li>空手右键：在「常开」和「常闭」之间切换</li>
 *     <li>扳手类工具（标签 {@code worklight:wrenches}）右键：循环 常开 → 常闭 → 红石信号</li>
 *     <li>染料右键：改变灯的颜色（不消耗创造模式物品）</li>
 *     <li>含水：可以直接放在水里/水流中，水会「住」在方块空间里，适合泳池灯、水下基地</li>
 * </ul>
 */
public class LampBlock extends Block implements SimpleWaterloggedBlock, EntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    /**
     * 颜色 + 亮灭合并成一个属性：低 4 位是染料颜色(0-15)，第 4 位(16)表示熄灭。
     * <p>
     * 这样写是为了光影兼容：Iris 的 block.properties 每条只允许一个属性过滤，
     * 只有把「亮灭」并进同一个属性，才能让彩色光条目只匹配点亮的灯
     * （点亮时 color=0..15 会命中 block.150xx；熄灭时 color=16..31 不命中，灯面就不会被当成发光体）。
     */
    public static final IntegerProperty COLOR = IntegerProperty.create("color", 0, 31);

    public static final EnumProperty<LampMode> MODE = EnumProperty.create("mode", LampMode.class);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    /** 该状态是否点亮 */
    public static boolean isLit(BlockState state) {
        return state.getValue(COLOR) < 16;
    }

    /** 该状态的染料颜色索引（0-15） */
    public static int dyeIndex(BlockState state) {
        return state.getValue(COLOR) & 15;
    }

    /** 由染料索引 + 点亮状态得到 COLOR 属性值 */
    public static int colorValue(int dye, boolean lit) {
        return lit ? dye : 16 + dye;
    }

    /**
     * 灯管的长度方向（仅灯管拥有该属性）。
     * <p>
     * 贴在天花板/地面上时，光靠 FACING 分不出灯管是东西向还是南北向，
     * 所以另外用 X（东西向）/ Z（南北向）来区分。
     */
    public static final EnumProperty<Direction.Axis> AXIS =
            EnumProperty.create("axis", Direction.Axis.class, Direction.Axis.X, Direction.Axis.Z);

    private final LampKind kind;
    private final VoxelShape[] shapesX = new VoxelShape[6];
    private final VoxelShape[] shapesZ = new VoxelShape[6];

    public LampBlock(LampKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        for (Direction dir : Direction.values()) {
            this.shapesX[dir.ordinal()] = makeShape(dir, false);
            this.shapesZ[dir.ordinal()] = makeShape(dir, true);
        }
        BlockState state = this.stateDefinition.any()
                .setValue(FACING, Direction.UP)
                .setValue(COLOR, 0)
                .setValue(MODE, LampMode.ALWAYS_ON)
                .setValue(WATERLOGGED, false)
                .setValue(AXIS, Direction.Axis.X);
        this.registerDefaultState(state);
    }

    public LampKind kind() {
        return this.kind;
    }

    // ------------------------------------------------------------------
    // 状态定义
    // ------------------------------------------------------------------

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COLOR, MODE, WATERLOGGED, AXIS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
        Direction face = context.getClickedFace();
        boolean powered = context.getLevel().hasNeighborSignal(context.getClickedPos());
        boolean lit = LampMode.ALWAYS_ON.isLit(powered);
        BlockState state = this.defaultBlockState()
                .setValue(FACING, face)
                .setValue(MODE, LampMode.ALWAYS_ON)
                .setValue(COLOR, colorValue(0, lit))
                .setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
        if (this.kind == LampKind.TUBE && (face == Direction.UP || face == Direction.DOWN)) {
            // 吸顶/贴地时按玩家朝向决定灯管走向：与玩家视线垂直
            Direction playerFacing = context.getHorizontalDirection();
            Direction.Axis axis = playerFacing.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
            state = state.setValue(AXIS, axis);
        }
        return state;
    }

    // ------------------------------------------------------------------
    // 含水（waterlogged）
    // ------------------------------------------------------------------

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        state = state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        if (this.kind == LampKind.TUBE && rotation != Rotation.NONE && rotation != Rotation.CLOCKWISE_180) {
            // 90° 旋转时灯管的走向也跟着换
            Direction.Axis axis = state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
            state = state.setValue(AXIS, axis);
        }
        return state;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    // ------------------------------------------------------------------
    // 挖掘
    // ------------------------------------------------------------------

    /**
     * 空手（或手持非工具物品）挖不动，必须拿工具（剑/斧/镐/锹/锄/扳手/模组工具）。
     * <p>
     * 这样"空手右键切换常开/常闭"就不会因为点错键把灯挖掉；创造模式不受限制。
     * 手持扳手则一碰就拆（方便布线和返工）。
     */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        ItemStack tool = player.getMainHandItem();
        if (!player.isCreative() && !tool.is(ModTags.Items.BREAKING_TOOLS)) {
            return 0.0F;
        }
        if (tool.is(ModTags.Items.WRENCHES)) {
            return 1.0F;
        }
        return super.getDestroyProgress(state, player, level, pos);
    }

    // ------------------------------------------------------------------
    // 碰撞箱
    // ------------------------------------------------------------------

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeOf(state);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeOf(state);
    }

    private VoxelShape shapeOf(BlockState state) {
        Direction dir = state.getValue(FACING);
        if (this.kind == LampKind.TUBE && state.getValue(AXIS) == Direction.Axis.Z) {
            return this.shapesZ[dir.ordinal()];
        }
        return this.shapesX[dir.ordinal()];
    }

    /**
     * 把「贴地朝上」的模型坐标（0..16 单位）变换到方块局部坐标（0..1）。
     * 供渲染器复用，和碰撞箱 / blockstate 旋转保持一致。
     */
    public static double[] mapLocal(Direction dir, boolean alongZ, double x, double y, double z) {
        if (alongZ) {
            double tmp = x;
            x = z;
            z = tmp;
        }
        double[] p = mapPoint(dir, x, y, z);
        return new double[]{p[0] / 16.0, p[1] / 16.0, p[2] / 16.0};
    }

    /** 只有灯管需要方块实体（RGB 模式动态渲染）；其它灯返回 null */
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.kind == LampKind.TUBE ? new LampBlockEntity(pos, state) : null;
    }

    /** 按朝向把「贴地朝上」的标准外形旋转过去；alongZ = 灯管沿 Z 轴摆放 */
    private VoxelShape makeShape(Direction dir, boolean alongZ) {
        if (alongZ) {
            return box(dir, kind.z1, kind.y1, kind.x1, kind.z2, kind.y2, kind.x2);
        }
        return box(dir, kind.x1, kind.y1, kind.z1, kind.x2, kind.y2, kind.z2);
    }

    private static VoxelShape box(Direction dir, double x1, double y1, double z1, double x2, double y2, double z2) {
        double[] a = mapPoint(dir, x1, y1, z1);
        double[] b = mapPoint(dir, x2, y2, z2);
        return Shapes.box(
                Math.min(a[0], b[0]) / 16.0, Math.min(a[1], b[1]) / 16.0, Math.min(a[2], b[2]) / 16.0,
                Math.max(a[0], b[0]) / 16.0, Math.max(a[1], b[1]) / 16.0, Math.max(a[2], b[2]) / 16.0);
    }

    /** 与 blockstate 里的模型旋转保持一致（先绕 X 转，再绕 Y 转；与 end_rod 的旋转表相同） */
    private static double[] mapPoint(Direction dir, double x, double y, double z) {
        return switch (dir) {
            case UP -> new double[]{x, y, z};
            case DOWN -> new double[]{x, 16 - y, 16 - z};
            case SOUTH -> new double[]{x, 16 - z, y};
            case NORTH -> new double[]{16 - x, 16 - z, 16 - y};
            case EAST -> new double[]{y, 16 - z, 16 - x};
            case WEST -> new double[]{16 - y, 16 - z, x};
        };
    }

    // ------------------------------------------------------------------
    // 交互
    // ------------------------------------------------------------------

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        // 1) 扳手：蹲下切换「扳手选中的动作」，普通右键把这个动作作用到灯上
        if (stack.is(ModTags.Items.WRENCHES)) {
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide && stack.getItem() instanceof WrenchItem) {
                    WrenchAction next = WrenchItem.getSelectedAction(stack).next();
                    WrenchItem.setSelectedAction(stack, next);
                    player.displayClientMessage(
                            Component.translatable("message.worklight.selected." + next.getSerializedName()), true);
                    level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.4f, 1.6f);
                }
                return ItemInteractionResult.SUCCESS;
            }
            if (!level.isClientSide) {
                WrenchAction action = stack.getItem() instanceof WrenchItem
                        ? WrenchItem.getSelectedAction(stack)
                        : WrenchAction.valueOf(state.getValue(MODE).next().name());

                if (action.isRotate()) {
                    if (this.kind != LampKind.TUBE) {
                        // 旋转只对灯管有效
                        player.displayClientMessage(
                                Component.translatable("message.worklight.rotate_tube_only"), true);
                        return ItemInteractionResult.SUCCESS;
                    }
                    BlockState rotated = rotateLamp(state);
                    if (rotated != state) {
                        level.setBlockAndUpdate(pos, rotated);
                        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.5f, 1.2f);
                        player.displayClientMessage(
                                Component.translatable("message.worklight.rotated"), true);
                    }
                    return ItemInteractionResult.SUCCESS;
                }

                LampMode target = action.mode();
                if (target.isRgb() && this.kind != LampKind.TUBE) {
                    // RGB 模式只对灯管有效
                    player.displayClientMessage(
                            Component.translatable("message.worklight.rgb_tube_only"), true);
                    return ItemInteractionResult.SUCCESS;
                }
                applyMode(level, pos, state, target);
                player.displayClientMessage(
                        Component.translatable("message.worklight.mode." + target.getSerializedName()), true);
            }
            return ItemInteractionResult.SUCCESS;
        }

        // 2) 染料：改颜色（右键一次上一种颜色，生存模式消耗 1 个染料）
        if (stack.getItem() instanceof DyeItem dye) {
            int color = dye.getDyeColor().getId();
            if (dyeIndex(state) == color) {
                // 已经是这个颜色：不消耗染料，也不拦截交互
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide) {
                LampMode mode = state.getValue(MODE);
                if (this.kind == LampKind.TUBE
                        && (mode == LampMode.RGB_FLOW || mode == LampMode.RGB_CYCLE)
                        && level.getBlockEntity(pos) instanceof LampBlockEntity be) {
                    // RGB1/RGB2 忽略染色：把颜色记到方块实体里，等切回使用染色的模式再恢复
                    be.setSavedDye(color);
                } else {
                    level.setBlockAndUpdate(pos, state.setValue(COLOR, colorValue(color, isLit(state))));
                }
                level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0f, 1.0f);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            return ItemInteractionResult.SUCCESS;
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /**
     * 「旋转灯具」动作（仅灯管）：在所在平面内转 90°。
     * <ul>
     *     <li>贴顶/贴地：切换长轴方向（东西 ↔ 南北）</li>
     *     <li>墙面安装：切换 横向 ↔ 竖向（灯管竖直挂在同一面墙上）</li>
     * </ul>
     */
    private static BlockState rotateLamp(BlockState state) {
        Direction.Axis axis = state.getValue(AXIS);
        return state.setValue(AXIS, axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
    }

    /**
     * 应用模式，并处理 RGB1/RGB2（忽略染色 → 白光）与切回染色模式时的颜色恢复。
     */
    private void applyMode(Level level, BlockPos pos, BlockState state, LampMode mode) {
        boolean lit = mode.isLit(level.hasNeighborSignal(pos));
        boolean wasLit = isLit(state);
        int dye = dyeIndex(state);
        if (this.kind == LampKind.TUBE && level.getBlockEntity(pos) instanceof LampBlockEntity be) {
            if (mode == LampMode.RGB_FLOW || mode == LampMode.RGB_CYCLE) {
                // 这两个模式忽略染色：光色改为白光，原颜色存入方块实体
                if (dye != 0) {
                    be.setSavedDye(dye);
                    dye = 0;
                }
            } else if (be.getSavedDye() >= 0) {
                dye = be.getSavedDye();
                be.setSavedDye(-1);
            }
        }
        level.setBlockAndUpdate(pos, state.setValue(MODE, mode).setValue(COLOR, colorValue(dye, lit)));
        if (lit != wasLit) {
            level.playSound(null, pos, lit ? SoundEvents.COPPER_BULB_TURN_ON : SoundEvents.COPPER_BULB_TURN_OFF,
                    SoundSource.BLOCKS, 0.7f, 1.1f);
        }
    }

    // ------------------------------------------------------------------
    // 红石
    // ------------------------------------------------------------------

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                   BlockPos neighborPos, boolean movedByPiston) {
        if (level.isClientSide) {
            return;
        }
        LampMode mode = state.getValue(MODE);
        if (!mode.reactsToRedstone()) {
            return;
        }
        boolean lit = mode.isLit(level.hasNeighborSignal(pos));
        if (lit != isLit(state)) {
            level.setBlockAndUpdate(pos, state.setValue(COLOR, colorValue(dyeIndex(state), lit)));
        }
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (level.isClientSide) {
            return;
        }
        LampMode mode = state.getValue(MODE);
        if (!mode.reactsToRedstone()) {
            return;
        }
        boolean lit = mode.isLit(level.hasNeighborSignal(pos));
        if (lit != isLit(state)) {
            level.setBlock(pos, state.setValue(COLOR, colorValue(dyeIndex(state), lit)), 3);
        }
    }

    /** 亮度由方块状态直接决定（点亮 15，熄灭 0），无需额外逻辑 */
    public static int lightLevel(BlockState state) {
        return isLit(state) ? 15 : 0;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(props -> new LampBlock(this.kind, props));
    }
}
