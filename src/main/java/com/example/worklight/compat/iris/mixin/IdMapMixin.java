package com.example.worklight.compat.iris.mixin;

import com.example.worklight.compat.iris.WorklightIrisBridge;
import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.file.Path;

/**
 * Iris {@code IdMap} 构造完成（block.properties 解析完毕）后，把工装灯具的彩色光映射追加进内存表。
 * 目标类通过字符串指定，避免编译期依赖 Iris。
 */
@Mixin(targets = "net.irisshaders.iris.shaderpack.IdMap", remap = false)
public class IdMapMixin {

    /** Iris 的 {@code Int2ObjectLinkedOpenHashMap<Integer, List<BlockEntry>>} */
    @Shadow(remap = false)
    @SuppressWarnings("rawtypes")
    private Int2ObjectLinkedOpenHashMap blockPropertiesMap;

    /**
     * 目标构造器签名为 {@code IdMap(Path, ShaderPackOptions, Iterable)}（后两个参数是环境 defines 等）。
     * Mixin 的注入处理器必须声明目标方法的全部参数；不认识的 Iris 类型用 {@link Coerce} 降级成 Object/Iterable，
     * 这样不需要在编译期依赖 Iris。
     */
    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void worklight$injectColoredLightEntries(Path shaderPath, @Coerce Object shaderPackOptions,
                                                     Iterable<?> environmentDefines, CallbackInfo ci) {
        WorklightIrisBridge.injectBlockEntries(shaderPath, this.blockPropertiesMap);
    }
}
