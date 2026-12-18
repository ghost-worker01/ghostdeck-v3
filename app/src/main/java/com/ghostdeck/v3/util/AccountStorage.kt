package com.ghostdeck.v3.util

import android.content.Context
import com.ghostdeck.v3.model.AccountSlot
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

object AccountStorage {
    private const val PREF_NAME = "ghostdeck_v3_prefs"
    private const val KEY_ACCOUNTS = "accounts_json"
    private val gson = Gson()

    fun save(context: Context, list: List<AccountSlot>) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ACCOUNTS, gson.toJson(list)).apply()
    }

    fun load(context: Context): MutableList<AccountSlot> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_ACCOUNTS, null)
        if (json.isNullOrBlank()) {
            return (1..10).map { i ->
                val avatarFile = File(context.filesDir, "avatar_slot_$i.jpg")
                AccountSlot(
                    id = i,
                    name = "Akun $i",
                    avatarPath = if (avatarFile.exists()) avatarFile.absolutePath else null
                )
            }.toMutableList()
        }
        val type = object : TypeToken<MutableList<AccountSlot>>() {}.type
        return gson.fromJson(json, type)
    }
}
