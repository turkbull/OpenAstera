package net.minecraft.network.protocol.game;

import net.minecraft.world.entity.Entity;

public final class ServerboundInteractPacketFactory {
    private ServerboundInteractPacketFactory() {
    }

    public static ServerboundAttackPacket attack(Entity entity, boolean usingSecondaryAction) {
        return attack(entity.getId(), usingSecondaryAction);
    }

    public static ServerboundAttackPacket attack(int entityId, boolean usingSecondaryAction) {
        return new ServerboundAttackPacket(entityId);
    }
}
