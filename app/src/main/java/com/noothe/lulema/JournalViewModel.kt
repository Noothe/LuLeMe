package com.noothe.lulema

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.AtomicFile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

internal class JournalRepository(private val app: Application) {
    private val prefs = app.getSharedPreferences("journal_v1", 0)
    val avatarFile = File(app.filesDir, "avatar.jpg")
    fun readEntries(): List<Entry> {
        val arr = JSONArray(prefs.getString("entries", "[]"))
        return List(arr.length()) { i ->
            arr.getJSONObject(i).let { Entry(it.getString("id"), it.getLong("time"), it.optString("mood"), it.optString("note")) }
        }.sortedByDescending { it.time }
    }
    fun writeEntries(entries: List<Entry>): Boolean = prefs.edit().putString("entries", JSONArray().apply {
        entries.forEach { e -> put(JSONObject().put("id", e.id).put("time", e.time).put("mood", e.mood).put("note", e.note)) }
    }.toString()).commit()
    fun readProfile() = Profile(prefs.getString("name", "匿名小鹿") ?: "匿名小鹿", prefs.getInt("limit", 0), prefs.getLong("avatarVersion", 0))
    fun writeProfile(p: Profile) = prefs.edit().putString("name",p.name).putInt("limit",p.monthlyLimit).putLong("avatarVersion",p.avatarVersion).commit()
    fun clearEntries() = prefs.edit().remove("entries").commit()
    fun storeAvatar(uri: Uri): Boolean {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        app.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options); Unit } ?: return false
        if (options.outWidth <= 0 || options.outHeight <= 0) return false
        var sample = 1
        while (maxOf(options.outWidth, options.outHeight) / sample > 768) sample *= 2
        val decoded = app.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return false
        val atomic = AtomicFile(avatarFile)
        val output = atomic.startWrite()
        try {
            check(decoded.compress(Bitmap.CompressFormat.JPEG, 88, output))
            atomic.finishWrite(output)
            return true
        } catch (e: Exception) {
            atomic.failWrite(output)
            throw e
        } finally { decoded.recycle() }
    }
}

internal class JournalViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = JournalRepository(app)
    var error by mutableStateOf<String?>(null)
        private set
    var entries by mutableStateOf(emptyList<Entry>())
        private set
    var profile by mutableStateOf(Profile())
        private set
    var readOnly by mutableStateOf(false)
        private set
    val avatarFile get() = repo.avatarFile
    init {
        try { entries = repo.readEntries(); profile = repo.readProfile() }
        catch (_: Exception) { readOnly = true; error = "本地数据读取失败。为避免覆盖旧记录，已暂停写入。" }
    }
    fun dismissError() { error = null }
    private fun save(next: List<Entry>): Boolean {
        if (readOnly) return false
        return try {
            if (repo.writeEntries(next)) { entries = next.sortedByDescending { it.time }; true }
            else { error = "保存失败，请重试。"; false }
        } catch (_: Exception) { error = "保存失败，请重试。"; false }
    }
    fun add(): String? {
        val e = Entry(UUID.randomUUID().toString(), System.currentTimeMillis())
        return if (save(listOf(e) + entries)) e.id else null
    }
    fun update(id: String, mood: String, note: String) = save(entries.map { if (it.id == id) it.copy(mood = mood, note = note.take(500)) else it })
    fun delete(id: String) = save(entries.filterNot { it.id == id })
    fun clear(): Boolean = save(emptyList())
    fun updateProfile(name: String, limit: Int): Boolean {
        if (readOnly) return false
        val p = profile.copy(name = name.trim().take(30).ifBlank { "匿名小鹿" }, monthlyLimit = limit.coerceIn(0,999))
        return saveProfile(p)
    }
    private fun saveProfile(p: Profile): Boolean = try {
        if (repo.writeProfile(p)) { profile = p; true } else { error = "个人设置保存失败。"; false }
    } catch (_: Exception) { error = "个人设置保存失败。"; false }
    fun changeAvatar(uri: Uri) {
        if (readOnly) return
        try { if (repo.storeAvatar(uri)) saveProfile(profile.copy(avatarVersion = System.currentTimeMillis())) else error = "无法读取图片。" }
        catch (_: Exception) { error = "头像保存失败。" }
    }
    fun resetAvatar() {
        if (readOnly) return
        if (saveProfile(profile.copy(avatarVersion = 0))) AtomicFile(repo.avatarFile).delete()
    }
}
