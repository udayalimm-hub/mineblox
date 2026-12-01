package com.example.security

import com.example.model.CloudAsset
import com.example.model.CreatorProfile
import com.example.model.FriendLink
import com.example.model.GameProject
import com.example.model.SecureTrade
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

data class EncryptedPayloadResult(
    val saltBase64: String,
    val ivBase64: String,
    val ciphertextBase64: String,
    val checksumSha256: String,
    val payloadBytes: Long,
    val itemCount: Long
)

@OptIn(ExperimentalEncodingApi::class)
object EncryptedBackupManager {
    private const val PBKDF2_ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val GCM_TAG_BITS = 128
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun buildUserDataBundleJson(
        profile: CreatorProfile?,
        myGames: List<GameProject>,
        friends: List<FriendLink>,
        myAssets: List<CloudAsset>,
        myTrades: List<SecureTrade>
    ): Pair<String, Long> {
        val root = JSONObject().apply {
            put("schemaVersion", 1)
            put("exportedAtEpochMs", System.currentTimeMillis())
            if (profile != null) {
                put("profile", JSONObject().apply {
                    put("userId", profile.userId)
                    put("displayName", profile.displayName)
                    put("handle", profile.handle)
                    put("level", profile.level)
                    put("xp", profile.xp)
                    put("forgeCoins", profile.forgeCoins)
                    put("badges", JSONArray(profile.badges))
                })
            }
            put("games", JSONArray().apply {
                myGames.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("title", g.title)
                        put("genre", g.genre)
                        put("votesCount", g.votesCount)
                        put("mechanics", JSONArray(g.mechanics))
                    })
                }
            })
            put("friends", JSONArray().apply {
                friends.forEach { f ->
                    put(JSONObject().apply {
                        put("friendId", f.friendId)
                        put("friendName", f.friendName)
                        put("friendHandle", f.friendHandle)
                    })
                }
            })
            put("cloudAssets", JSONArray().apply {
                myAssets.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("title", a.title)
                        put("sha256Hash", a.sha256Hash)
                        put("compressedSizeKb", a.compressedSizeKb)
                    })
                }
            })
            put("trades", JSONArray().apply {
                myTrades.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("offeredAssetTitle", t.offeredAssetTitle)
                        put("requestedAssetTitle", t.requestedAssetTitle)
                        put("status", t.status)
                        put("escrowHash", t.escrowHash)
                    })
                }
            })
        }
        val itemCount = (if (profile != null) 1 else 0) +
            myGames.size + friends.size + myAssets.size + myTrades.size
        return root.toString(2) to itemCount.toLong()
    }

    fun encrypt(plaintext: String, passphrase: String, itemCount: Long): EncryptedPayloadResult {
        require(passphrase.length >= 6) { "Şifre en az 6 karakter olmalıdır." }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { rng.nextBytes(it) }

        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))

        val plainBytes = plaintext.toByteArray(StandardCharsets.UTF_8)
        val cipherBytes = cipher.doFinal(plainBytes)

        return EncryptedPayloadResult(
            saltBase64 = Base64.encode(salt),
            ivBase64 = Base64.encode(iv),
            ciphertextBase64 = Base64.encode(cipherBytes),
            checksumSha256 = sha256Hex(plaintext),
            payloadBytes = plainBytes.size.toLong(),
            itemCount = itemCount
        )
    }

    fun decrypt(
        saltBase64: String,
        ivBase64: String,
        ciphertextBase64: String,
        expectedChecksumSha256: String,
        passphrase: String
    ): String {
        val salt = Base64.decode(saltBase64)
        val iv = Base64.decode(ivBase64)
        val cipherBytes = Base64.decode(ciphertextBase64)

        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))

        val plainBytes = cipher.doFinal(cipherBytes)
        val decoded = String(plainBytes, StandardCharsets.UTF_8)
        val actualChecksum = sha256Hex(decoded)
        check(actualChecksum == expectedChecksumSha256) {
            "SHA-256 bütünlük doğrulaması başarısız!"
        }
        return decoded
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }
}
