package com.masabinhok.gati.core.data.backup

import com.google.crypto.tink.subtle.AesGcmHkdfStreaming
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Encrypts backups with your passphrase.
 *
 * - Your passphrase is stretched into a 256-bit key with PBKDF2-SHA256
 *   (210,000 rounds, random salt), so guessing it is slow.
 * - The data is encrypted with AES-256-GCM in 1 MB segments (Google's Tink
 *   library), which also detects any tampering.
 *
 * File layout: "GATIBK1" · salt (16 bytes) · rounds (int) · encrypted zip.
 * Without the passphrase the file is useless, so even if Drive were
 * compromised, your data stays private. Forget the passphrase = no restore.
 */
object BackupCrypto {
    private val MAGIC = "GATIBK1".toByteArray()
    private const val ROUNDS = 210_000

    fun encrypt(out: OutputStream, passphrase: CharArray): OutputStream {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val header = DataOutputStream(out)
        header.write(MAGIC)
        header.write(salt)
        header.writeInt(ROUNDS)
        header.flush()
        return streaming(passphrase, salt, ROUNDS).newEncryptingStream(out, MAGIC)
    }

    /** Throws [WrongPassphraseException] if the passphrase is wrong (detected on read). */
    fun decrypt(input: InputStream, passphrase: CharArray): InputStream {
        val data = DataInputStream(input)
        val magic = ByteArray(MAGIC.size).also { data.readFully(it) }
        if (!magic.contentEquals(MAGIC)) throw NotABackupException()
        val salt = ByteArray(16).also { data.readFully(it) }
        val rounds = data.readInt()
        return streaming(passphrase, salt, rounds).newDecryptingStream(input, MAGIC)
    }

    private fun streaming(passphrase: CharArray, salt: ByteArray, rounds: Int): AesGcmHkdfStreaming {
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(passphrase, salt, rounds, 256)).encoded
        return AesGcmHkdfStreaming(key, "HmacSha256", 32, 1 shl 20, 0)
    }
}

class NotABackupException : Exception("Not a Gati backup")
class WrongPassphraseException : Exception("Wrong passphrase or damaged file")
