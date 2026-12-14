package com.example.worklight;

/**
 * 灯具外形（决定方块模型名与碰撞箱）。
 * <p>
 * 这里的坐标都按「贴在地面上、灯面朝上」来写，使用时按 {@link LampBlock} 里的朝向做旋转。
 */
public enum LampKind {

    /** 平板灯：16×16 的薄板，厚 2 像素 */
    PANEL("panel_light", 0, 0, 0, 16, 2, 16),
    /**
     * 长条灯管：16 长 × 4 宽 × 1 厚；两端各 1 单位金属头，中间 14×4 为发光段
     */
    TUBE("tube_light", 0, 0, 6, 16, 1, 10),
    /**
     * 吸顶筒灯：发光面 4×4，外圈 1 单位金属框 → 总直径 6/16，厚 1
     */
    CAN("can_light", 5, 0, 5, 11, 1, 11),
    /**
     * 吸顶射灯：发光面 2×2，外圈 1 单位金属框 → 总直径 4/16，厚 1
     */
    SPOT("spot_light", 6, 0, 6, 10, 1, 10);

    public final String modelName;
    public final double x1;
    public final double y1;
    public final double z1;
    public final double x2;
    public final double y2;
    public final double z2;

    LampKind(String modelName, double x1, double y1, double z1, double x2, double y2, double z2) {
        this.modelName = modelName;
        this.x1 = x1;
        this.y1 = y1;
        this.z1 = z1;
        this.x2 = x2;
        this.y2 = y2;
        this.z2 = z2;
    }
}
