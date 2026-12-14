package com.example.worklight;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * 灯具的工作模式，用扳手切换。
 * <p>
 * 前两个由红石信号驱动（极性相反），后三个是仅灯管可用的渲染模式（忽略红石，一直点亮）。
 */
public enum LampMode implements StringRepresentable {

    /** 常开：没有红石信号时亮，有信号时灭 */
    ALWAYS_ON,
    /** 常闭：有红石信号时亮，没有信号时灭（与常开相反） */
    ALWAYS_OFF,
    /** RGB1 彩虹流光（仅灯管，忽略染色） */
    RGB_FLOW,
    /** RGB2 多色循环呼吸（仅灯管，忽略染色） */
    RGB_CYCLE,
    /** RGB3 单色呼吸（仅灯管，按染色颜色） */
    RGB_BREATHE;

    public static final Codec<LampMode> CODEC = StringRepresentable.fromEnum(LampMode::values);

    public static final StreamCodec<ByteBuf, LampMode> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(i -> values()[Math.floorMod(i, values().length)], Enum::ordinal);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** 下一个模式（扳手循环用） */
    public LampMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    /** 是否是 RGB 渲染模式（只对灯管有效） */
    public boolean isRgb() {
        return this == RGB_FLOW || this == RGB_CYCLE || this == RGB_BREATHE;
    }

    /** 是否受红石信号影响（现在所有模式都受红石控制） */
    public boolean reactsToRedstone() {
        return true;
    }

    /**
     * 该模式下最终是否点亮。
     * <p>
     * 常开与 RGB 模式：无信号亮、有信号灭；常闭：有信号亮。
     */
    public boolean isLit(boolean powered) {
        return switch (this) {
            case ALWAYS_ON -> !powered;
            case ALWAYS_OFF -> powered;
            case RGB_FLOW, RGB_CYCLE, RGB_BREATHE -> !powered;
        };
    }
}
