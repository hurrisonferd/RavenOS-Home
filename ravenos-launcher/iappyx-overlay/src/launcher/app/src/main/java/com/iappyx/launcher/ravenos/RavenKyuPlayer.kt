package com.iappyx.launcher.ravenos

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.view.View
import java.security.MessageDigest
import java.util.concurrent.Executors
import kotlin.math.cos
import kotlin.math.roundToInt

/** The animation clock belongs to the orb, never to an individual face. */
internal class RavenKyuPlayer(context: Context, private val chibi: Boolean = false) : View(context) {
    companion object {
        private const val ORB_CELL = 176
        private const val CHIBI_CELL = 256
        private const val CHIBI_ID = -1
        private const val CHIBI_BYTES = 1316527
        private const val CHIBI_HASH = "a72c9c3e3a8a0d313bb9737780ddbd08ba3ff2843a3084a6a236172f0597c8a9"
        private const val CHIBI_PATH = "ravenos/faeryware/chibi-hover.png"
        private fun chibiBytes(c: Context): ByteArray = c.assets.open(CHIBI_PATH).use { stream ->
            require(stream.available() == CHIBI_BYTES)
            val bytes = stream.readBytes()
            require(bytes.size == CHIBI_BYTES && digest(bytes) == CHIBI_HASH)
            bytes
        }
        private fun digest(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) }
        fun chibiAvailable(c: Context): Boolean = runCatching {
            val bytes = chibiBytes(c)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
            bounds.outWidth == CHIBI_CELL*4 && bounds.outHeight == CHIBI_CELL*4
        }.getOrDefault(false)
        const val FADE = 240L
        val digests = mapOf(
        4883 to "147fa55337b389a9f437c5c24544d6ec68ad307daab48c44641e90c2ba607b90",
        5494 to "f0589fec928ffc9247d94fe5ce903f781d9ab5944f68acb1dc2150591f98b180",
        5495 to "12d4d9539af290120280eda93c7a0b0f4547ba72934c8616f92e906f5135116b",
        5496 to "5355ebf5eedd5dd2be9367ebab2fd5bd425d3ab3f8ea239e00dac8ae565fecd2",
        5498 to "17f6938c86059868c6fb5415c53f4a726c0d7372398bed2b5f75c3ba5e2093a0",
        5499 to "4735b95801e1eaa0882e715e2d82db2c8ea92e92f620bca8bff7d374aea991c9",
        5500 to "6ddfce99c4190d8b79ef3d011e3c0f9c48f9830cef06c4fbde84b3eb1ee74e47",
        5501 to "51126b5b2b54a726e26bf136e1abe20853496fa43fb908ad02b07d4b6c586906",
        5502 to "74e17ed20f9436d0738af7a42b3eef17f7fb9559b1821167eabc0397648c377c",
        5503 to "eab8764f1394c7f8802e5caa32df9c2715122336ae0e7b17b635e79dee2ef242",
        5504 to "97f2d9b19bcb7cd766e1e5f0d8fb04384d43941fcb67a8c4f96060c19cf3aba5",
        5505 to "567061b935afab5213451d10bbb3f5ef00aa680f653c7e3057942f4be6d1973c",
        5506 to "597871ea13a029ce764964a8c3467d9ea247f423ed8a656349eccfb5bd8976fa",
        5507 to "1cc5c9a96e49152c50ce4a8c1ae8456cf0d9cec19da3bb58a6fa4a0cdf54c7dc",
        5508 to "6ab835475ae1d4b707cc5650623f45694eeee0866b6d015afaee0a9e8e19ea70",
        5509 to "b569a114af5ffe47354fee48cb2d9b5f5fe85d8e704124ef555e3a9c646d0f77",
        5510 to "b03a33e663de27c108d63e74548bec424f5ae84710c3b5e13f922703421a108f",
        5513 to "ee5475ea23c6c4bd477f4cd30f658fa5c52087448b41d926f3d05915d283370a",
        5514 to "2587338034b2b0851c28de336e860b2922631029051502585e95fb985ad87c4f",
        5515 to "473635a2d552298dfad227c1b2aad94acf0d08420a7a0f6f6fdd220de54bd7f0",
        5516 to "6e07e29704d09107c9704fedc5183cec38ae420b9ede9dc98dbc8718a4bbdeeb",
        5517 to "158c02295d1eb0841636d08c06ba7b06ccb2761fcf69e18925efbf2538031365",
        5518 to "3f3fa2732186e54803de70dbfc957324088397fd86142ee064deed394e099c0e",
        5519 to "2a1249a7ed6eb609f87a4a69f15ddf4c40143fc9f07e0209c7301cd0cd3af13a",
        5520 to "25390632ce071eba17f4a6c886e8f283d5522986dfbaa3f479f4cb30e10102cd",
        5521 to "e65394706a3c82965f50d595f6497a4ffb9bf9820fba236765046a98fd1dc273",
        5522 to "f744755ebefec4978bc4048afad1acaa8e11555bc02b4498afd35d054926bb3f",
        5523 to "0e8efad71ba942924697f871f700430deb68068accba31d90510f4945934fdee",
        5524 to "08db5e301df8a36446bb7a5aaae40c317065c091749c8f475ef7a3d61af11201",
        5525 to "1e37846d4bda63fad9c0ce495e20740e36798a0d3fc207a610c41c71961d8869",
        )
    }
    private class Sheet(val id: Int, val bitmap: Bitmap, val cell: Int = ORB_CELL, val stabilize: Boolean = true) {
        val dx = FloatArray(16)
        val dy = FloatArray(16)
        init {
            require(bitmap.width == cell * 4 && bitmap.height == cell * 4)
            // Anchor the opaque silhouette. Keep some of the artist's bob and wing motion.
            val pixels = IntArray(cell * cell)
            for (i in 0..15) {
                bitmap.getPixels(pixels,0,cell,(i%4)*cell,(i/4)*cell,cell,cell)
                var x = 0L
                var y = 0L
                var n = 0
                for (j in pixels.indices) if ((pixels[j] ushr 24) >= 128) {
                    x += j % cell
                    y += j / cell
                    n++
                }
                require(n > 0)
                if (stabilize) {
                    dx[i] = ((87.5f - x.toFloat()/n)*.7f).coerceIn(-6f,6f)
                    dy[i] = ((90f - y.toFloat()/n)*.76f).coerceIn(-14f,14f)
                }
            }
        }
    }

    private fun load(id: Int): Sheet {
        if (chibi) {
            require(id == CHIBI_ID)
            val bytes = chibiBytes(context)
            return Sheet(id, requireNotNull(BitmapFactory.decodeByteArray(bytes,0,bytes.size)), CHIBI_CELL, false)
        }
        val bytes = context.assets.open("ravenos/faeryware/kyu-$id.png").use {
            require(it.available() in 1..1048576)
            it.readBytes()
        }
        val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) }
        require(hash == digests[id])
        return Sheet(id,requireNotNull(BitmapFactory.decodeByteArray(bytes,0,bytes.size)))
    }

    private val idle = load(if (chibi) CHIBI_ID else RavenKyuCycle.IDLE)
    private var current = idle
    private var previous: Sheet? = null
    private var changed = 0L
    private val worker = Executors.newSingleThreadExecutor()
    private var request = 0
    private var job: java.util.concurrent.Future<*>? = null
    private val start = SystemClock.uptimeMillis()
    private var moving = false
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val src = Rect()
    private val dst = RectF()
    private fun swap(sheet: Sheet) {
        if (current.id == sheet.id) return
        previous = if (moving) current else null
        current = sheet
        changed = SystemClock.uptimeMillis()
        invalidate()
    }
    fun select(id: Int) {
        // Pilot only: no orb clips or unregistered pose transitions in Chibi form.
        if (chibi) return
        val ticket = ++request
        job?.cancel(false)
        if (id == idle.id || !moving) return swap(idle)
        if (current.id == id) return
        job = worker.submit {
            val sheet = try { load(id) } catch (_: Exception) { idle }
            post { if (ticket == request && moving && isAttachedToWindow) swap(sheet) }
        }
    }
    fun motion(on: Boolean) {
        moving = on
        if (!on) {
            previous = null
            select(idle.id)
        }
        invalidate()
    }
    fun close() {
        motion(false)
        worker.shutdownNow()
    }

    private fun layer(canvas: Canvas, sheet: Sheet, i: Int, weight: Float, size: Float, y: Float) {
        if (weight < .002f) return
        val cell = sheet.cell
        val x0 = i%4 * cell
        val y0 = i/4 * cell
        src.set(x0,y0,x0+cell,y0+cell)
        val left = (width-size)*.5f + sheet.dx[i]*size/cell
        val top = y + sheet.dy[i]*size/cell
        dst.set(left,top,left+size,top+size)
        paint.alpha = (255 * weight).roundToInt().coerceIn(0,255)
        canvas.drawBitmap(sheet.bitmap,src,dst,paint)
    }

    override fun onDraw(canvas: Canvas) {
        val now = SystemClock.uptimeMillis()
        val t = if (moving) now-start else 0L
        val frameMs = if (chibi) 100L else RavenKyuCycle.FRAME
        val a = ((t / frameMs) % 16).toInt()
        val b = (a+1)%16
        val ratio = (t % frameMs).toFloat()/frameMs
        val mix = ratio*ratio*(3f-2f*ratio)
        val fade = if (previous == null) 1f else ((now-changed).toFloat()/FADE).coerceIn(0f,1f)
        val size = width*(if (chibi) 1f else .84f)
        val y = (height-size)*.5f + if (moving && !chibi) height*.035f*cos(Math.PI*t/RavenKyuCycle.LOOP).toFloat() else 0f
        // Blend premultiplied colors on a transparent layer, including frame 15 -> 0.
        val save = canvas.saveLayer(0f,0f,width.toFloat(),height.toFloat(),null)
        if (fade >= 1f) previous = null
        previous?.let {
            layer(canvas,it,a,(1f-mix)*(1f-fade),size,y)
            layer(canvas,it,b,mix*(1f-fade),size,y)
        }
        layer(canvas,current,a,(1f-mix)*fade,size,y)
        layer(canvas,current,b,mix*fade,size,y)
        canvas.restoreToCount(save)
        if (moving) postInvalidateDelayed(40L-t%40L)
    }
}
