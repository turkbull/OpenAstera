package dev.astera.api.utils.client

import dev.astera.api.core.Configs

open class CoreUtils(
    val name: String,
    val description: String
) {
    val configs = mutableListOf<Configs<*>>()

    fun registerSettings(vararg configs: Configs<*>) {
        this.configs.addAll(configs)
    }

    fun unregisterSettings(vararg configs: Configs<*>) {
        this.configs.removeAll(configs.toSet())
    }
}