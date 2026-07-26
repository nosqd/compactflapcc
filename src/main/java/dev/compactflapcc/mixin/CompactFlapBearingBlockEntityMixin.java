package dev.compactflapcc.mixin;

import dev.compactflapcc.compat.CompactFlapComputerControl;
import dev.qwxon.compactflap.content.blocks.compact_flap_bearing.CompactFlapBearingBlockEntity;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CompactFlapBearingBlockEntity.class, remap = false)
public abstract class CompactFlapBearingBlockEntityMixin implements CompactFlapComputerControl {
    @Unique
    private static final String COMPACTFLAPCC_CONTROLLED_KEY = "CompactFlapCCControlled";

    @Unique
    private static final String COMPACTFLAPCC_TARGET_KEY = "CompactFlapCCTarget";

    @Unique
    private boolean compactflapcc$computerControlled;

    @Unique
    private float compactflapcc$computerAngle;

    @Inject(method = "getTargetAngle()F", at = @At("HEAD"), cancellable = true)
    private void compactflapcc$replaceTarget(CallbackInfoReturnable<Float> cir) {
        if (compactflapcc$computerControlled) {
            cir.setReturnValue(compactflapcc$computerAngle);
        }
    }

    @Inject(
        method = "write(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;Z)V",
        at = @At("TAIL")
    )
    private void compactflapcc$writeControl(
        CompoundTag tag,
        HolderLookup.Provider registries,
        boolean clientPacket,
        CallbackInfo ci
    ) {
        tag.putBoolean(COMPACTFLAPCC_CONTROLLED_KEY, compactflapcc$computerControlled);
        tag.putFloat(COMPACTFLAPCC_TARGET_KEY, compactflapcc$computerAngle);
    }

    @Inject(
        method = "read(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;Z)V",
        at = @At("TAIL")
    )
    private void compactflapcc$readControl(
        CompoundTag tag,
        HolderLookup.Provider registries,
        boolean clientPacket,
        CallbackInfo ci
    ) {
        compactflapcc$computerControlled = tag.getBoolean(COMPACTFLAPCC_CONTROLLED_KEY);
        compactflapcc$computerAngle = compactflapcc$clamp(tag.getFloat(COMPACTFLAPCC_TARGET_KEY));
    }

    @Override
    public double compactflapcc$getComputerAngle() {
        return compactflapcc$computerAngle;
    }

    @Override
    public double compactflapcc$setComputerAngle(double degrees) {
        compactflapcc$computerAngle = compactflapcc$clamp((float) degrees);
        compactflapcc$computerControlled = true;
        compactflapcc$applyControlChange();
        return compactflapcc$computerAngle;
    }

    @Override
    public boolean compactflapcc$isComputerControlled() {
        return compactflapcc$computerControlled;
    }

    @Override
    public void compactflapcc$useRedstone() {
        compactflapcc$computerControlled = false;
        compactflapcc$applyControlChange();
    }

    @Unique
    private void compactflapcc$applyControlChange() {
        CompactFlapBearingBlockEntity bearing =
            (CompactFlapBearingBlockEntity) (Object) this;
        bearing.setChanged();
        bearing.scheduleAssembly();
    }

    @Unique
    private static float compactflapcc$clamp(float degrees) {
        return Math.max(-180.0f, Math.min(180.0f, degrees));
    }
}
