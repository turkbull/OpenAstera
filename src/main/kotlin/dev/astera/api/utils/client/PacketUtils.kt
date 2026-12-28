package dev.astera.api.utils.client

import net.minecraft.client.Minecraft
import net.minecraft.network.protocol.Packet
import net.sledge.mixin.injectors.IBlockStatePredictionHandler
import net.sledge.mixin.injectors.IClientLevel

object PacketUtils {
    private val mc: Minecraft get() = Minecraft.getInstance()

    fun sendSequencedPacket(packetCreator: (Int) -> Packet<*>) {
        val level = mc.level ?: return
        val connection = mc.connection ?: return
        val predictionHandler = (level as IClientLevel).asteraGetBlockStatePredictionHandler()
        val pendingUpdateManager = (predictionHandler as IBlockStatePredictionHandler).asteraStartPredicting()

        pendingUpdateManager.use {
            connection.send(packetCreator((it as IBlockStatePredictionHandler).asteraCurrentSequence()))
        }
    }
}
