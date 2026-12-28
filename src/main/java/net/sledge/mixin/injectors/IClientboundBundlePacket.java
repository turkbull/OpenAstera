package net.sledge.mixin.injectors;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.BundlePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BundlePacket.class)
public interface IClientboundBundlePacket {
    @Accessor("packets")
    Iterable<Packet<?>> getPackets();

    @Mutable
    @Accessor("packets")
    void setPackets(Iterable<Packet<?>> packets);
}
