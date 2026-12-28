package net.sledge.utility;

public interface ISledgeGuiMessage {
    long sledge$getAddedTime();

    boolean sledge$isClientMessage();

    void sledge$setClientMessage(boolean clientMessage);

    String sledge$getClientIdentifier();

    void sledge$setClientIdentifier(String clientIdentifier);
}
