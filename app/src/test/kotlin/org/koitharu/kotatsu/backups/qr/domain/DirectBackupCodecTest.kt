package org.koitharu.kotatsu.backups.qr.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DirectBackupCodecTest {

	@Test
	fun roundTrip() {
		val offer = DirectBackupOffer("a1b2c3d4", "192.168.1.20", 43127, "token_A-91")
		assertEquals(offer, DirectBackupCodec.parse(DirectBackupCodec.encode(offer)))
	}

	@Test
	fun rejectsInvalidOffers() {
		assertNull(DirectBackupCodec.parse("KTSNET1:bad:43127:token:192.168.1.20"))
		assertNull(DirectBackupCodec.parse("KTSNET1:a1b2c3d4:0:token:192.168.1.20"))
		assertNull(DirectBackupCodec.parse("KTSNET1:a1b2c3d4:43127:token:192.168.1.20:extra"))
		assertNull(DirectBackupCodec.parse("KTSNET1:a1b2c3d4:43127:token:192.168.1.20 bad"))
	}
}
