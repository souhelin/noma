package com.noma.filemanager.data

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import com.noma.filemanager.model.SortField
import com.noma.filemanager.model.SortOrder
import com.noma.filemanager.model.SortSpec
import com.noma.filemanager.model.Settings
import com.noma.filemanager.model.ThemeOption
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Persistência das configurações do noma (SharedPreferences) e da
 * última localização/ordenação por pasta.
 */
class SettingsRepository(context: Context) {

    private val prefs: SettingsPrefs =
        SettingsPrefs(context.getSharedPreferences("noma_settings", Context.MODE_PRIVATE))

    /** Emite as configurações atuais e cada alteração. */
    val settings: Flow<Settings> = callbackFlow {
        val listener =
            SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(prefs.read()) }
        prefs.raw.registerOnSharedPreferenceChangeListener(listener)
        trySend(prefs.read())
        awaitClose { prefs.raw.unregisterOnSharedPreferenceChangeListener(listener) }
    }.conflate()

    fun current(): Settings = prefs.read()

    suspend fun write(settings: Settings) = withContext(Dispatchers.IO) {
        prefs.write(settings)
    }

    fun readDirSort(treeUri: Uri, documentId: String): SortSpec? =
        prefs.readDirSort(treeUri, documentId)

    suspend fun writeDirSort(treeUri: Uri, documentId: String, spec: SortSpec) =
        withContext(Dispatchers.IO) {
            prefs.writeDirSort(treeUri, documentId, spec)
        }

    fun readLastLocation(): Pair<Uri, String>? = prefs.readLastLocation()

    suspend fun writeLastLocation(treeUri: Uri, documentId: String) =
        withContext(Dispatchers.IO) {
            prefs.writeLastLocation(treeUri, documentId)
        }

    suspend fun clearLastLocation() = withContext(Dispatchers.IO) {
        prefs.clearLastLocation()
    }
}

/** Internamente isolado para facilitar testes futuros. */
private class SettingsPrefs(private val prefs: SharedPreferences) {

    val raw: SharedPreferences get() = prefs

    fun read(): Settings {
        val theme = enumValueOrDefault(prefs.getString(KEY_THEME, null), ThemeOption.SYSTEM)
        val dynamic = prefs.getBoolean(KEY_DYNAMIC_COLOR, true)
        val hidden = prefs.getBoolean(KEY_SHOW_HIDDEN, false)
        val confirm = prefs.getBoolean(KEY_CONFIRM_DELETE, true)
        val extensions = prefs.getBoolean(KEY_SHOW_EXTENSIONS, true)
        val field = enumValueOrDefault(prefs.getString(KEY_DEFAULT_SORT_FIELD, null), SortField.NAME)
        val order = enumValueOrDefault(prefs.getString(KEY_DEFAULT_SORT_ORDER, null), SortOrder.ASC)
        return Settings(
            theme = theme,
            dynamicColor = dynamic,
            showHidden = hidden,
            confirmDelete = confirm,
            showExtensions = extensions,
            defaultSort = SortSpec(field, order),
        )
    }

    fun write(settings: Settings) {
        prefs.edit()
            .putString(KEY_THEME, settings.theme.name)
            .putBoolean(KEY_DYNAMIC_COLOR, settings.dynamicColor)
            .putBoolean(KEY_SHOW_HIDDEN, settings.showHidden)
            .putBoolean(KEY_CONFIRM_DELETE, settings.confirmDelete)
            .putBoolean(KEY_SHOW_EXTENSIONS, settings.showExtensions)
            .putString(KEY_DEFAULT_SORT_FIELD, settings.defaultSort.field.name)
            .putString(KEY_DEFAULT_SORT_ORDER, settings.defaultSort.order.name)
            .apply()
    }

    fun readDirSort(treeUri: Uri, documentId: String): SortSpec? {
        val raw = prefs.getString(dirSortKey(treeUri, documentId), null) ?: return null
        val parts = raw.split(',')
        if (parts.size != 2) return null
        val field = enumValueOrNull<SortField>(parts[0]) ?: return null
        val order = enumValueOrNull<SortOrder>(parts[1]) ?: return null
        return SortSpec(field, order)
    }

    fun writeDirSort(treeUri: Uri, documentId: String, spec: SortSpec) {
        prefs.edit()
            .putString(
                dirSortKey(treeUri, documentId),
                "${spec.field.name},${spec.order.name}",
            )
            .apply()
    }

    fun readLastLocation(): Pair<Uri, String>? {
        val raw = prefs.getString(KEY_LAST_LOCATION, null) ?: return null
        val separator = raw.indexOf('|')
        if (separator <= 0 || separator == raw.lastIndex) return null
        val uri = runCatching { Uri.parse(raw.substring(0, separator)) }.getOrNull() ?: return null
        val documentId = raw.substring(separator + 1)
        if (documentId.isEmpty()) return null
        return uri to documentId
    }

    fun writeLastLocation(treeUri: Uri, documentId: String) {
        prefs.edit().putString(KEY_LAST_LOCATION, "$treeUri|$documentId").apply()
    }

    fun clearLastLocation() {
        prefs.edit().remove(KEY_LAST_LOCATION).apply()
    }

    private fun dirSortKey(treeUri: Uri, documentId: String): String =
        "sort:$treeUri|$documentId"

    private inline fun <reified T : Enum<T>> enumValueOrDefault(raw: String?, default: T): T =
        enumValueOrNull(raw) ?: default

    private inline fun <reified T : Enum<T>> enumValueOrNull(raw: String?): T? =
        raw?.let { value -> enumValues<T>().firstOrNull { it.name == value } }

    private companion object {
        const val KEY_THEME = "theme"
        const val KEY_DYNAMIC_COLOR = "dynamic_color"
        const val KEY_SHOW_HIDDEN = "show_hidden"
        const val KEY_CONFIRM_DELETE = "confirm_delete"
        const val KEY_SHOW_EXTENSIONS = "show_extensions"
        const val KEY_DEFAULT_SORT_FIELD = "default_sort_field"
        const val KEY_DEFAULT_SORT_ORDER = "default_sort_order"
        const val KEY_LAST_LOCATION = "last_location"
    }
}
