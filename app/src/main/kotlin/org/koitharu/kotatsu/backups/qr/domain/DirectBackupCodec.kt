package org.koitharu.kotatsu.backups.qr.domain

/** Encodes the one-time local-network offer shown by the direct backup sender. */
object DirectBackupCodec {

	private const val MAGIC = "KTSNET1"
	private const val PARTS = 5
	private const val MAX_TOKEN_LENGTH = 64

	fun encode(offer: DirectBackupOffer): String {
		require(offer.sessionId.matches(HEX_PATTERN)) { "Invalid session id" }
		require(offer.sessionId.length == 8) { "Invalid session id" }
		require(offer.port in 1..65535) { "Invalid port" }
		require(offer.token.matches(TOKEN_PATTERN)) { "Invalid token" }
		require(offer.token.length <= MAX_TOKEN_LENGTH) { "Token is too long" }
		require(offer.host.isNotEmpty() && !offer.host.contains(':')) { "Invalid host" }
		return listOf(MAGIC, offer.sessionId, offer.port, offer.token, offer.host).joinToString(":")
	}

	fun parse(value: String): DirectBackupOffer? {
		val parts = value.split(':', limit = PARTS)
		if (parts.size != PARTS || parts[0] != MAGIC) return null
		val sessionId = parts[1]
		val port = parts[2].toIntOrNull() ?: return null
		val token = parts[3]
		val host = parts[4]
		if (!sessionId.matches(HEX_PATTERN) || sessionId.length != 8) return null
		if (port !in 1..65535 || !token.matches(TOKEN_PATTERN) || token.length > MAX_TOKEN_LENGTH) return null
		if (host.isEmpty() || host.contains(':') || host.any { it.isWhitespace() }) return null
		return DirectBackupOffer(sessionId, host, port, token)
	}

	private val HEX_PATTERN = Regex("[0-9a-fA-F]{8}")
	private val TOKEN_PATTERN = Regex("[A-Za-z0-9_-]+")
}

data class DirectBackupOffer(
	val sessionId: String,
	val host: String,
	val port: Int,
	val token: String,
)
