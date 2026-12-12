package org.koitharu.kotatsu.backups.qr.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.net.Socket

class DirectBackupServerTest {

	@Test
	fun transfersBackupBody() = runBlocking {
		val source = File.createTempFile("direct-backup", ".zip")
		val target = File.createTempFile("direct-backup-received", ".zip")
		val content = ByteArray(64 * 1024) { (it * 31).toByte() }
		source.writeBytes(content)
		val server = DirectBackupServer(source, "127.0.0.1")
		val offer = server.getOffer()
		val serveJob = launch(Dispatchers.IO) { server.serveOnce() }
		try {
			Socket("127.0.0.1", offer.port).use { socket ->
				socket.getOutputStream().write(
					"GET /backup HTTP/1.1\r\nX-Kotatsu-Session: ${offer.sessionId}\r\nX-Kotatsu-Token: wrong\r\n\r\n"
						.toByteArray(Charsets.US_ASCII),
				)
				val status = socket.getInputStream().bufferedReader().readLine()
				assertEquals("HTTP/1.1 403 Forbidden", status)
			}
			DirectBackupClient.download(offer, target)
			serveJob.join()
			assertArrayEquals(content, target.readBytes())
		} finally {
			server.close()
			source.delete()
			target.delete()
		}
	}
}
