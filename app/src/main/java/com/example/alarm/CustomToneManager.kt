package com.example.alarm

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class CustomTone(
    val title: String,
    val uriString: String,
    val fileName: String
)

object CustomToneManager {
    private const val PREFS_NAME = "chronos_custom_tones_prefs"
    private const val KEY_SAVED_TONES = "key_saved_custom_tones"

    fun getSavedCustomTones(context: Context): List<CustomTone> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val jsonStr = prefs.getString(KEY_SAVED_TONES, null) ?: return emptyList()
        val list = mutableListOf<CustomTone>()
        try {
            val jsonArray = JSONArray(jsonStr)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    CustomTone(
                        title = obj.getString("title"),
                        uriString = obj.getString("uriString"),
                        fileName = obj.optString("fileName", "")
                    )
                )
            }
        } catch (e: Exception) {
            Log.e("CustomToneManager", "Error parsing saved tones", e)
        }
        return list
    }

    fun saveCustomToneFromUri(context: Context, sourceUri: Uri): CustomTone? {
        return try {
            var fileName = "tone_${System.currentTimeMillis()}.mp3"
            var displayName = "Custom Tone"

            context.contentResolver.query(sourceUri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1) {
                        val name = cursor.getString(nameIndex)
                        if (!name.isNullOrBlank()) {
                            displayName = name.substringBeforeLast(".")
                            fileName = "custom_${System.currentTimeMillis()}_${name.replace("[^a-zA-Z0-9._-]".toRegex(), "_")}"
                        }
                    }
                }
            }

            val tonesDir = File(context.filesDir, "custom_tones")
            if (!tonesDir.exists()) tonesDir.mkdirs()

            val destinationFile = File(tonesDir, fileName)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destinationFile).use { output ->
                    input.copyTo(output)
                }
            }

            val savedUri = Uri.fromFile(destinationFile).toString()
            val newTone = CustomTone(title = displayName, uriString = savedUri, fileName = fileName)

            val currentList = getSavedCustomTones(context).toMutableList()
            currentList.removeAll { it.uriString == savedUri }
            currentList.add(0, newTone)

            val jsonArray = JSONArray()
            currentList.forEach { tone ->
                val obj = JSONObject().apply {
                    put("title", tone.title)
                    put("uriString", tone.uriString)
                    put("fileName", tone.fileName)
                }
                jsonArray.put(obj)
            }

            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_SAVED_TONES, jsonArray.toString())
                .apply()

            newTone
        } catch (e: Exception) {
            Log.e("CustomToneManager", "Error saving tone from uri", e)
            null
        }
    }

    fun saveRecordedTone(context: Context, recordedFile: File, title: String): CustomTone? {
        return try {
            val tonesDir = File(context.filesDir, "custom_tones")
            if (!tonesDir.exists()) tonesDir.mkdirs()

            val safeTitle = title.trim().ifBlank { "Voice Memo" }
            val fileName = "rec_${System.currentTimeMillis()}_${safeTitle.replace("[^a-zA-Z0-9._-]".toRegex(), "_")}.m4a"
            val destinationFile = File(tonesDir, fileName)
            recordedFile.copyTo(destinationFile, overwrite = true)

            val savedUri = Uri.fromFile(destinationFile).toString()
            val newTone = CustomTone(title = safeTitle, uriString = savedUri, fileName = fileName)

            val currentList = getSavedCustomTones(context).toMutableList()
            currentList.removeAll { it.uriString == savedUri }
            currentList.add(0, newTone)

            val jsonArray = JSONArray()
            currentList.forEach { tone ->
                val obj = JSONObject().apply {
                    put("title", tone.title)
                    put("uriString", tone.uriString)
                    put("fileName", tone.fileName)
                }
                jsonArray.put(obj)
            }

            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_SAVED_TONES, jsonArray.toString())
                .apply()

            newTone
        } catch (e: Exception) {
            Log.e("CustomToneManager", "Error saving recorded tone", e)
            null
        }
    }

    /** The part of a tone to play, in milliseconds, or null to play all of it. */
    fun getSegment(context: Context, uriString: String): Pair<Int, Int>? {
        val saved = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("segment_$uriString", null) ?: return null
        val parts = saved.split(",").mapNotNull { it.toIntOrNull() }
        return if (parts.size == 2 && parts[1] > parts[0]) parts[0] to parts[1] else null
    }

    fun setSegment(context: Context, uriString: String, segment: Pair<Int, Int>?) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        if (segment == null) {
            editor.remove("segment_$uriString")
        } else {
            editor.putString("segment_$uriString", "${segment.first},${segment.second}")
        }
        editor.apply()
    }

    fun removeCustomTone(context: Context, uriString: String) {
        setSegment(context, uriString, null)
        try {
            val list = getSavedCustomTones(context).toMutableList()
            val target = list.find { it.uriString == uriString }
            if (target != null) {
                try {
                    val file = File(Uri.parse(uriString).path ?: "")
                    if (file.exists()) file.delete()
                } catch (_: Exception) {}

                list.remove(target)
                val jsonArray = JSONArray()
                list.forEach { tone ->
                    val obj = JSONObject().apply {
                        put("title", tone.title)
                        put("uriString", tone.uriString)
                        put("fileName", tone.fileName)
                    }
                    jsonArray.put(obj)
                }
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_SAVED_TONES, jsonArray.toString())
                    .apply()
            }
        } catch (e: Exception) {
            Log.e("CustomToneManager", "Error removing tone", e)
        }
    }

    fun renameCustomTone(context: Context, uriString: String, newTitle: String): CustomTone? {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return null
        return try {
            val list = getSavedCustomTones(context).toMutableList()
            val index = list.indexOfFirst { it.uriString == uriString }
            if (index == -1) return null

            val updated = list[index].copy(title = trimmed)
            list[index] = updated

            val jsonArray = JSONArray()
            list.forEach { tone ->
                val obj = JSONObject().apply {
                    put("title", tone.title)
                    put("uriString", tone.uriString)
                    put("fileName", tone.fileName)
                }
                jsonArray.put(obj)
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_SAVED_TONES, jsonArray.toString())
                .apply()

            updated
        } catch (e: Exception) {
            Log.e("CustomToneManager", "Error renaming tone", e)
            null
        }
    }
}
