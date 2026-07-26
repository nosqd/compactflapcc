package dev.compactflapcc.compat;

import dan200.computercraft.api.peripheral.PeripheralCapability;
import dev.qwxon.compactflap.index.CompactFlapBlockEntityTypes;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class CompactFlapCapabilities {
    private CompactFlapCapabilities() {
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
            PeripheralCapability.get(),
            CompactFlapBlockEntityTypes.COMPACT_FLAP_BEARING.get(),
            (bearing, side) -> new CompactFlapPeripheral(bearing)
        );
    }
}
