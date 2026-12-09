package com.example.notifications

import android.content.Context
import android.database.Cursor
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class RingtoneOption(
    val uriString: String,
    val title: String,
    val isSystemDefault: Boolean = false,
    val isCustom: Boolean = false
)

object AlarmRingtoneManager {
    private const val TAG = "AlarmRingtoneManager"
    private const val PREFS_NAME = "medtym_alarm_ringtone_prefs"
    private const val KEY_SELECTED_URI = "selected_ringtone_uri"
    private const val KEY_SELECTED_TITLE = "selected_ringtone_title"
    private const val KEY_CUSTOM_RINGTONES = "custom_ringtones_json"
    private const val CUSTOM_DIR_NAME = "custom_ringtones"
    private const val MAX_CUSTOM_RINGTONE_BYTES = 25L * 1024L * 1024L

    const val SYSTEM_DEFAULT_KEY = "__system_default__"

    fun getSystemDefaultUri(context: Context): Uri? {
        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }

    fun getSelectedOption(context: Context): RingtoneOption {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val uriString = prefs.getString(KEY_SELECTED_URI, SYSTEM_DEFAULT_KEY)
            ?.takeIf { it.isNotBlank() }
            ?: SYSTEM_DEFAULT_KEY
        val storedTitle = prefs.getString(KEY_SELECTED_TITLE, "System Default")
            ?.takeIf { it.isNotBlank() }
            ?: "System Default"

        if (uriString == SYSTEM_DEFAULT_KEY) {
            return RingtoneOption(
                uriString = SYSTEM_DEFAULT_KEY,
                title = resolveSystemDefaultLabel(context),
                isSystemDefault = true,
                isCustom = false
            )
        }

        val customMatch = getCustomRingtones(context).firstOrNull { it.uriString == uriString }
        if (customMatch != null) {
            val file = customMatch.uriString.toLocalFileIfValid()
            if (file == null || file.exists()) {
                return customMatch
            }
        }

        return RingtoneOption(
            uriString = uriString,
            title = storedTitle,
            isSystemDefault = false,
            isCustom = false
        )
    }

    fun getSelectedPlaybackUri(context: Context): Uri? {
        val selected = getSelectedOption(context)
        if (selected.uriString == SYSTEM_DEFAULT_KEY) {
            return getSystemDefaultUri(context)
        }
        val parsed = runCatching { Uri.parse(selected.uriString) }.getOrNull()
        if (parsed == null) {
            return getSystemDefaultUri(context)
        }
        if (parsed.scheme == "file") {
            val path = parsed.path
            if (path.isNullOrBlank() || !File(path).exists()) {
                return getSystemDefaultUri(context)
            }
        }
        return parsed
    }

    fun selectRingtone(context: Context, option: RingtoneOption) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SELECTED_URI, option.uriString)
            .putString(KEY_SELECTED_TITLE, option.title)
            .apply()
    }

    fun getCustomRingtones(context: Context): List<RingtoneOption> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CUSTOM_RINGTONES, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val uri = obj.optString("uri").trim()
                    val title = obj.optString("title").trim()
                    if (uri.isNotEmpty() && title.isNotEmpty()) {
                        val file = uri.toLocalFileIfValid()
                        if (file == null || file.exists()) {
                            add(
                                RingtoneOption(
                                    uriString = uri,
                                    title = title,
                                    isSystemDefault = false,
                                    isCustom = true
                                )
                            )
                        }
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun loadSystemRingtones(context: Context): List<RingtoneOption> = withContext(Dispatchers.IO) {
        val result = ArrayList<RingtoneOption>()
        val seenUris = HashSet<String>()

        result += RingtoneOption(
            uriString = SYSTEM_DEFAULT_KEY,
            title = resolveSystemDefaultLabel(context),
            isSystemDefault = true,
            isCustom = false
        )

        collectManagerRingtones(
            context = context,
            type = RingtoneManager.TYPE_ALARM,
            seenUris = seenUris,
            out = result
        )

        // Include standard phone ringtones too so users always have built-in choices even if alarm list is short
        collectManagerRingtones(
            context = context,
            type = RingtoneManager.TYPE_RINGTONE,
            seenUris = seenUris,
            out = result
        )

        result
    }

    suspend fun addCustomRingtone(context: Context, sourceUri: Uri): Result<RingtoneOption> = withContext(Dispatchers.IO) {
        runCatching {
            val displayName = resolveDisplayName(context, sourceUri)
            val cleanTitle = displayName
                .substringBeforeLast('.')
                .trim()
                .ifBlank { "Custom Alarm Tone" }
                .take(48)

            val dir = File(context.filesDir, CUSTOM_DIR_NAME).apply { mkdirs() }
            val ext = displayName.substringAfterLast('.', "").lowercase()
                .takeIf { it.length in 2..5 && it.all { ch -> ch.isLetterOrDigit() } }
                ?: "audio"
            val destFile = File(dir, "tone_${UUID.randomUUID()}.$ext")

            val input = context.contentResolver.openInputStream(sourceUri)
                ?: throw IllegalStateException("Unable to read selected audio file.")

            input.use { stream ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_CUSTOM_RINGTONE_BYTES) {
                            destFile.delete()
                            throw IllegalArgumentException("Audio file must be under 25 MB.")
                        }
                        output.write(buffer, 0, read)
                    }
                    if (total == 0L) {
                        destFile.delete()
                        throw IllegalArgumentException("Selected audio file is empty.")
                    }
                }
            }

            val savedUri = Uri.fromFile(destFile).toString()
            val option = RingtoneOption(
                uriString = savedUri,
                title = cleanTitle,
                isSystemDefault = false,
                isCustom = true
            )

            val updatedList = listOf(option) + getCustomRingtones(context)
            saveCustomRingtones(context, updatedList)
            selectRingtone(context, option)
            option
        }
    }

    fun deleteCustomRingtone(context: Context, uriString: String) {
        val current = getCustomRingtones(context)
        val updated = current.filterNot { it.uriString == uriString }
        saveCustomRingtones(context, updated)

        runCatching {
            uriString.toLocalFileIfValid()?.let { file ->
                if (file.exists()) file.delete()
            }
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_SELECTED_URI, SYSTEM_DEFAULT_KEY) == uriString) {
            selectRingtone(
                context,
                RingtoneOption(
                    uriString = SYSTEM_DEFAULT_KEY,
                    title = resolveSystemDefaultLabel(context),
                    isSystemDefault = true,
                    isCustom = false
                )
            )
        }
    }

    private fun saveCustomRingtones(context: Context, items: List<RingtoneOption>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("uri", item.uriString)
                    put("title", item.title)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_RINGTONES, array.toString())
            .apply()
    }

    private fun resolveSystemDefaultLabel(context: Context): String {
        val defaultUri = getSystemDefaultUri(context)
        val title = if (defaultUri != null) {
            runCatching { RingtoneManager.getRingtone(context, defaultUri)?.getTitle(context) }
                .getOrNull()
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
        } else {
            null
        }
        return if (title != null) "System Default ($title)" else "System Default"
    }

    private fun collectManagerRingtones(
        context: Context,
        type: Int,
        seenUris: MutableSet<String>,
        out: MutableList<RingtoneOption>
    ) {
        var cursor: Cursor? = null
        try {
            val manager = RingtoneManager(context).apply { setType(type) }
            cursor = manager.cursor
            while (cursor != null && cursor.moveToNext()) {
                val title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX)?.trim().orEmpty()
                val uri = manager.getRingtoneUri(cursor.position) ?: continue
                val uriStr = uri.toString()
                if (title.isNotEmpty() && seenUris.add(uriStr)) {
                    out += RingtoneOption(
                        uriString = uriStr,
                        title = title,
                        isSystemDefault = false,
                        isCustom = false
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to list system ringtones for type=$type", e)
        } finally {
            runCatching { cursor?.close() }
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        var cursor: Cursor? = null
        try {
            cursor = context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )
            if (cursor != null && cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = cursor.getString(idx)?.trim()
                    if (!name.isNullOrEmpty()) return name
                }
            }
        } catch (_: Exception) {
        } finally {
            runCatching { cursor?.close() }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "Custom Ringtone"
    }

    private fun String.toLocalFileIfValid(): File? {
        val uri = runCatching { Uri.parse(this) }.getOrNull() ?: return null
        if (uri.scheme != "file") return null
        val path = uri.path ?: return null
        return File(path)
    }
}

class AlarmRingtonePreviewPlayer {
    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null

    fun play(context: Context, option: RingtoneOption, onEndedOrFailed: () -> Unit = {}) {
        stop()
        val uri = if (option.uriString == AlarmRingtoneManager.SYSTEM_DEFAULT_KEY) {
            AlarmRingtoneManager.getSystemDefaultUri(context)
        } else {
            runCatching { Uri.parse(option.uriString) }.getOrNull()
                ?: AlarmRingtoneManager.getSystemDefaultUri(context)
        }
        if (uri == null) {
            onEndedOrFailed()
            return
        }

        var createdPlayer: MediaPlayer? = null
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val player = MediaPlayer().apply {
                setAudioAttributes(attrs)
                if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                    java.io.FileInputStream(File(uri.path!!)).use { fis ->
                        setDataSource(fis.fd)
                    }
                } else {
                    setDataSource(context.applicationContext, uri)
                }
                setOnCompletionListener {
                    stop()
                    onEndedOrFailed()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    onEndedOrFailed()
                    true
                }
                prepare()
                start()
            }
            createdPlayer = player
            mediaPlayer = player
        } catch (_: Throwable) {
            runCatching { createdPlayer?.release() }
            try {
                val ringtone = RingtoneManager.getRingtone(context.applicationContext, uri)
                if (ringtone != null) {
                    ringtone.audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    ringtone.play()
                    fallbackRingtone = ringtone
                } else {
                    onEndedOrFailed()
                }
            } catch (_: Throwable) {
                onEndedOrFailed()
            }
        }
    }

    fun stop() {
        runCatching {
            mediaPlayer?.let { p ->
                if (p.isPlaying) p.stop()
                p.release()
            }
        }
        mediaPlayer = null
        runCatching { fallbackRingtone?.stop() }
        fallbackRingtone = null
    }
}
