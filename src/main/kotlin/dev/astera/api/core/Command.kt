package dev.astera.api.core

import dev.astera.api.utils.client.CoreUtils

abstract class Command(
    name: String,
    description: String,
    val syntax: String,
    val aliases: Array<String> = emptyArray()
) : CoreUtils(name, description) {
    abstract fun execute(args: Array<String>)
    open fun getSuggestions(args: Array<String>): List<String> = emptyList()
}