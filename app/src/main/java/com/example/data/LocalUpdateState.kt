package com.example.data

import android.content.Context

object LocalUpdateState {
    private const val PREFS_NAME = "tgfy_local_update_prefs"
    private const val KEY_VERSION_CODE = "applied_version_code"
    private const val KEY_VERSION_NAME = "applied_version_name"
    private const val KEY_APPLIED_AT = "applied_at_ms"

    fun getAppliedVersionCode(context: Context, fallbackCode: Int): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getLong(KEY_VERSION_CODE, fallbackCode.toLong())
        return maxOf(fallbackCode, saved.toInt())
    }

    fun getAppliedVersionName(context: Context, fallbackName: String): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_VERSION_NAME, null)?.takeIf { it.isNotBlank() } ?: fallbackName
    }

    fun markUpdateApplied(
        context: Context,
        versionCode: Long,
        versionName: String
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_VERSION_CODE, versionCode)
            .putString(KEY_VERSION_NAME, versionName.ifBlank { "1.0" })
            .putLong(KEY_APPLIED_AT, System.currentTimeMillis())
            .apply()
    }
}
