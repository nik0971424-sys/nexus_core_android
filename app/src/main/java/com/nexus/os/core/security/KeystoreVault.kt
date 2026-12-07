package com.nexus.os.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class KeystoreVault(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun saveApiKey(apiKey: String) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(apiKey.toByteArray(Charsets.UTF_8))
        preferences.edit()
            .putString(KEY_CIPHERTEXT, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .putString(KEY_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .apply()
    }

    fun hasApiKey(): Boolean = preferences.contains(KEY_CIPHERTEXT) && preferences.contains(KEY_IV)

    fun clearApiKey() {
        preferences.edit().remove(KEY_CIPHERTEXT).remove(KEY_IV).apply()
    }

    fun saveConfig(providerName: String, providerType: String, baseUrl: String, modelId: String, systemPrompt: String) {
        preferences.edit().putString(KEY_CONFIG, JSONObject()
            .put("provider_name", providerName)
            .put("provider_type", providerType)
            .put("base_url", baseUrl)
            .put("model_id", modelId)
            .put("system_prompt", systemPrompt)
            .toString()).apply()
    }

    fun loadConfig(): ProviderConfig {
        val json = preferences.getString(KEY_CONFIG, null)?.let(::JSONObject)
        return ProviderConfig(
            providerName = json?.optString("provider_name").orEmpty(),
            providerType = json?.optString("provider_type").takeUnless { it.isNullOrBlank() } ?: OPENAI_COMPATIBLE,
            baseUrl = json?.optString("base_url").orEmpty(),
            modelId = json?.optString("model_id").orEmpty(),
            systemPrompt = json?.optString("system_prompt").takeUnless { it.isNullOrBlank() } ?: DEFAULT_SYSTEM_PROMPT
        )
    }

    fun readApiKey(): String? {
        val ciphertext = preferences.getString(KEY_CIPHERTEXT, null) ?: return null
        val iv = preferences.getString(KEY_IV, null) ?: return null
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_LENGTH_BITS, Base64.decode(iv, Base64.NO_WRAP)))
        return String(cipher.doFinal(Base64.decode(ciphertext, Base64.NO_WRAP)), Charsets.UTF_8)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE).run {
            init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build())
            generateKey()
        }
    }

    companion object {
        const val ANTHROPIC = "ANTHROPIC"
        const val OPENAI_COMPATIBLE = "OPENAI_COMPATIBLE"
        const val DEFAULT_SYSTEM_PROMPT = "Отвечай точно и кратко на русском языке."
        private const val PREFERENCES_NAME = "nexus_secure_preferences"
        private const val KEY_ALIAS = "nexus_ai_api_key_v1"
        private const val KEY_CIPHERTEXT = "api_key_ciphertext"
        private const val KEY_IV = "api_key_iv"
        private const val KEY_CONFIG = "provider_config"
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val TAG_LENGTH_BITS = 128
    }
}

data class ProviderConfig(
    val providerName: String,
    val providerType: String,
    val baseUrl: String,
    val modelId: String,
    val systemPrompt: String
)
