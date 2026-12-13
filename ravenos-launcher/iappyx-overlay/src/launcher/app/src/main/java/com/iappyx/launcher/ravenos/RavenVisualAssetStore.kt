package com.iappyx.launcher.ravenos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.iappyx.launcher.R

/** Runtime cropper for Raven's canonical 6x6 Digi-Fae reaction atlas. */
object RavenVisualAssetStore {
    // One owner-selected pack, retained across compatible upgrades and excluded from cloud backup.
    private fun orbFile(context: Context) = android.util.AtomicFile(
        java.io.File(context.noBackupFilesDir, "kyu-orb-private.zip")
    )
    private var importedOrb: Map<String, ByteArray>? = null

    fun importOrb(context: Context, uri: android.net.Uri) {
        require(uri.scheme == "content")
        // A document provider may block; never hold the renderer's lock while reading it.
        val bytes = requireNotNull(context.contentResolver.openInputStream(uri)).use(RavenOrbPack::read)
        val verified = RavenOrbPack.verify(bytes)
        synchronized(this) {
            val file = orbFile(context)
            val stream = file.startWrite()
            try {
                stream.write(bytes)
                file.finishWrite(stream)
            } catch (e: Exception) {
                file.failWrite(stream)
                throw e
            }
            require(file.openRead().use(RavenOrbPack::read).contentEquals(bytes))
            importedOrb = verified
        }
    }

    @Synchronized fun openOrb(context: Context, name: String): java.io.InputStream {
        require(name in setOf("kyu-orb-hover.webp", "kyu-orb-expressions.png"))
        val file = orbFile(context)
        if (file.baseFile.exists() || java.io.File(file.baseFile.path + ".bak").exists()) {
            val verified = importedOrb ?: file.openRead().use { input ->
                RavenOrbPack.verify(RavenOrbPack.read(input))
            }.also { importedOrb = it }
            return java.io.ByteArrayInputStream(verified.getValue(name))
        }
        return context.assets.open("ravenos/faeryware/$name")
    }

    private const val COLS = 6
    private const val ROWS = 6
    @Volatile private var atlas: Bitmap? = null

    private val ownerRow = mapOf(
        "KYU" to 0,
        "PAIMON" to 1,
        "LUMA" to 2,
        "NYX" to 3,
        "SYLPH" to 4,
        "QIRA" to 5,
    )

    private val stateCol = mapOf(
        "KYU" to listOf("HI", "LETS_GO", "ON_IT", "HEHE", "BONK", "SUS"),
        "PAIMON" to listOf("HMM", "I_SEE_IT", "EXACTLY", "BIG_BRAIN", "SUS", "ALL_GOOD"),
        "LUMA" to listOf("GOOD_MORNING", "YOU_GOT_THIS", "COMFY", "ITS_OKAY", "BEAUTIFUL", "HOME"),
        "NYX" to listOf("SILENCE", "WATCHING", "UNDERSTOOD", "REST", "NOTED", "LATER"),
        "SYLPH" to listOf("LETS_EXPLORE", "SO_COOL", "IDEA", "ZOOM", "CURIOUS", "NEW_PATH"),
        "QIRA" to listOf("YES", "NO", "SAY_IT", "BOUNDARIES", "EXCUSE_ME", "REAL_TALK"),
    )

    fun reaction(context: Context, owner: String, state: String): Bitmap? {
        val id = owner.uppercase()
        val row = ownerRow[id] ?: return null
        val states = stateCol[id] ?: return null
        val col = states.indexOf(state.uppercase())
        if (col < 0) return null
        val source = atlas ?: synchronized(this) {
            atlas ?: BitmapFactory.decodeResource(context.resources, R.drawable.raven_fae_reaction_atlas)?.also { atlas = it }
        } ?: return null
        val cellW = source.width / COLS
        val cellH = source.height / ROWS
        val x = col * cellW
        val y = row * cellH
        return try { Bitmap.createBitmap(source, x, y, cellW, cellH) } catch (_: Throwable) { null }
    }

    fun hasVisual(owner: String): Boolean = owner.uppercase() in ownerRow
}
