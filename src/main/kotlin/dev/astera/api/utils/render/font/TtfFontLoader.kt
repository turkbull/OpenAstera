package dev.astera.api.utils.render.font

import net.minecraft.resources.Identifier
import java.nio.file.Path
import java.util.Arrays
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

class TtfFontLoader {
    private val asciiGlyphs = arrayOfNulls<GlyphDescriptor>(ASCII_LIMIT)
    private val asciiAdvances = IntArray(ASCII_LIMIT) { ADVANCE_UNSET }
    private val asciiPendingGlyphs = BooleanArray(ASCII_LIMIT)
    private val glyphs = HashMap<Int, GlyphDescriptor>()
    private val advances = HashMap<Int, Int>()
    private val pendingGlyphs = HashMap<Int, CompletableFuture<TtfGlyph>>()
    private val deferredReadyGlyphs = LinkedHashSet<Int>()
    private val atlases = ArrayList<TtfGlyphAtlas>()
    private var currentAtlas: TtfGlyphAtlas? = null

    val fontFile: TtfFontFile
    var glyphRevision = 0L
        private set
    var atlasRevision = 0L
        private set
    var renderScale = 1.0f
        set(value) {
            field = if (value.isFinite() && value > 0.0f) value else 1.0f
        }
    private var lastDrainFrameId = Long.MIN_VALUE

    constructor(ttfFile: Identifier) {
        fontFile = TtfFontFile(ttfFile)
    }

    constructor(ttfFile: Path) {
        fontFile = TtfFontFile(ttfFile)
    }

    fun requestChars(chars: String) {
        drainReadyGlyphs()
        requestMissingChars(chars)
    }

    fun requestCodepoint(codepoint: Int) {
        drainReadyGlyphs()
        requestMissingCodepoint(codepoint)
    }

    fun prepareChars(chars: String) {
        requestMissingChars(chars)
        drainReadyGlyphs()
    }

    fun checkAndLoadChars(chars: String) {
        var i = 0
        while (i < chars.length) {
            val codepoint = chars.codePointAt(i)
            i += Character.charCount(codepoint)
            loadCodepointImmediately(codepoint)
        }
    }

    fun loadCodepointImmediately(codepoint: Int) {
        if (Character.isWhitespace(codepoint) || getGlyph(codepoint) != null) return

        val pending = removePendingGlyph(codepoint)
        deferredReadyGlyphs.remove(codepoint)
        val glyph = try {
            pending?.join() ?: fontFile.generateGlyph(codepoint)
        } catch (_: RuntimeException) {
            fontFile.generateGlyph(codepoint)
        }
        appendGlyph(codepoint, glyph)
    }

    fun getAdvance(codepoint: Int): Int {
        getGlyph(codepoint)?.let { return it.advance }
        if (isAscii(codepoint)) {
            val cached = asciiAdvances[codepoint]
            if (cached != ADVANCE_UNSET) return cached
            val advance = fontFile.getAdvance(codepoint)
            asciiAdvances[codepoint] = advance
            return advance
        }
        return advances.getOrPut(codepoint) { fontFile.getAdvance(codepoint) }
    }

    fun getGlyph(codepoint: Int): GlyphDescriptor? {
        return if (isAscii(codepoint)) asciiGlyphs[codepoint] else glyphs[codepoint]
    }

    fun destroy() {
        fontFile.destroy()
        atlases.forEach(TtfGlyphAtlas::destroy)
        atlases.clear()
        glyphs.clear()
        advances.clear()
        for (future in pendingGlyphs.values) {
            if (future.isDone && !future.isCompletedExceptionally && !future.isCancelled) {
                TtfGlyphAtlas.freeGlyph(future.join())
            } else {
                future.cancel(false)
            }
        }
        pendingGlyphs.clear()
        deferredReadyGlyphs.clear()
        Arrays.fill(asciiGlyphs, null)
        Arrays.fill(asciiAdvances, ADVANCE_UNSET)
        Arrays.fill(asciiPendingGlyphs, false)
        glyphRevision++
        atlasRevision++
    }

    private fun requestMissingChars(chars: String) {
        var i = 0
        while (i < chars.length) {
            val codepoint = chars.codePointAt(i)
            i += Character.charCount(codepoint)
            requestMissingCodepoint(codepoint)
        }
    }

    private fun requestMissingCodepoint(codepoint: Int) {
        if (
            codepoint == SPACE ||
            codepoint == NEWLINE ||
            getGlyph(codepoint) != null ||
            hasPendingGlyph(codepoint)
        ) {
            return
        }

        putPendingGlyph(codepoint, CompletableFuture.supplyAsync({ fontFile.generateGlyph(codepoint) }, GLYPH_WORKER))
    }

    private fun drainReadyGlyphs() {
        beginUploadFrameIfNeeded()
        if (lastDrainFrameId == globalRenderFrameId) return
        lastDrainFrameId = globalRenderFrameId
        if (pendingGlyphs.isEmpty() && deferredReadyGlyphs.isEmpty()) return

        for ((codepoint, future) in pendingGlyphs) {
            if (future.isDone) {
                deferredReadyGlyphs.add(codepoint)
            }
        }
        if (deferredReadyGlyphs.isEmpty()) return

        val iterator = deferredReadyGlyphs.iterator()
        while (iterator.hasNext() && canUploadMoreGlyphsThisFrame()) {
            val codepoint = iterator.next()
            iterator.remove()

            val future = removePendingGlyph(codepoint)
            if (future != null && !future.isCompletedExceptionally && !future.isCancelled) {
                appendGlyph(codepoint, future.join())
                glyphUploadsThisFrame++
            }
        }
    }

    private fun beginUploadFrameIfNeeded() {
        val frameId = globalRenderFrameId
        if (frameId == uploadFrameId) return

        uploadFrameId = frameId
        glyphUploadsThisFrame = 0
    }

    private fun canUploadMoreGlyphsThisFrame(): Boolean = glyphUploadsThisFrame < maxGlyphUploadsPerFrame

    private fun appendGlyph(codepoint: Int, glyph: TtfGlyph) {
        try {
            val atlas = currentAtlas ?: createNewAtlas()
            var uv = atlas.appendGlyph(glyph)
            val targetAtlas = if (uv == null) {
                val nextAtlas = createNewAtlas()
                uv = nextAtlas.appendGlyph(glyph)
                nextAtlas
            } else {
                atlas
            }

            if (uv != null) {
                val descriptor = GlyphDescriptor(
                    targetAtlas,
                    uv,
                    glyph.width,
                    glyph.height,
                    glyph.xOffset,
                    glyph.yOffset,
                    glyph.advance
                )
                putGlyph(codepoint, descriptor)
                glyphRevision++
            }
        } finally {
            TtfGlyphAtlas.freeGlyph(glyph)
        }
    }

    private fun createNewAtlas(): TtfGlyphAtlas {
        val atlas = TtfGlyphAtlas()
        atlases.add(atlas)
        currentAtlas = atlas
        return atlas
    }

    private fun putGlyph(codepoint: Int, glyph: GlyphDescriptor) {
        if (isAscii(codepoint)) {
            asciiGlyphs[codepoint] = glyph
        } else {
            glyphs[codepoint] = glyph
        }
    }

    private fun putPendingGlyph(codepoint: Int, future: CompletableFuture<TtfGlyph>) {
        pendingGlyphs[codepoint] = future
        if (isAscii(codepoint)) {
            asciiPendingGlyphs[codepoint] = true
        }
    }

    private fun removePendingGlyph(codepoint: Int): CompletableFuture<TtfGlyph>? {
        val future = pendingGlyphs.remove(codepoint)
        if (isAscii(codepoint)) {
            asciiPendingGlyphs[codepoint] = false
        }
        return future
    }

    private fun hasPendingGlyph(codepoint: Int): Boolean {
        return if (isAscii(codepoint)) asciiPendingGlyphs[codepoint] else pendingGlyphs.containsKey(codepoint)
    }

    companion object {
        private const val ASCII_LIMIT = 128
        private const val ADVANCE_UNSET = Int.MIN_VALUE
        private const val DEFAULT_MAX_GLYPH_UPLOADS_PER_FRAME = 8
        private const val SPACE = ' '.code
        private const val NEWLINE = '\n'.code
        private val WORKER_ID = AtomicInteger()
        private val GLYPH_WORKER = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "OpenAstera TTF Glyph Worker ${WORKER_ID.incrementAndGet()}").apply {
                isDaemon = true
            }
        }
        private var globalRenderFrameId = 0L
        private var uploadFrameId = Long.MIN_VALUE
        private var glyphUploadsThisFrame = 0

        var maxGlyphUploadsPerFrame = DEFAULT_MAX_GLYPH_UPLOADS_PER_FRAME
            set(value) {
                field = maxOf(1, value)
            }

        @JvmStatic
        fun beginRenderFrame() {
            globalRenderFrameId++
        }

        private fun isAscii(codepoint: Int): Boolean = codepoint in 0 until ASCII_LIMIT
    }
}
