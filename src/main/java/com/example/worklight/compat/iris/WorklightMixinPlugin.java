package com.example.worklight.compat.iris;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * 只有在 Iris 存在时才应用工装灯具的 Iris 桥接 Mixin。
 * 没有 Iris 或检测失败时所有 Mixin 都不生效，保证模组不强依赖 Iris。
 */
public final class WorklightMixinPlugin implements IMixinConfigPlugin {

    private boolean irisPresent;

    @Override
    public void onLoad(String mixinPackage) {
        try {
            // 注意：这里只能探测「不被本配置作为 Mixin 目标」的类。
            // 如果在准备 Mixin 配置时加载了目标类（如 IdMap / Iris），Mixin 会报
            // "target was loaded too early"；IrisApi 是 Iris 的公开 API，不会被我们注入。
            Class.forName("net.irisshaders.iris.api.v0.IrisApi", false,
                    WorklightMixinPlugin.class.getClassLoader());
            this.irisPresent = true;
        } catch (Throwable t) {
            this.irisPresent = false;
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return this.irisPresent;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
        // no-op
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        // no-op
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        // no-op
    }
}
