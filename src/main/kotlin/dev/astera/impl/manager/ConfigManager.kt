package dev.astera.impl.manager

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import dev.astera.api.core.BindConfigs
import dev.astera.api.core.BindMode
import dev.astera.api.core.BooleanConfigs
import dev.astera.api.core.ColorConfigs
import dev.astera.api.core.Configs
import dev.astera.api.core.EnumConfigs
import dev.astera.api.core.GroupConfigs
import dev.astera.api.core.HudElement
import dev.astera.api.core.NumberConfigs
import dev.astera.api.core.StringConfigs
import dev.astera.api.event.EventBus
import dev.astera.api.event.EventHandler
import dev.astera.api.event.impl.client.TickEvent
import dev.astera.impl.modules.core.FontFunction
import net.minecraft.client.Minecraft
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors

object ConfigManager {
    private enum class ConfigType(val folderName: String) {
        ALL("all"),
        MODULES("modules"),
        BIND("bind"),
        COLORS("colors");

        companion object {
            fun fromName(name: String): ConfigType? {
                return entries.firstOrNull { it.name.equals(name, ignoreCase = true) || it.folderName.equals(name, ignoreCase = true) }
            }
        }
    }

    private const val AUTOSAVE_DEBOUNCE_MS = 400L

    private val gson = GsonBuilder().setPrettyPrinting().create()
    private val baseDir: File by lazy { File(Minecraft.getInstance().gameDirectory, "astera") }
    private val configsDir: File by lazy { File(baseDir, "configs") }
    private val allConfigsDir: File by lazy { File(configsDir, "all") }
    private val modulesConfigsDir: File by lazy { File(configsDir, "modules") }
    private val bindConfigsDir: File by lazy { File(configsDir, "bind") }
    private val colorsConfigsDir: File by lazy { File(configsDir, "colors") }
    private val generalFile: File by lazy { File(baseDir, "general.json") }
    private val legacyGeneralFile: File by lazy { File(baseDir, "General.json") }
    private val saveExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "OpenAstera Config Writer").apply { isDaemon = true }
    }

    private var suppressAutosaveDepth = 0
    private var dirsReady = false
    @Volatile private var autosaveDirty = false
    @Volatile private var lastAutosaveSignalMs = 0L

    var activeConfig: String = "default"

    fun init() {
        Configs.onValueChange = { autosave() }
        EventBus.subscribe(this)
        loadConfig()
    }

    fun loadConfig() {
        runCatching {
            withoutAutosave {
                ensureDirs()
                loadGeneral()
                loadAll(activeConfig)
            }
        }.onFailure(Throwable::printStackTrace)
    }

    fun saveConfig() {
        runCatching {
            ensureDirs()
            autosaveDirty = false
            enqueueWrites(
                listOf(
                    configFile(allConfigsDir, activeConfig) to buildAllJson(activeConfig),
                    generalFile to buildGeneralJson()
                ),
                wait = true
            )
        }.onFailure(Throwable::printStackTrace)
    }

    fun loadConfig(name: String) {
        require(isValidConfigName(name)) { "Invalid config name: $name" }
        activeConfig = name
        loadConfig()
    }

    fun saveConfig(name: String) {
        require(isValidConfigName(name)) { "Invalid config name: $name" }
        activeConfig = name
        saveConfig()
    }

    fun loadGeneral() {
        withoutAutosave {
            ensureDirs()
            val sourceFile = when {
                generalFile.exists() -> generalFile
                legacyGeneralFile.exists() -> legacyGeneralFile
                else -> return
            }

            val configObject = readJsonObject(sourceFile) ?: return

            if (configObject.has("Config")) {
                val loadedConfig = configObject.get("Config").asString
                if (isValidConfigName(loadedConfig)) {
                    activeConfig = loadedConfig
                }
            }

            if (configObject.has("Prefix")) {
                CommandManager.prefix = configObject.get("Prefix").asString
            }
        }
    }

    fun saveGeneral() {
        ensureDirs()
        writeJson(generalFile, buildGeneralJson())
    }

    private fun buildGeneralJson(): JsonObject {
        val configObject = JsonObject()
        configObject.addProperty("Config", activeConfig)
        configObject.addProperty("Prefix", CommandManager.prefix)
        return configObject
    }

    fun loadModules(config: String) {
        loadAll(config)
    }

    fun saveModules(config: String) {
        saveAll(config)
    }

    fun saveModulesOnly(config: String) {
        ensureDirs()

        val configObject = JsonObject()
        configObject.addProperty("Config", config)

        val modulesObject = JsonObject()
        ModuleManager.modules.forEach { module ->
            val moduleObject = JsonObject()
            moduleObject.addProperty("Status", module.enabled)
            moduleObject.addProperty("Expanded", module.expanded)
            moduleObject.addProperty("ArrayListVisible", module.arrayListVisible)

            if (module is HudElement) {
                writeHudElement(moduleObject, module)
            }

            val settingsObject = JsonObject()
            writeSettings(settingsObject, module.configs) { setting -> setting !is ColorConfigs }

            moduleObject.add("Settings", settingsObject)
            modulesObject.add(module.name, moduleObject)
        }

        configObject.add("Modules", modulesObject)
        writeJson(configFile(modulesConfigsDir, config), configObject)
    }

    fun loadModulesOnly(config: String) {
        withoutAutosave {
            val configObject = readJsonObject(configFile(modulesConfigsDir, config)) ?: return
            val modulesObject = configObject.getAsJsonObject("Modules") ?: return

            ModuleManager.modules.forEach { module ->
                runCatching {
                    if (!modulesObject.has(module.name)) {
                        module.restoreEnabledStateSilently(false)
                        return@runCatching
                    }

                    val moduleObject = modulesObject.getAsJsonObject(module.name)
                    applyModuleStatus(module, moduleObject)
                    applyHudElement(module, moduleObject)

                    val settingsObject = moduleObject.getAsJsonObject("Settings") ?: return@runCatching
                    applySettings(settingsObject, module.configs) { setting -> setting !is ColorConfigs }

                    if (module === FontFunction && module.enabled) {
                        FontFunction.updateFontRenderer()
                    }
                }.onFailure(Throwable::printStackTrace)
            }
        }
    }

    fun saveBindsOnly(config: String) {
        ensureDirs()

        val configObject = JsonObject()
        configObject.addProperty("Config", config)

        val bindsObject = JsonObject()
        ModuleManager.modules.forEach { module ->
            val bindObject = JsonObject()
            bindObject.addProperty("Keybind", module.keyBind)
            bindObject.addProperty("BindMode", module.bindMode.name)
            bindsObject.add(module.name, bindObject)
        }

        configObject.add("Binds", bindsObject)
        writeJson(configFile(bindConfigsDir, config), configObject)
    }

    fun loadBindsOnly(config: String) {
        withoutAutosave {
            val configObject = readJsonObject(configFile(bindConfigsDir, config)) ?: return
            val bindsObject = configObject.getAsJsonObject("Binds") ?: return

            ModuleManager.modules.forEach { module ->
                if (!bindsObject.has(module.name)) return@forEach
                val bindObject = bindsObject.getAsJsonObject(module.name)
                if (bindObject.has("Keybind")) {
                    module.keyBind = bindObject.get("Keybind").asInt
                }
                if (bindObject.has("BindMode")) {
                    module.bindMode = parseBindMode(bindObject.get("BindMode").asString)
                }
            }
        }
    }

    fun saveColorsOnly(config: String) {
        ensureDirs()

        val configObject = JsonObject()
        configObject.addProperty("Config", config)

        val colorsObject = JsonObject()
        ModuleManager.modules.forEach { module ->
            writeColorSettings(colorsObject, module.name, module.configs)
        }

        configObject.add("Colors", colorsObject)
        writeJson(configFile(colorsConfigsDir, config), configObject)
    }

    fun loadColorsOnly(config: String) {
        withoutAutosave {
            val configObject = readJsonObject(configFile(colorsConfigsDir, config)) ?: return
            val colorsObject = configObject.getAsJsonObject("Colors") ?: return

            ModuleManager.modules.forEach { module ->
                applyColorSettings(colorsObject, module.name, module.configs)
            }
        }
    }

    fun saveAll(config: String) {
        ensureDirs()

        val configObject = buildAllJson(config)
        writeJson(configFile(allConfigsDir, config), configObject)

        activeConfig = config
        saveGeneral()
    }

    private fun buildAllJson(config: String): JsonObject {
        val configObject = JsonObject()
        configObject.addProperty("Config", config)

        val modulesObject = JsonObject()
        ModuleManager.modules.forEach { module ->
            val moduleObject = JsonObject()
            moduleObject.addProperty("Status", module.enabled)
            moduleObject.addProperty("Keybind", module.keyBind)
            moduleObject.addProperty("BindMode", module.bindMode.name)
            moduleObject.addProperty("Expanded", module.expanded)
            moduleObject.addProperty("ArrayListVisible", module.arrayListVisible)

            if (module is HudElement) {
                writeHudElement(moduleObject, module)
            }

            val settingsObject = JsonObject()
            writeSettings(settingsObject, module.configs) { true }

            moduleObject.add("Settings", settingsObject)
            modulesObject.add(module.name, moduleObject)
        }

        configObject.add("Modules", modulesObject)
        return configObject
    }

    fun loadAll(config: String) {
        withoutAutosave {
            val configObject = readJsonObject(configFile(allConfigsDir, config)) ?: return
            val modulesObject = configObject.getAsJsonObject("Modules") ?: return

            ModuleManager.modules.forEach { module ->
                runCatching {
                    if (!modulesObject.has(module.name)) {
                        module.restoreEnabledStateSilently(false)
                        return@runCatching
                    }

                    val moduleObject = modulesObject.getAsJsonObject(module.name)
                    applyModuleStatus(module, moduleObject)
                    applyModuleBind(module, moduleObject)
                    applyHudElement(module, moduleObject)

                    val settingsObject = moduleObject.getAsJsonObject("Settings") ?: return@runCatching
                    applySettings(settingsObject, module.configs) { true }

                    if (module === FontFunction && module.enabled) {
                        FontFunction.updateFontRenderer()
                    }
                }.onFailure(Throwable::printStackTrace)
            }

            activeConfig = config
            saveGeneral()
        }
    }

    fun autosave() {
        if (suppressAutosaveDepth > 0) return
        autosaveDirty = true
        lastAutosaveSignalMs = System.currentTimeMillis()
    }

    @EventHandler
    fun onTick(event: TickEvent) {
        if (!autosaveDirty) return
        if (System.currentTimeMillis() - lastAutosaveSignalMs < AUTOSAVE_DEBOUNCE_MS) return
        flushAutosaveAsync()
    }

    private fun flushAutosaveAsync() {
        if (!autosaveDirty) return
        autosaveDirty = false
        runCatching {
            ensureDirs()
            val configName = activeConfig
            enqueueWrites(
                listOf(
                    configFile(allConfigsDir, configName) to buildAllJson(configName),
                    generalFile to buildGeneralJson()
                ),
                wait = false
            )
        }.onFailure(Throwable::printStackTrace)
    }

    fun listConfigs(): List<String> {
        ensureDirs()
        return listConfigs(ConfigType.ALL)
    }

    fun listConfigs(type: String): List<String> {
        ensureDirs()
        val configType = ConfigType.fromName(type) ?: return emptyList()
        return listConfigs(configType)
    }

    fun configExists(type: String, name: String): Boolean {
        val configType = ConfigType.fromName(type) ?: return false
        return runCatching { configFile(directoryFor(configType), name).exists() }.getOrDefault(false)
    }

    private fun listConfigs(type: ConfigType): List<String> {
        return directoryFor(type)
            .listFiles()
            ?.asSequence()
            ?.filter { it.isFile && it.extension.equals("json", ignoreCase = true) }
            ?.map { it.nameWithoutExtension }
            ?.sortedBy { it.lowercase() }
            ?.toList()
            ?: emptyList()
    }

    private fun serializeSetting(setting: Configs<*>): JsonElement {
        return when (setting) {
            is BooleanConfigs -> gson.toJsonTree(setting.getValue())
            is NumberConfigs -> gson.toJsonTree(setting.getValue())
            is EnumConfigs<*> -> gson.toJsonTree(setting.getValue().name)
            is StringConfigs -> gson.toJsonTree(setting.getValue())
            is BindConfigs -> gson.toJsonTree(setting.getValue())
            is ColorConfigs -> serializeColorSetting(setting)
            else -> gson.toJsonTree(setting.getValue().toString())
        }
    }

    private fun serializeColorSetting(setting: ColorConfigs): JsonElement {
        val colorObject = JsonObject()
        colorObject.addProperty("Value", setting.getValue())
        colorObject.addProperty("Rainbow", setting.isRainbow)
        colorObject.addProperty("Sync", setting.isSync)
        colorObject.addProperty("HasAlpha", setting.hasAlpha)
        val savedArray = JsonArray()
        setting.savedColors.forEach { color ->
            if (color != null) savedArray.add(color) else savedArray.add(com.google.gson.JsonNull.INSTANCE)
        }
        colorObject.add("SavedColors", savedArray)
        return colorObject
    }

    private fun writeSettings(
        target: JsonObject,
        settings: List<Configs<*>>,
        include: (Configs<*>) -> Boolean
    ) {
        settings.forEach { setting ->
            when (setting) {
                is GroupConfigs -> {
                    val groupObject = JsonObject()
                    writeSettings(groupObject, setting.configs, include)
                    if (groupObject.size() > 0) {
                        target.add(setting.name, groupObject)
                    }
                }
                else -> {
                    if (include(setting)) {
                        target.add(setting.name, serializeSetting(setting))
                    }
                }
            }
        }
    }

    private fun applySettings(
        source: JsonObject,
        settings: List<Configs<*>>,
        include: (Configs<*>) -> Boolean
    ) {
        settings.forEach { setting ->
            when (setting) {
                is GroupConfigs -> {
                    val groupElement = source.get(setting.name)
                    if (groupElement?.isJsonObject == true) {
                        applySettings(groupElement.asJsonObject, setting.configs, include)
                    } else {
                        applySettings(source, setting.configs, include)
                    }
                }
                else -> {
                    if (!include(setting)) return@forEach
                    val element = source.get(setting.name) ?: return@forEach
                    applySetting(setting, element)
                }
            }
        }
    }

    private fun writeColorSettings(target: JsonObject, path: String, settings: List<Configs<*>>) {
        settings.forEach { setting ->
            when (setting) {
                is GroupConfigs -> writeColorSettings(target, "$path.${setting.name}", setting.configs)
                is ColorConfigs -> target.add("$path.${setting.name}", serializeColorSetting(setting))
            }
        }
    }

    private fun applyColorSettings(source: JsonObject, path: String, settings: List<Configs<*>>) {
        settings.forEach { setting ->
            when (setting) {
                is GroupConfigs -> applyColorSettings(source, "$path.${setting.name}", setting.configs)
                is ColorConfigs -> {
                    val element = source.get("$path.${setting.name}")
                        ?: source.get("${path.substringBefore('.')}.${setting.name}")
                        ?: return@forEach
                    applySetting(setting, element)
                }
            }
        }
    }

    private fun applyModuleStatus(module: dev.astera.api.core.Module, moduleObject: JsonObject) {
        if (moduleObject.has("Status")) {
            val shouldEnable = moduleObject.get("Status").asBoolean
            module.restoreEnabledStateSilently(shouldEnable)
        }

        if (moduleObject.has("Expanded")) {
            module.expanded = moduleObject.get("Expanded").asBoolean
        } else if (moduleObject.has("expanded")) {
            module.expanded = moduleObject.get("expanded").asBoolean
        }

        module.arrayListVisible = when {
            moduleObject.has("ArrayListVisible") -> moduleObject.get("ArrayListVisible").asBoolean
            moduleObject.has("arrayListVisible") -> moduleObject.get("arrayListVisible").asBoolean
            else -> false
        }
    }

    private fun applyModuleBind(module: dev.astera.api.core.Module, moduleObject: JsonObject) {
        when {
            moduleObject.has("Keybind") -> module.keyBind = moduleObject.get("Keybind").asInt
            moduleObject.has("keybind") -> module.keyBind = moduleObject.get("keybind").asInt
        }

        when {
            moduleObject.has("BindMode") -> module.bindMode = parseBindMode(moduleObject.get("BindMode").asString)
            moduleObject.has("bindMode") -> module.bindMode = parseBindMode(moduleObject.get("bindMode").asString)
        }
    }

    private fun applyHudElement(module: dev.astera.api.core.Module, moduleObject: JsonObject) {
        if (module !is HudElement) return

        if (moduleObject.has("AnchorX")) module.anchorX = moduleObject.get("AnchorX").asFloat
        if (moduleObject.has("AnchorY")) module.anchorY = moduleObject.get("AnchorY").asFloat
        if (moduleObject.has("anchorX")) module.anchorX = moduleObject.get("anchorX").asFloat
        if (moduleObject.has("anchorY")) module.anchorY = moduleObject.get("anchorY").asFloat

        if (moduleObject.has("AlignmentX")) {
            module.alignmentX = parseEnum(moduleObject.get("AlignmentX").asString, module.alignmentX)
        }
        if (moduleObject.has("AlignmentY")) {
            module.alignmentY = parseEnum(moduleObject.get("AlignmentY").asString, module.alignmentY)
        }
        if (moduleObject.has("alignmentX")) {
            module.alignmentX = parseEnum(moduleObject.get("alignmentX").asString, module.alignmentX)
        }
        if (moduleObject.has("alignmentY")) {
            module.alignmentY = parseEnum(moduleObject.get("alignmentY").asString, module.alignmentY)
        }
    }

    private fun writeHudElement(moduleObject: JsonObject, module: HudElement) {
        moduleObject.addProperty("AnchorX", module.anchorX)
        moduleObject.addProperty("AnchorY", module.anchorY)
        moduleObject.addProperty("AlignmentX", module.alignmentX.name)
        moduleObject.addProperty("AlignmentY", module.alignmentY.name)
    }

    private fun applySetting(setting: Configs<*>, element: JsonElement) {
        try {
            when (setting) {
                is BooleanConfigs -> setting.setValue(element.asBoolean)
                is NumberConfigs -> setting.setValue(element.asDouble)
                is StringConfigs -> setting.setValue(element.asString)
                is BindConfigs -> setting.setValue(element.asInt)
                is ColorConfigs -> applyColorSetting(setting, element)
                is EnumConfigs<*> -> applyEnumSetting(setting, element.asString)
                is GroupConfigs -> Unit
            }
        } catch (_: Exception) {
        }
    }

    private fun applyColorSetting(setting: ColorConfigs, element: JsonElement) {
        if (element.isJsonObject) {
            val colorObject = element.asJsonObject
            if (colorObject.has("Value")) {
                setting.setValue(colorObject.get("Value").asInt)
            }
            if (colorObject.has("Rainbow")) {
                setting.isRainbow = colorObject.get("Rainbow").asBoolean
            }
            if (colorObject.has("Sync")) {
                setting.isSync = colorObject.get("Sync").asBoolean
            }
            if (colorObject.has("SavedColors") && colorObject.get("SavedColors").isJsonArray) {
                val array = colorObject.getAsJsonArray("SavedColors")
                for (i in 0 until minOf(5, array.size())) {
                    val el = array.get(i)
                    setting.savedColors[i] = if (el == null || el.isJsonNull) null else el.asInt
                }
            } else if (colorObject.has("SavedColor")) {
                setting.savedColors[0] = colorObject.get("SavedColor").asInt
            }
            return
        }

        if (element.isJsonPrimitive) {
            setting.setValue(
                runCatching { element.asInt }
                    .getOrElse { element.asString.toInt() }
            )
        }
    }

    private fun applyEnumSetting(setting: EnumConfigs<*>, rawValue: String) {
        val match = setting.modes.firstOrNull { it.name.equals(rawValue, ignoreCase = true) } ?: return
        @Suppress("UNCHECKED_CAST")
        (setting as Configs<Enum<*>>).setValue(match)
    }

    private fun parseBindMode(name: String): BindMode {
        return runCatching { BindMode.valueOf(name.uppercase()) }.getOrDefault(BindMode.TOGGLE)
    }

    private fun <T : Enum<T>> parseEnum(name: String, fallback: T): T {
        return fallback.declaringJavaClass.enumConstants.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: fallback
    }

    private fun directoryFor(type: ConfigType): File {
        return when (type) {
            ConfigType.ALL -> allConfigsDir
            ConfigType.MODULES -> modulesConfigsDir
            ConfigType.BIND -> bindConfigsDir
            ConfigType.COLORS -> colorsConfigsDir
        }
    }

    private fun isValidConfigName(name: String): Boolean {
        if (name.isEmpty() || name.length > 64) return false
        if (name == "." || name == ".." || name.startsWith(".")) return false
        if (name.contains('/') || name.contains('\\') || name.contains("..")) return false
        return name.none { it.isISOControl() }
    }

    private fun configFile(directory: File, config: String): File {
        require(isValidConfigName(config)) { "Invalid config name: $config" }
        return File(directory, "$config.json")
    }

    private inline fun <T> withoutAutosave(block: () -> T): T {
        suppressAutosaveDepth++
        return try {
            block()
        } finally {
            suppressAutosaveDepth--
        }
    }

    private fun ensureDirs() {
        if (dirsReady) return
        if (!baseDir.exists()) baseDir.mkdirs()
        if (!configsDir.exists()) configsDir.mkdirs()
        if (!allConfigsDir.exists()) allConfigsDir.mkdirs()
        if (!modulesConfigsDir.exists()) modulesConfigsDir.mkdirs()
        if (!bindConfigsDir.exists()) bindConfigsDir.mkdirs()
        if (!colorsConfigsDir.exists()) colorsConfigsDir.mkdirs()
        migrateLegacyConfigs()
        dirsReady = true
    }

    private fun migrateLegacyConfigs() {
        configsDir.listFiles()
            ?.filter { it.isFile && it.extension.equals("json", ignoreCase = true) }
            ?.forEach { legacyConfig ->
                val migratedConfig = File(allConfigsDir, legacyConfig.name)
                if (!migratedConfig.exists()) {
                    legacyConfig.copyTo(migratedConfig, overwrite = false)
                }
            }
    }

    private fun readJsonObject(file: File): JsonObject? {
        if (!file.exists()) return null
        return runCatching {
            InputStreamReader(FileInputStream(file), StandardCharsets.UTF_8).use { reader ->
                JsonParser.parseReader(reader).asJsonObject
            }
        }.getOrElse {
            it.printStackTrace()
            null
        }
    }

    private fun writeJson(file: File, jsonObject: JsonObject) {
        enqueueWrites(listOf(file to jsonObject), wait = true)
    }

    private fun enqueueWrites(writes: List<Pair<File, JsonObject>>, wait: Boolean) {
        val task = Runnable {
            try {
                writes.forEach { (file, json) -> writeJsonImmediate(file, json) }
            } catch (t: Throwable) {
                if (wait) throw t else t.printStackTrace()
            }
        }
        val future = saveExecutor.submit(task)
        if (wait) {
            try {
                future.get()
            } catch (e: ExecutionException) {
                throw e.cause ?: e
            }
        }
    }

    private fun writeJsonImmediate(file: File, jsonObject: JsonObject) {
        val parent = file.parentFile
        if (parent != null && !parent.exists()) parent.mkdirs()

        val tempFile = File(parent, "${file.name}.tmp")
        OutputStreamWriter(FileOutputStream(tempFile), StandardCharsets.UTF_8).use { writer ->
            writer.write(gson.toJson(jsonObject))
        }

        try {
            Files.move(
                tempFile.toPath(),
                file.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE
            )
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(tempFile.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }
}
