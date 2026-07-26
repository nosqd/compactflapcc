package dev.compactflapcc.compat;

import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IPeripheral;
import dev.qwxon.compactflap.content.blocks.compact_flap_bearing.CompactFlapBearingBlockEntity;
import org.jetbrains.annotations.Nullable;

public final class CompactFlapPeripheral implements IPeripheral {
    private final CompactFlapBearingBlockEntity bearing;

    public CompactFlapPeripheral(CompactFlapBearingBlockEntity bearing) {
        this.bearing = bearing;
    }

    @Override
    public String getType() {
        return "compact_flap_bearing";
    }

    @Override
    public Object getTarget() {
        return bearing;
    }

    @LuaFunction(mainThread = true)
    public double getAngle() {
        return control().compactflapcc$getComputerAngle();
    }

    @LuaFunction(mainThread = true)
    public double setAngle(double degrees) throws LuaException {
        if (!Double.isFinite(degrees)) {
            throw new LuaException("angle must be a finite number");
        }
        return control().compactflapcc$setComputerAngle(degrees);
    }

    @LuaFunction(mainThread = true)
    public boolean isComputerControlled() {
        return control().compactflapcc$isComputerControlled();
    }

    @LuaFunction(mainThread = true)
    public void useRedstone() {
        control().compactflapcc$useRedstone();
    }

    @LuaFunction(mainThread = true)
    public int getRedstoneAngle() {
        return bearing.angleInput.getValue();
    }

    @LuaFunction(mainThread = true)
    public int setRedstoneAngle(int degrees) {
        bearing.angleInput.setValue(degrees);
        return bearing.angleInput.getValue();
    }

    @LuaFunction(mainThread = true)
    public double getCurrentAngle() {
        return bearing.getInterpolatedAngle(0.0f);
    }

    @LuaFunction(mainThread = true)
    public boolean isRunning() {
        return bearing.isRunning();
    }

    @LuaFunction(mainThread = true)
    public void assemble() {
        bearing.scheduleAssembly();
    }

    private CompactFlapComputerControl control() {
        return (CompactFlapComputerControl) bearing;
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof CompactFlapPeripheral peripheral
            && peripheral.bearing == bearing;
    }
}
