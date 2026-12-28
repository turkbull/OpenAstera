package net.sledge.mixin.injectors;

import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientboundSetEntityMotionPacket.class)
public interface IClientboundSetEntityMotionPacket {
    @Accessor("id")
    int getId();

    @Accessor("movement")
    Vec3 getMovement();

    @Mutable
    @Accessor("movement")
    void setMovement(Vec3 movement);
}
