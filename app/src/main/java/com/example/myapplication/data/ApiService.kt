package com.example.myapplication.data

import android.content.Context
import android.content.SharedPreferences
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

interface ApiService {

    @GET("apply-id")
    suspend fun applyId(): Response<ResponseBody>

    @GET("start-task")
    suspend fun startTask(): Response<ResponseBody>

    @GET("phone-status")
    suspend fun getPhoneStatus(): Response<TaskStatus>
}

object RetrofitClient {
    private const val DEFAULT_BASE_URL = "http://192.168.1.101:8002/"
    private const val PREFS_NAME = "robot_dev_settings"
    private const val KEY_BASE_URL = "base_url"
    private const val KEY_LAN_MODE = "lan_mode"

    private var _apiService: ApiService? = null
    private var currentBaseUrl: String = DEFAULT_BASE_URL
    private var _isLanMode: Boolean = false

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        currentBaseUrl = prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL) ?: DEFAULT_BASE_URL
        _isLanMode = prefs.getBoolean(KEY_LAN_MODE, false)
        _apiService = buildService(currentBaseUrl)
    }

    fun isLanMode(): Boolean = _isLanMode

    fun setLanMode(context: Context, lanMode: Boolean) {
        _isLanMode = lanMode
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_LAN_MODE, lanMode)
            .apply()
    }

    val apiService: ApiService
        get() = _apiService ?: buildService(currentBaseUrl).also { _apiService = it }

    fun getBaseUrl(): String = currentBaseUrl

    fun updateBaseUrl(context: Context, newUrl: String) {
        val url = if (newUrl.endsWith("/")) newUrl else "$newUrl/"
        currentBaseUrl = url
        _apiService = buildService(url)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BASE_URL, url)
            .apply()
    }

    private fun buildService(baseUrl: String): ApiService {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
