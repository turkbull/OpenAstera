package net.sledge.mixin;

import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.sledge.utility.ISledgeGuiMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GuiMessage.Line.class)
public class MixinGuiMessageLine implements ISledgeGuiMessage {
    @Unique
    private final long sledge$addedTime = System.currentTimeMillis();
    @Unique
    private boolean sledge$clientMessage = false;
    @Unique
    private String sledge$clientIdentifier = "";

    @Override
    public long sledge$getAddedTime() {
        return sledge$addedTime;
    }

    @Override
    public boolean sledge$isClientMessage() {
        return sledge$clientMessage;
    }

    @Override
    public void sledge$setClientMessage(boolean clientMessage) {
        this.sledge$clientMessage = clientMessage;
    }

    @Override
    public String sledge$getClientIdentifier() {
        return sledge$clientIdentifier;
    }

    @Override
    public void sledge$setClientIdentifier(String clientIdentifier) {
        this.sledge$clientIdentifier = clientIdentifier;
    }
}
