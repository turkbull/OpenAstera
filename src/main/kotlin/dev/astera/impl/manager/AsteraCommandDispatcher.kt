package dev.astera.impl.manager

import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import com.mojang.brigadier.builder.RequiredArgumentBuilder
import dev.astera.api.core.BooleanConfigs
import dev.astera.api.core.Command
import dev.astera.api.core.Configs
import dev.astera.api.core.EnumConfigs
import dev.astera.api.core.Module
import net.minecraft.commands.suggestions.SuggestionContext

object AsteraCommandDispatcher {
    private val WHITESPACE = Regex("\\s+")

    var dispatcher = CommandDispatcher<SuggestionContext>()

    fun init() {
        dispatcher = CommandDispatcher()
        val prefix = CommandManager.prefix
        CommandManager.commands.forEach { registerCommand(prefix, it) }
        ModuleManager.modules.forEach { registerModule(prefix, it) }
    }

    private fun registerCommand(prefix: String, command: Command) {
        val names = listOf(command.name) + command.aliases
        names.forEach { alias ->
            val builder = LiteralArgumentBuilder.literal<SuggestionContext>(prefix + alias.lowercase())
                .executes { 0 }
                .then(
                    RequiredArgumentBuilder.argument<SuggestionContext, String>(
                        "args",
                        StringArgumentType.greedyString()
                    ).suggests { context, suggestions ->
                        val parts = context.input.split(WHITESPACE)
                        val query = parts.lastOrNull()?.lowercase().orEmpty()
                        command.getSuggestions(parts.drop(1).toTypedArray())
                            .filter { it.lowercase().startsWith(query) }
                            .forEach { suggestions.suggest(it) }
                        suggestions.buildFuture()
                    }.executes { 0 }
                )
            dispatcher.register(builder)
        }
    }

    private fun registerModule(prefix: String, module: Module) {
        val builder = LiteralArgumentBuilder.literal<SuggestionContext>(prefix + module.name.lowercase())
            .executes { 0 }
            .then(LiteralArgumentBuilder.literal<SuggestionContext>("reset").executes { 0 })

        module.configs.forEach { config ->
            val configNode = LiteralArgumentBuilder.literal<SuggestionContext>(
                config.name.replace(" ", "").lowercase()
            ).executes { 0 }.then(valueArgument(config))
            builder.then(configNode)
        }
        dispatcher.register(builder)
    }

    private fun valueArgument(config: Configs<*>): RequiredArgumentBuilder<SuggestionContext, String> {
        return RequiredArgumentBuilder.argument<SuggestionContext, String>(
            "value",
            StringArgumentType.greedyString()
        ).suggests { _, suggestions ->
            val query = suggestions.remaining.lowercase()
            val options = when (config) {
                is BooleanConfigs -> listOf("true", "false")
                is EnumConfigs<*> -> config.modes.map { it.name.lowercase() }
                else -> emptyList()
            }
            options.filter { it.startsWith(query) }.forEach { suggestions.suggest(it) }
            suggestions.buildFuture()
        }.executes { 0 }
    }
}
