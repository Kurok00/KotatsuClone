package org.koitharu.kotatsu.backups.qr.ui

import android.graphics.Bitmap
import android.graphics.Color
import android.util.LruCache
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * Renders QR codes on demand. Frames are generated lazily and kept in a tiny LRU cache,
 * so an animation with dozens of frames does not allocate all bitmaps at once.
 */
class QrBitmapRenderer(private val size: Int) {

	private val cache = LruCache<String, Bitmap>(4)
	private val writer = QRCodeWriter()
	private val hints = mapOf(
		EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
		EncodeHintType.CHARACTER_SET to "UTF-8",
		EncodeHintType.MARGIN to 1,
	)

	fun render(content: String): Bitmap {
		cache.get(content)?.let { return it }
		val matrix = writer.encode(content, BarcodeFormat.QR_CODE, size, size, hints)
		val width = matrix.width
		val height = matrix.height
		val pixels = IntArray(width * height)
		for (y in 0 until height) {
			val offset = y * width
			for (x in 0 until width) {
				pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
			}
		}
		val bitmap = Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
		cache.put(content, bitmap)
		return bitmap
	}
}
