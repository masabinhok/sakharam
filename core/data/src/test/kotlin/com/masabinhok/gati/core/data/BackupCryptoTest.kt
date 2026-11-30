package com.masabinhok.gati.core.data

import com.masabinhok.gati.core.data.backup.BackupCrypto
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.random.Random

class BackupCryptoTest {
    private val data = Random(1).nextBytes(3_000_000) // spans several 1 MB segments

    private fun encrypt(pass: String): ByteArray {
        val out = ByteArrayOutputStream()
        BackupCrypto.encrypt(out, pass.toCharArray()).use { it.write(data) }
        return out.toByteArray()
    }

    @Test
    fun `round trip with the right passphrase`() {
        val enc = encrypt("ride safe")
        val dec = BackupCrypto.decrypt(ByteArrayInputStream(enc), "ride safe".toCharArray()).readBytes()
        assertArrayEquals(data, dec)
    }

    @Test
    fun `wrong passphrase fails`() {
        val enc = encrypt("ride safe")
        val failed = runCatching { BackupCrypto.decrypt(ByteArrayInputStream(enc), "wrong".toCharArray()).readBytes() }.isFailure
        assertTrue(failed)
    }

    @Test
    fun `output is not readable plaintext`() {
        val enc = encrypt("ride safe")
        assertTrue(enc.size > data.size)
        assertTrue(!enc.copyOfRange(100, 200).contentEquals(data.copyOfRange(0, 100)))
    }
}
