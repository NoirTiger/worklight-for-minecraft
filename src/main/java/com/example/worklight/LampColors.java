package com.example.worklight;

import net.minecraft.world.item.DyeColor;

/**
 * 灯具的 16 色配色表（参考原版染料色，但整体更亮，适合作为灯光颜色）。
 * <p>
 * 方块模型里的玻璃面使用 tintindex 0 + 近白色贴图，最终颜色由这里返回的 RGB 相乘得到。
 */
public final class LampColors {

    public static final int WHITE = 0xFFFFFF;

    /** 索引与 {@link DyeColor#getId()} 一致：0=白, 1=橙, 2=品红, ... 15=黑 */
    private static final int[] PALETTE = {
            0xFFFCF5, // 0  白色
            0xF08A3C, // 1  橙色
            0xD96FD0, // 2  品红色
            0x6EC6E8, // 3  淡蓝色
            0xF7D95A, // 4  黄色
            0x9BD84C, // 5  黄绿色
            0xF3A2BE, // 6  粉红色
            0x5C6367, // 7  灰色
            0xA9ACA6, // 8  淡灰色
            0x3FB3B3, // 9  青色
            0xA05BCB, // 10 紫色
            0x5C63D8, // 11 蓝色
            0x8A5F3C, // 12 棕色
            0x6FA33A, // 13 绿色
            0xD8443C, // 14 红色
            0x2B2D33  // 15 黑色
    };

    /**
     * 熄灭时的颜色系数。
     * <p>
     * 熄灭状态已经换用了更暗的「磨砂玻璃」贴图（lens_off），这里只做轻微压暗，
     * 保证关灯后依然能看出染料颜色（≈暗色玻璃），而不是变成一片黑。
     */
    private static final float OFF_BRIGHTNESS = 0.85f;

    private LampColors() {
    }

    public static int forState(int colorId, boolean lit) {
        int rgb = PALETTE[Math.max(0, Math.min(15, colorId))];
        if (lit) {
            return rgb;
        }
        int r = (int) (((rgb >> 16) & 0xFF) * OFF_BRIGHTNESS);
        int g = (int) (((rgb >> 8) & 0xFF) * OFF_BRIGHTNESS);
        int b = (int) ((rgb & 0xFF) * OFF_BRIGHTNESS);
        return (r << 16) | (g << 8) | b;
    }
}
