package com.iappyx.launcher.ravenos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.ImageView
import java.io.InputStream

/** Only bundled, digest-verified portrait assets. No network, import, or external storage access. */
internal object RavenResidentPortraitView {
    private fun bounded(input: InputStream, limit: Int): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        val chunk = ByteArray(4096)
        while (true) {
            val n = input.read(chunk)
            if (n < 0) break
            if (n == 0 || out.size() + n > limit) return null
            out.write(chunk, 0, n)
        }
        return out.toByteArray()
    }
    fun load(context: Context, owner: String): Bitmap? {
        if (owner !in RavenResidentPortraits.owners) return null
        return try {
            val raw = context.assets.open(RavenResidentPortraits.ROOT + "portrait-index.tsv")
                .use { bounded(it, 2048) } ?: return null
            val index = RavenResidentPortraits.parse(raw.toString(Charsets.UTF_8))
            val entry = RavenResidentPortraits.select(index, owner, true, true, false) ?: return null
            val bytes = context.assets.open(entry.asset).use { bounded(it, entry.size) } ?: return null
            if (!RavenResidentPortraits.verifies(entry, bytes)) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth != 1536 || bounds.outHeight != 1536 || bounds.outMimeType != "image/png") return null
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = 8 })
        } catch (_: Exception) { null }
    }
    fun make(context: Context, owner: String): ImageView? {
        val bitmap = load(context, owner) ?: return null
        return ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "$owner source portrait"
            setImageBitmap(bitmap)
            isFocusable = false
        }
    }
}
