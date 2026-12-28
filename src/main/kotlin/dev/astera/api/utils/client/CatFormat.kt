package dev.astera.api.utils.client

import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.MutableComponent
import net.minecraft.network.chat.Style

object CatFormat {
    private val COLORS = mapOf(
        "black" to "§0", "dark_blue" to "§1", "dark_green" to "§2", "dark_aqua" to "§3",
        "dark_red" to "§4", "dark_purple" to "§5", "gold" to "§6", "gray" to "§7",
        "dark_gray" to "§8", "blue" to "§9", "green" to "§a", "aqua" to "§b",
        "red" to "§c", "light_purple" to "§d", "yellow" to "§e", "white" to "§f",
        "reset" to "§r"
    )

    private val CHAT_FORMATTING_MAP = mapOf(
        "black" to ChatFormatting.BLACK,
        "dark_blue" to ChatFormatting.DARK_BLUE,
        "dark_green" to ChatFormatting.DARK_GREEN,
        "dark_aqua" to ChatFormatting.DARK_AQUA,
        "dark_red" to ChatFormatting.DARK_RED,
        "dark_purple" to ChatFormatting.DARK_PURPLE,
        "gold" to ChatFormatting.GOLD,
        "gray" to ChatFormatting.GRAY,
        "dark_gray" to ChatFormatting.DARK_GRAY,
        "blue" to ChatFormatting.BLUE,
        "green" to ChatFormatting.GREEN,
        "aqua" to ChatFormatting.AQUA,
        "red" to ChatFormatting.RED,
        "light_purple" to ChatFormatting.LIGHT_PURPLE,
        "yellow" to ChatFormatting.YELLOW,
        "white" to ChatFormatting.WHITE
    )

    private val MODIFIERS = mapOf(
        'o' to "§k", 'b' to "§l", 'i' to "§o", 'u' to "§n", 's' to "§m"
    )

    fun translate(text: String): String {
        var output = text

        COLORS.forEach { (name, code) ->
            output = output.replace("{$name}", code, ignoreCase = true)
        }

        val regex = "\\{\\+([obius]+)\\}".toRegex()
        output = regex.replace(output) { match ->
            val mods = match.groupValues[1]
            val sb = StringBuilder()
            mods.forEach { char ->
                MODIFIERS[char]?.let { sb.append(it) }
            }
            sb.toString()
        }

        output = output.replace("{}", "§r")

        val hexRegex = "\\{#([A-Fa-f0-9]{3}|[A-Fa-f0-9]{6})\\}".toRegex()
        output = hexRegex.replace(output) { match ->
            val hex = match.groupValues[1]
            val fullHex = if (hex.length == 3) {
                "${hex[0]}${hex[0]}${hex[1]}${hex[1]}${hex[2]}${hex[2]}"
            } else hex

            val sb = StringBuilder("§x")
            fullHex.forEach { char -> sb.append("§$char") }
            sb.toString()
        }

        return output
    }

    fun toComponent(text: String): Component {
        val root: MutableComponent = Component.empty()
        var currentStyle = Style.EMPTY
        val currentText = StringBuilder()

        fun flush() {
            if (currentText.isNotEmpty()) {
                root.append(Component.literal(currentText.toString()).withStyle(currentStyle))
                currentText.clear()
            }
        }

        var i = 0
        val len = text.length
        while (i < len) {
            val char = text[i]

            if (char == '{') {
                val closeIdx = text.indexOf('}', i)
                if (closeIdx != -1) {
                    val tag = text.substring(i + 1, closeIdx)
                    var handled = false

                    if (tag.equals("reset", ignoreCase = true) || tag.isEmpty()) {
                        flush()
                        currentStyle = Style.EMPTY
                        handled = true
                    } else if (tag.startsWith("#")) {
                        val hexStr = tag.substring(1)
                        val fullHex = if (hexStr.length == 3) {
                            "${hexStr[0]}${hexStr[0]}${hexStr[1]}${hexStr[1]}${hexStr[2]}${hexStr[2]}"
                        } else hexStr

                        val rgb = fullHex.toIntOrNull(16)
                        if (rgb != null) {
                            flush()
                            currentStyle = Style.EMPTY.withColor(rgb)
                            handled = true
                        }
                    } else {
                        val lowerTag = tag.lowercase()
                        CHAT_FORMATTING_MAP[lowerTag]?.let { formatting ->
                            flush()
                            currentStyle = Style.EMPTY.withColor(formatting)
                            handled = true
                        } ?: run {
                            if (tag.startsWith("+")) {
                                var newStyle = currentStyle
                                var modHandled = false
                                tag.substring(1).forEach { mod ->
                                    when (mod) {
                                        'b' -> { newStyle = newStyle.withBold(true); modHandled = true }
                                        'i' -> { newStyle = newStyle.withItalic(true); modHandled = true }
                                        'u' -> { newStyle = newStyle.withUnderlined(true); modHandled = true }
                                        's' -> { newStyle = newStyle.withStrikethrough(true); modHandled = true }
                                        'o' -> { newStyle = newStyle.withObfuscated(true); modHandled = true }
                                    }
                                }
                                if (modHandled) {
                                    flush()
                                    currentStyle = newStyle
                                    handled = true
                                }
                            }
                        }
                    }

                    if (handled) {
                        i = closeIdx + 1
                        continue
                    }
                }
            }

            if (char == '§' && i + 1 < len) {
                val code = text[i + 1].lowercaseChar()
                if (code == 'x' && i + 13 < len) {
                    val hexBuilder = StringBuilder()
                    var valid = true
                    for (k in 0 until 6) {
                        if (text[i + 2 + k * 2] == '§') {
                            hexBuilder.append(text[i + 3 + k * 2])
                        } else {
                            valid = false
                            break
                        }
                    }
                    if (valid) {
                        val rgb = hexBuilder.toString().toIntOrNull(16)
                        if (rgb != null) {
                            flush()
                            currentStyle = Style.EMPTY.withColor(rgb)
                            i += 14
                            continue
                        }
                    }
                }

                val formatting = ChatFormatting.getByCode(code)
                if (formatting != null) {
                    flush()
                    when (formatting) {
                        ChatFormatting.RESET -> currentStyle = Style.EMPTY
                        ChatFormatting.BOLD -> currentStyle = currentStyle.withBold(true)
                        ChatFormatting.ITALIC -> currentStyle = currentStyle.withItalic(true)
                        ChatFormatting.UNDERLINE -> currentStyle = currentStyle.withUnderlined(true)
                        ChatFormatting.STRIKETHROUGH -> currentStyle.withStrikethrough(true)
                        ChatFormatting.OBFUSCATED -> currentStyle.withObfuscated(true)
                        else -> currentStyle = Style.EMPTY.withColor(formatting)
                    }
                    i += 2
                    continue
                }
            }

            currentText.append(char)
            i++
        }

        flush()
        return root
    }
}