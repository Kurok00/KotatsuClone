package org.koitharu.kotatsu.backups.qr.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object DirectBackupClient {

	suspend fun download(offer: DirectBackupOffer, destination: File) = withContext(Dispatchers.IO) {
		val connection = (URL("http://${offer.host}:${offer.port}/backup").openConnection() as HttpURLConnection).apply {
			connectTimeout = 10_000
			readTimeout = 60_000
			requestMethod = "GET"
			setRequestProperty("X-Kotatsu-Session", offer.sessionId)
			setRequestProperty("X-Kotatsu-Token", offer.token)
		}
		try {
			check(connection.responseCode == HttpURLConnection.HTTP_OK) {
				"Direct backup rejected: ${connection.responseCode}"
			}
			connection.inputStream.use { input -> destination.outputStream().use { output -> input.copyTo(output) } }
		} finally {
			connection.disconnect()
		}
	}
}
