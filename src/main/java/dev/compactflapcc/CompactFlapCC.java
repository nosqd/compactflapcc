package dev.compactflapcc;

import dev.compactflapcc.compat.CompactFlapCapabilities;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(CompactFlapCC.MOD_ID)
public final class CompactFlapCC {
    public static final String MOD_ID = "compactflapcc";

    public CompactFlapCC(IEventBus modEventBus) {
        modEventBus.addListener(CompactFlapCapabilities::registerCapabilities);
    }
}
