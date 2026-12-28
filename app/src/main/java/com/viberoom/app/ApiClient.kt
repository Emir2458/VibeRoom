package com.viberoom.app

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

object ApiClient {
    private val client = OkHttpClient()
    private val jsonMediaType = "application/json".toMediaType()

    fun authenticate(name: String, password: String, register: Boolean, deviceId: String?): Result<UserSession> {
        val body = JSONObject().put("name", name).put("password", password).toString()
        val endpoint = if (register) "/auth/register" else "/auth/login"
        val request = Request.Builder()
            .url(BuildConfig.API_URL + endpoint)
            .header("X-Device-ID", deviceId ?: "")
            .post(body.toRequestBody(jsonMediaType))
            .build()
        return client.newCall(request).execute().use { response ->
            val payload = JSONObject(response.body?.string().orEmpty())
            if (!response.isSuccessful) {
                Result.failure(Exception(payload.optString("error", "İstek başarısız")))
            } else {
                val userJson = payload.getJSONObject("user")
                Result.success(
                    UserSession(
                        session = payload.getString("session"),
                        user = User(
                            name = userJson.getString("name"),
                            isAdmin = userJson.optBoolean("isAdmin"),
                            tokens = userJson.optInt("tokens"),
                            diamonds = userJson.optInt("diamonds")
                        )
                    )
                )
            }
        }
    }

    fun rooms(): Result<List<LiveRoom>> {
        val request = Request.Builder().url(BuildConfig.API_URL + "/rooms").get().build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use Result.failure(Exception("Canlı odalar alınamadı"))
            val array = JSONObject(response.body?.string().orEmpty()).optJSONArray("rooms") ?: JSONArray()
            val rooms = buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val name = item.optString("name")
                    add(LiveRoom(name, item.optString("host", "Canlı yayın"), item.optInt("viewers"), name, "Canlı"))
                }
            }
            Result.success(rooms)
        }
    }

    fun users(session: String): Result<List<User>> {
        val request = Request.Builder()
            .url(BuildConfig.API_URL + "/admin/users")
            .header("Authorization", "Bearer $session")
            .get().build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use Result.failure(Exception("Kullanıcılar alınamadı"))
            val array = JSONObject(response.body?.string().orEmpty()).optJSONArray("users") ?: JSONArray()
            val users = buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    add(User(item.getString("name"), item.optBoolean("isAdmin"), item.optInt("tokens")))
                }
            }
            Result.success(users)
        }
    }

    fun grant(session: String, name: String, amount: Int): Result<User> {
        val body = JSONObject().put("name", name).put("amount", amount).toString()
        val request = Request.Builder()
            .url(BuildConfig.API_URL + "/admin/grant")
            .header("Authorization", "Bearer $session")
            .post(body.toRequestBody(jsonMediaType))
            .build()
        return client.newCall(request).execute().use { response ->
            val payload = JSONObject(response.body?.string().orEmpty())
            if (!response.isSuccessful) return@use Result.failure(Exception(payload.optString("error", "Dağıtım başarısız")))
            val item = payload.getJSONObject("user")
            Result.success(User(item.getString("name"), item.optBoolean("isAdmin"), item.optInt("tokens")))
        }
    }

    fun wallet(session: String): Result<User> {
        val request = Request.Builder()
            .url(BuildConfig.API_URL + "/wallet")
            .header("Authorization", "Bearer $session")
            .get().build()
        return client.newCall(request).execute().use { response ->
            val payload = JSONObject(response.body?.string().orEmpty())
            if (!response.isSuccessful) return@use Result.failure(Exception(payload.optString("error", "Cüzdan alınamadı")))
            val item = payload.getJSONObject("user")
            Result.success(User(item.getString("name"), item.optBoolean("isAdmin"), item.optInt("tokens"), item.optInt("diamonds")))
        }
    }

    fun convertDiamonds(session: String, amount: Int): Result<User> {
        val body = JSONObject().put("amount", amount).toString()
        val request = Request.Builder()
            .url(BuildConfig.API_URL + "/wallet/convert")
            .header("Authorization", "Bearer $session")
            .post(body.toRequestBody(jsonMediaType))
            .build()
        return client.newCall(request).execute().use { response ->
            val payload = JSONObject(response.body?.string().orEmpty())
            if (!response.isSuccessful) return@use Result.failure(Exception(payload.optString("error", "Dönüştürme başarısız")))
            val item = payload.getJSONObject("user")
            Result.success(User(item.getString("name"), item.optBoolean("isAdmin"), item.optInt("tokens"), item.optInt("diamonds")))
        }
    }

    fun groups(session: String): Result<List<String>> {
        val request = Request.Builder()
            .url(BuildConfig.API_URL + "/groups")
            .header("Authorization", "Bearer $session")
            .get().build()
        return client.newCall(request).execute().use { response ->
            val payload = JSONObject(response.body?.string().orEmpty())
            if (!response.isSuccessful) return@use Result.failure(Exception(payload.optString("error", "Gruplar alınamadı")))
            val array = payload.optJSONArray("groups") ?: JSONArray()
            val names = buildList {
                for (index in 0 until array.length()) add(array.getJSONObject(index).getString("name"))
            }
            Result.success(names)
        }
    }

    fun createGroup(session: String, name: String): Result<String> {
        val body = JSONObject().put("name", name).toString()
        val request = Request.Builder()
            .url(BuildConfig.API_URL + "/groups/create")
            .header("Authorization", "Bearer $session")
            .post(body.toRequestBody(jsonMediaType))
            .build()
        return client.newCall(request).execute().use { response ->
            val payload = JSONObject(response.body?.string().orEmpty())
            if (!response.isSuccessful) return@use Result.failure(Exception(payload.optString("error", "Grup oluşturulamadı")))
            Result.success(payload.getJSONObject("group").getString("name"))
        }
    }
}

data class UserSession(val session: String, val user: User)
