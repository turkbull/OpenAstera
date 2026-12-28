@file:Suppress("CAST_NEVER_SUCCEEDS")

package dev.astera.api.utils.client

import dev.astera.api.core.BindMode
import dev.astera.impl.modules.core.ColorsFunction
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.chat.GuiMessage
import net.minecraft.client.multiplayer.chat.GuiMessageSource
import net.minecraft.client.multiplayer.chat.GuiMessageTag
import net.minecraft.network.chat.Component
import net.minecraft.util.Mth
import net.sledge.mixin.accessors.ChatComponentAccessor
import net.sledge.utility.ISledgeGuiMessage

object ChatUtils {
    private const val MAX_CHAT_HISTORY = 100

    private enum class NotificationTone(val badge: String?) {
        DEFAULT(null),
        SYSTEM("{dark_blue}[{blue}?{dark_blue}]"),
        SUCCESS("{dark_green}[{green}+{dark_green}]"),
        ERROR("{dark_red}[{red}!!{dark_red}]")
    }

    fun sendMessage(message: String) {
        sendNotification(message, NotificationTone.DEFAULT)
    }

    fun sendToggleMessage(moduleName: String, enabled: Boolean, bindMode: BindMode = BindMode.TOGGLE) {
        val stateColor = if (enabled) "{green}" else "{red}"
        val messageText = if (enabled && bindMode == BindMode.HOLD) {
            "$stateColor$moduleName {yellow}Holding{reset}"
        } else {
            "$stateColor$moduleName{reset}"
        }
        sendNotification(
            messageText,
            NotificationTone.DEFAULT,
            identifier = "toggle:$moduleName",
        )
    }

    fun sendSystemMessage(message: String) {
        sendNotification("{gray}$message", NotificationTone.SYSTEM)
    }

    fun sendSuccessMessage(message: String) {
        sendNotification("{green}$message", NotificationTone.SUCCESS)
    }

    fun sendErrorMessage(message: String) {
        sendNotification("{red}$message", NotificationTone.ERROR)
    }

    private fun sendNotification(
        message: String,
        tone: NotificationTone,
        identifier: String = "",
    ) {
        val mc = Minecraft.getInstance()
        if (mc.player == null) return

        val component = buildTranslatedComponent(message, tone)
        addClientChatMessage(component, identifier)
    }

    private fun buildRawPrefix(tone: NotificationTone): String {
        val watermarkText = "[OpenAstera]"
        val watermarkFormatted = buildString {
            watermarkText.forEachIndexed { index, char ->
                val color = ColorsFunction.getColor(index * 15)
                val hex = String.format("%06x", color and 0xFFFFFF)
                append("{#$hex}").append(char)
            }
            append("{reset}")
        }
        return buildString {
            append(watermarkFormatted)
            tone.badge?.let {
                append(" ")
                append(it)
                append("{reset}")
            }
            append(" ")
        }
    }

    private fun buildTranslatedComponent(message: String, tone: NotificationTone): Component {
        val rawPrefix = buildRawPrefix(tone)
        return CatFormat.toComponent(rawPrefix + message)
    }

    private fun addClientChatMessage(component: Component, identifier: String) {
        val mc = Minecraft.getInstance()
        val chat = mc.gui.hud.chat
        val accessor = chat as ChatComponentAccessor

        if (identifier.isNotBlank()) {
            deleteClientMessage(identifier)
        }

        val tag = if (mc.hasSingleplayerServer()) GuiMessageTag.systemSinglePlayer() else GuiMessageTag.system()
        val guiMessage = GuiMessage(mc.gui.hud.guiTicks, component, null, GuiMessageSource.SYSTEM_CLIENT, tag)
        (guiMessage as ISledgeGuiMessage).apply {
            `sledge$setClientMessage`(true)
            `sledge$setClientIdentifier`(identifier)
        }

        val lineWidth = Mth.floor(accessor.invokeGetWidth().toDouble() / accessor.invokeGetScale())
        val splitLines = guiMessage.splitLines(mc.font, lineWidth)

        for (index in splitLines.indices) {
            if (chat.isChatFocused && accessor.chatScrollbarPos > 0) {
                accessor.setNewMessageSinceScroll(true)
                chat.scrollChat(1)
            }

            val line = GuiMessage.Line(
                guiMessage,
                splitLines[index],
                index == splitLines.lastIndex,
            )

            (line as ISledgeGuiMessage).apply {
                `sledge$setClientMessage`(true)
                `sledge$setClientIdentifier`(identifier)
            }

            accessor.trimmedMessages.addFirst(line)
        }

        trimHistory(accessor.trimmedMessages)

        accessor.allMessages.addFirst(guiMessage)
        trimHistory(accessor.allMessages)
    }

    private fun deleteClientMessage(identifier: String) {
        val mc = Minecraft.getInstance()
        if (mc.player == null) return

        val accessor = mc.gui.hud.chat as ChatComponentAccessor

        accessor.allMessages.removeIf {
            val metadata = it as? ISledgeGuiMessage ?: return@removeIf false
            metadata.`sledge$isClientMessage`() && metadata.`sledge$getClientIdentifier`() == identifier
        }

        accessor.trimmedMessages.removeIf {
            val metadata = it as? ISledgeGuiMessage ?: return@removeIf false
            metadata.`sledge$isClientMessage`() && metadata.`sledge$getClientIdentifier`() == identifier
        }
    }

    private fun <T> trimHistory(messages: MutableList<T>) {
        while (messages.size > MAX_CHAT_HISTORY) {
            messages.removeLast()
        }
    }
}
