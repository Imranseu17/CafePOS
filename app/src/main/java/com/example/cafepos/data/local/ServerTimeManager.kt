package com.example.cafepos.data.local

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ServerTimeManager @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("server_time_prefs", Context.MODE_PRIVATE)

    fun saveServerTimeOffset(serverTimeMs: Long) {
        val offset = serverTimeMs - System.currentTimeMillis()
        prefs.edit().putLong(KEY_OFFSET, offset).apply()
    }

    fun getStoredOffset(): Long {
        // Default to +150 seconds (150,000 ms) if never synced
        return prefs.getLong(KEY_OFFSET, DEFAULT_OFFSET_MS)
    }

    fun currentServerTime(): Long {
        return System.currentTimeMillis() + getStoredOffset()
    }

    companion object {
        private const val KEY_OFFSET = "server_time_offset"
        const val DEFAULT_OFFSET_MS = 150_000L
    }
}
