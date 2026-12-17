package com.example.worklight.compat.iris.mixin;

import com.example.worklight.compat.iris.WorklightIrisBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 在 Iris 真正加载某个光影包之前，按需把彩色方块光宏加入 Iris 的选项队列
 * （等价于玩家在光影设置界面里打开「彩色方块光」开关，但不修改光影包文件）。
 */
@Mixin(targets = "net.irisshaders.iris.Iris", remap = false)
public class IrisLoaderMixin {

    @Inject(method = "loadExternalShaderpack", at = @At("HEAD"), remap = false)
    private static void worklight$beforeShaderPackLoad(String name, CallbackInfoReturnable<Boolean> cir) {
        WorklightIrisBridge.beforeShaderPackLoad(name);
    }
}
