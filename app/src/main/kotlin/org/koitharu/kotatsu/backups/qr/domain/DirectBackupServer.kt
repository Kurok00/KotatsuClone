package org.koitharu.kotatsu.backups.qr.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom

class DirectBackupServer(
	private val backup: File,
	host: String = localAddress(),
) : AutoCloseable {

	private val socket = ServerSocket(0, 1)
	private val offer = DirectBackupOffer(
		sessionId = randomHex(4),
		host = host,
		port = socket.localPort,
		token = randomToken(),
	)

	fun getOffer(): DirectBackupOffer = offer

	suspend fun serveOnce() = withContext(Dispatchers.IO) {
		while (true) {
			socket.accept().use { client ->
				client.soTimeout = 15_000
				val request = readRequest(client)
				if (request.path != "/backup" || request.session != offer.sessionId || request.token != offer.token) {
					writeResponse(client, "403 Forbidden", byteArrayOf())
				} else {
					client.getOutputStream().buffered().use { output ->
						val header = "HTTP/1.1 200 OK\r\nContent-Type: application/zip\r\nContent-Length: ${backup.length()}\r\nConnection: close\r\n\r\n"
						output.write(header.toByteArray(Charsets.US_ASCII))
						backup.inputStream().use { input -> input.copyTo(output) }
					}
					return@withContext
				}
			}
		}
	}

	override fun close() {
		socket.close()
	}

	private fun readRequest(client: Socket): Request {
		val reader = BufferedReader(InputStreamReader(client.getInputStream(), Charsets.US_ASCII))
		val firstLine = reader.readLine().orEmpty().split(' ')
		var session: String? = null
		var token: String? = null
		while (true) {
			val line = reader.readLine() ?: break
			if (line.isEmpty()) break
			val separator = line.indexOf(':')
			if (separator <= 0) continue
			when (line.substring(0, separator).lowercase()) {
				"x-kotatsu-session" -> session = line.substring(separator + 1).trim()
				"x-kotatsu-token" -> token = line.substring(separator + 1).trim()
			}
		}
		return Request(firstLine.getOrNull(1).orEmpty(), session, token)
	}

	private fun writeResponse(client: Socket, status: String, body: ByteArray) {
		client.getOutputStream().buffered().use { output ->
			val header = "HTTP/1.1 $status\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n"
			output.write(header.toByteArray(Charsets.US_ASCII))
			output.write(body)
		}
	}

	private data class Request(val path: String, val session: String?, val token: String?)

	private companion object {
		private val random = SecureRandom()

		fun randomHex(size: Int): String = ByteArray(size).also(random::nextBytes)
			.joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }

		fun randomToken(): String = ByteArray(18).also(random::nextBytes)
			.joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }

		fun localAddress(): String {
			val candidates = NetworkInterface.getNetworkInterfaces().toList()
				.filter { it.isUp && !it.isLoopback }
				.mapNotNull { iface ->
					val address = iface.inetAddresses.toList()
						.filterIsInstance<Inet4Address>()
						.firstOrNull { !it.isLoopbackAddress && !it.isLinkLocalAddress }
					address?.let { iface.name to it }
				}
			val preferred = candidates.firstOrNull { it.first.startsWith("wlan") }
				?: candidates.firstOrNull { it.first.startsWith("eth") }
				?: candidates.firstOrNull()
			return preferred?.second?.hostAddress ?: error("No local network address")
		}
	}
}
