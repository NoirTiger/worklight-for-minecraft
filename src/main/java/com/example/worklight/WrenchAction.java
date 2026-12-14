package com.example.worklight;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * 扳手上「选中的东西」：5 种灯具模式 + 一个「旋转灯具」动作。
 * <p>
 * 蹲下右键扳手在这个枚举里循环；普通右键灯具时，如果选中的是模式就刷模式，
 * 选中的是 {@link #ROTATE} 就把那盏灯旋转一下。
 */
public enum WrenchAction implements StringRepresentable {

    ALWAYS_ON,
    ALWAYS_OFF,
    RGB_FLOW,
    RGB_CYCLE,
    RGB_BREATHE,
    /** 旋转灯具：墙面灯水平转 90°；贴顶/贴地的灯管切换长轴方向；其余灯具吸顶↔贴地翻转 */
    ROTATE;

    public static final Codec<WrenchAction> CODEC = StringRepresentable.fromEnum(WrenchAction::values);

    public static final StreamCodec<ByteBuf, WrenchAction> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(i -> values()[Math.floorMod(i, values().length)], Enum::ordinal);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public WrenchAction next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public boolean isRotate() {
        return this == ROTATE;
    }

    /** 非旋转动作对应的灯具模式（ROTATE 返回 null） */
    public LampMode mode() {
        return this == ROTATE ? null : LampMode.valueOf(name());
    }
}
