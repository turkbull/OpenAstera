package net.sledge.mixin.injectors;

import net.minecraft.network.protocol.game.ClientboundAddEntityMotionPacket;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientboundAddEntityMotionPacket.class)
public interface IClientboundAddEntityMotionPacket {
    @Mutable
    @Accessor("impulse")
    void setImpulse(Vec3 impulse);
}
