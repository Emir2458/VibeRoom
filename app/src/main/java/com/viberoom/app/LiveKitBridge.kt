package com.viberoom.app

import android.webkit.JavascriptInterface
import org.json.JSONObject
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

class LiveKitBridge(
    private val roomName: String,
    private val mode: String
) {
    @JavascriptInterface
    fun getRoomName(): String = roomName

    @JavascriptInterface
    fun getMode(): String = mode

    @JavascriptInterface
    fun getWsUrl(): String = BuildConfig.LIVEKIT_WS_URL

    @JavascriptInterface
    fun getTokenUrl(): String = BuildConfig.LIVEKIT_TOKEN_URL

    @JavascriptInterface
    fun getIdentity(): String {
        val name = AppStore.currentUser?.name?.take(32)?.replace(Regex("[^A-Za-z0-9_-]"), "-")
            ?: "viewer"
        return if (mode == "publish") "host-$name" else "viewer-$name"
    }

    @JavascriptInterface
    fun fetchToken(identity: String): String {
        val body = JSONObject()
            .put("roomName", roomName)
            .put("identity", identity)
            .put("canPublish", mode == "publish")
            .toString()

        val request = Request.Builder()
            .url(BuildConfig.LIVEKIT_TOKEN_URL)
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()

        return try {
            OkHttpClient().newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IllegalStateException("Token HTTP ${response.code}")
                val json = JSONObject(response.body?.string().orEmpty())
                json.optString("token")
            }
        } catch (error: Exception) {
            ""
        }
    }

    @JavascriptInterface
    fun sendGift(recipient: String, amount: Int): String {
        val session = AppStore.session ?: return "Giriş gerekli"
        val body = JSONObject()
            .put("recipient", recipient)
            .put("amount", amount)
            .toString()
        val request = Request.Builder()
            .url(BuildConfig.API_URL + "/gifts/send")
            .header("Authorization", "Bearer $session")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
        return try {
            OkHttpClient().newCall(request).execute().use { response ->
                val payload = JSONObject(response.body?.string().orEmpty())
                if (response.isSuccessful) "Hediye gönderildi" else payload.optString("error", "Hediye gönderilemedi")
            }
        } catch (error: Exception) {
            "Hediye gönderilemedi"
        }
    }
}
