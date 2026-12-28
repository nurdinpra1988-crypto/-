package com.example.data

import android.content.Context
import android.content.SharedPreferences

class LocalPreferences(context: Context) {
  private val prefs: SharedPreferences =
    context.getSharedPreferences("quran_tracker_prefs", Context.MODE_PRIVATE)

  var apiUrl: String
    get() = prefs.getString(KEY_API_URL, "").orEmpty().trim().ifBlank { DEFAULT_API_URL }
    set(value) {
      prefs.edit().putString(KEY_API_URL, value.trim()).apply()
    }

  var cachedInitJson: String
    get() = prefs.getString(KEY_INIT_CACHE, "").orEmpty()
    set(value) {
      prefs.edit().putString(KEY_INIT_CACHE, value).apply()
    }

  var lastRoom: String
    get() = prefs.getString(KEY_LAST_ROOM, "").orEmpty()
    set(value) {
      prefs.edit().putString(KEY_LAST_ROOM, value).apply()
    }

  companion object {
    const val DEFAULT_API_URL =
      "https://script.google.com/macros/s/AKfycbyS4oBQrtrNdYOkDutzIJ5hS9jXI3SJUTU2W7AVJNtlMIEpkCoAVfMgWLuKz-rsqkXa/exec"
    private const val KEY_API_URL = "quran_tracker_api_url"
    private const val KEY_INIT_CACHE = "quran_tracker_init_cache"
    private const val KEY_LAST_ROOM = "quran_tracker_last_room"
  }
}
