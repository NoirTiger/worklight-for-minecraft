package com.example.worklight;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * RGB 模式的动态渲染。
 * <p>
 * 在灯管的发光面上叠一层带颜色的四边形（比模型表面略微外移），
 * 颜色按时间/世界坐标实时计算，所以是纯渲染层面的效果，方块状态本身不变。
 */
public class LampGlowRenderer implements BlockEntityRenderer<LampBlockEntity> {

    private static final ResourceLocation LENS_TEX =
            ResourceLocation.fromNamespaceAndPath(Worklight.MOD_ID, "textures/block/lens_tube.png");
    private static final RenderType RENDER_TYPE = RenderType.entityTranslucentEmissive(LENS_TEX);

    /** 每多少格走完一圈彩虹 */
    private static final double RAINBOW_BLOCKS_PER_CYCLE = 8.0;
    /** 彩虹流动速度（圈/秒） */
    private static final double RAINBOW_SPEED = 0.25;
    /** 循环换色速度（圈/秒） */
    private static final double CYCLE_SPEED = 0.2;
    /** 呼吸周期（秒）—— 之前 2 秒太快，调到 5 秒 */
    private static final double BREATH_PERIOD = 5.0;

    public LampGlowRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(LampBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        BlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof LampBlock)) {
            return;
        }
        LampMode mode = state.getValue(LampBlock.MODE);
        if (!mode.isRgb() || !LampBlock.isLit(state)) {
            // 非 RGB 模式，或 RGB 灯被红石信号熄灭时：不叠加动态渲染（显示熄灭模型）
            return;
        }
        Level level = blockEntity.getLevel();
        if (level == null) {
            return;
        }

        double time = (level.getGameTime() + partialTick) / 20.0;

        Direction dir = state.getValue(LampBlock.FACING);
        boolean alongZ = state.getValue(LampBlock.AXIS) == Direction.Axis.Z;

        // 发光面四角（模型空间: x 1..15, y=1, z 6.5..9.5）
        double[] a = LampBlock.mapLocal(dir, alongZ, 1, 1, 6.5);
        double[] b = LampBlock.mapLocal(dir, alongZ, 15, 1, 6.5);
        double[] c = LampBlock.mapLocal(dir, alongZ, 15, 1, 9.5);
        double[] d = LampBlock.mapLocal(dir, alongZ, 1, 1, 9.5);

        // 外法线（发光面朝外的方向）
        double[] n0 = LampBlock.mapLocal(dir, alongZ, 8, 0, 8);
        double[] n1 = LampBlock.mapLocal(dir, alongZ, 8, 1, 8);
        double nx = n1[0] - n0[0], ny = n1[1] - n0[1], nz = n1[2] - n0[2];
        double nlen = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (nlen < 1e-9) {
            ny = 1;
            nlen = 1;
        }
        nx /= nlen;
        ny /= nlen;
        nz /= nlen;
        final double offset = 0.003;
        double ox = nx * offset, oy = ny * offset, oz = nz * offset;

        int colorA;      // 灯管一端（u=0）颜色
        int colorB;      // 灯管另一端（u=1）颜色
        float bright = 1.0f;

        switch (mode) {
            case RGB_FLOW -> {
                // 沿灯管长度方向取世界坐标，保证一排灯首尾颜色衔接（“流”起来）
                double ax = b[0] - a[0];
                double az = b[2] - a[2];
                double alen = Math.sqrt(ax * ax + az * az);
                if (alen < 1e-9) {
                    ax = 1;
                    az = 0;
                    alen = 1;
                }
                ax /= alen;
                az /= alen;

                double bx = blockEntity.getBlockPos().getX();
                double bz = blockEntity.getBlockPos().getZ();
                double sA = (bx + a[0]) * ax + (bz + a[2]) * az;
                double sB = (bx + b[0]) * ax + (bz + b[2]) * az;

                double hueA = sA / RAINBOW_BLOCKS_PER_CYCLE + time * RAINBOW_SPEED;
                double hueB = sB / RAINBOW_BLOCKS_PER_CYCLE + time * RAINBOW_SPEED;
                colorA = hsvToRgb(hueA, 1.0, 1.0);
                colorB = hsvToRgb(hueB, 1.0, 1.0);
            }
            case RGB_CYCLE -> {
                int col = hsvToRgb(time * CYCLE_SPEED, 1.0, 1.0);
                colorA = col;
                colorB = col;
                bright = 0.55f + 0.45f * breathe(time);
            }
            case RGB_BREATHE -> {
                int base = LampColors.forState(LampBlock.dyeIndex(state), true);
                colorA = base;
                colorB = base;
                bright = 0.35f + 0.65f * breathe(time);
            }
            default -> {
                return;
            }
        }

        int packedLightFull = LightTexture.FULL_BRIGHT;
        PoseStack.Pose pose = poseStack.last();

        // 正面
        quad(bufferSource, pose, a, b, c, d, ox, oy, oz, colorA, colorB, bright,
                packedLightFull, packedOverlay, nx, ny, nz, false);
        // 背面（防止剔除导致从另一侧看不见）
        quad(bufferSource, pose, a, b, c, d, ox, oy, oz, colorA, colorB, bright,
                packedLightFull, packedOverlay, nx, ny, nz, true);
    }

    /** 0..1 的呼吸曲线 */
    private static float breathe(double time) {
        return (float) (0.5 + 0.5 * Math.sin(time * 2.0 * Math.PI / BREATH_PERIOD));
    }

    private static void quad(MultiBufferSource bufferSource, PoseStack.Pose pose,
                             double[] a, double[] b, double[] c, double[] d,
                             double ox, double oy, double oz,
                             int colorA, int colorB, float bright,
                             int packedLight, int packedOverlay,
                             double nx, double ny, double nz, boolean flip) {
        VertexConsumer vc = bufferSource.getBuffer(RENDER_TYPE);
        if (flip) {
            vertex(vc, pose, a, ox, oy, oz, colorA, bright, 0f, 0f, packedLight, packedOverlay, nx, ny, nz);
            vertex(vc, pose, d, ox, oy, oz, colorA, bright, 0f, 1f, packedLight, packedOverlay, nx, ny, nz);
            vertex(vc, pose, c, ox, oy, oz, colorB, bright, 1f, 1f, packedLight, packedOverlay, nx, ny, nz);
            vertex(vc, pose, b, ox, oy, oz, colorB, bright, 1f, 0f, packedLight, packedOverlay, nx, ny, nz);
        } else {
            vertex(vc, pose, a, ox, oy, oz, colorA, bright, 0f, 0f, packedLight, packedOverlay, nx, ny, nz);
            vertex(vc, pose, b, ox, oy, oz, colorB, bright, 1f, 0f, packedLight, packedOverlay, nx, ny, nz);
            vertex(vc, pose, c, ox, oy, oz, colorB, bright, 1f, 1f, packedLight, packedOverlay, nx, ny, nz);
            vertex(vc, pose, d, ox, oy, oz, colorA, bright, 0f, 1f, packedLight, packedOverlay, nx, ny, nz);
        }
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, double[] p,
                               double ox, double oy, double oz, int rgb, float bright,
                               float u, float v, int packedLight, int packedOverlay,
                               double nx, double ny, double nz) {
        int r = (int) (((rgb >> 16) & 0xFF) * bright);
        int g = (int) (((rgb >> 8) & 0xFF) * bright);
        int bl = (int) ((rgb & 0xFF) * bright);
        vc.addVertex(pose, (float) (p[0] + ox), (float) (p[1] + oy), (float) (p[2] + oz))
                .setColor(Math.min(255, r), Math.min(255, g), Math.min(255, bl), 255)
                .setUv(u, v)
                .setOverlay(packedOverlay)
                .setLight(packedLight)
                .setNormal(pose, (float) nx, (float) ny, (float) nz);
    }

    /** HSV(0..1, 0..1, 0..1) -> 0xRRGGBB */
    private static int hsvToRgb(double h, double s, double v) {
        h = h - Math.floor(h);
        double hh = h * 6.0;
        int i = (int) Math.floor(hh);
        double f = hh - i;
        double p = v * (1 - s);
        double q = v * (1 - f * s);
        double t = v * (1 - (1 - f) * s);
        double r, g, b;
        switch (i % 6) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        int ri = clamp((int) (r * 255));
        int gi = clamp((int) (g * 255));
        int bi = clamp((int) (b * 255));
        return (ri << 16) | (gi << 8) | bi;
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }
}
