package org.koitharu.kotatsu.backups.qr.ui

import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlin.math.min

class QrCodeAnalyzer(
	private val onQrCode: (String) -> Unit,
) : ImageAnalysis.Analyzer {

	private val reader = MultiFormatReader().apply {
		setHints(
			mapOf(
				DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
				DecodeHintType.TRY_HARDER to true,
			),
		)
	}

	@Volatile
	var isPaused: Boolean = false

	private var lastDecodeTime = 0L

	override fun analyze(image: ImageProxy) {
		try {
			if (isPaused) {
				return
			}
			val now = SystemClock.elapsedRealtime()
			if (now - lastDecodeTime < DECODE_INTERVAL_MS) {
				return
			}
			lastDecodeTime = now
			val source = image.toLuminanceSource() ?: return
			val bitmap = BinaryBitmap(HybridBinarizer(source))
			val result = try {
				reader.decodeWithState(bitmap)
			} catch (_: NotFoundException) {
				null
			}
			if (result != null && result.barcodeFormat == BarcodeFormat.QR_CODE) {
				onQrCode(result.text)
			}
		} finally {
			reader.reset()
			image.close()
		}
	}

	private fun ImageProxy.toLuminanceSource(): PlanarYUVLuminanceSource? {
		val plane = planes.firstOrNull() ?: return null
		val buffer = plane.buffer
		val rowStride = plane.rowStride
		val pixelStride = plane.pixelStride
		val frameWidth = width
		val frameHeight = height
		if (frameWidth <= 0 || frameHeight <= 0 || rowStride <= 0) {
			return null
		}
		buffer.rewind()
		if (pixelStride == 1 && rowStride == frameWidth) {
			val data = ByteArray(frameWidth * frameHeight)
			buffer.get(data, 0, min(buffer.remaining(), data.size))
			return PlanarYUVLuminanceSource(data, frameWidth, frameHeight, 0, 0, frameWidth, frameHeight, false)
		}
		val data = ByteArray(frameWidth * frameHeight)
		val row = ByteArray(rowStride)
		for (y in 0 until frameHeight) {
			val length = min(rowStride, buffer.remaining())
			if (length <= 0) {
				break
			}
			buffer.get(row, 0, length)
			if (pixelStride == 1) {
				System.arraycopy(row, 0, data, y * frameWidth, frameWidth)
			} else {
				for (x in 0 until frameWidth) {
					val index = x * pixelStride
					if (index >= length) {
						break
					}
					data[y * frameWidth + x] = row[index]
				}
			}
		}
		return PlanarYUVLuminanceSource(data, frameWidth, frameHeight, 0, 0, frameWidth, frameHeight, false)
	}

	private companion object {
		const val DECODE_INTERVAL_MS = 120L
	}
}
