package com.example.worklight;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 灯具方块实体（只有灯管需要）。
 * <p>
 * 保存一个 {@code savedDye}：进入 RGB1/RGB2（忽略染色的模式）时，把原来的染料颜色存起来、
 * 光色改成白色；切回其它模式时恢复。
 */
public class LampBlockEntity extends BlockEntity {

    /** 进入 RGB1/RGB2 之前保存的染色索引（没有则 -1） */
    private int savedDye = -1;

    public LampBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LAMP.get(), pos, state);
    }

    public int getSavedDye() {
        return savedDye;
    }

    public void setSavedDye(int dye) {
        this.savedDye = dye;
        this.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.savedDye >= 0) {
            tag.putInt("saved_dye", this.savedDye);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.savedDye = tag.contains("saved_dye") ? tag.getInt("saved_dye") : -1;
    }
}
