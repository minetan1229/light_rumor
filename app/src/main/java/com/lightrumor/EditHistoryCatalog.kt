package com.lightrumor

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * 編集履歴カタログ。
 * 編集した写真のURI、ファイル名、最終編集日時、現像パラメータを
 * SharedPreferencesにJSONで保存するシンプルなカタログマネージャー。
 * 最大50件の最近の編集履歴を保持。
 */
class EditHistoryCatalog(context: Context) {

    companion object {
        private const val PREFS_NAME = "light_rumor_catalog"
        private const val KEY_HISTORY = "edit_history"
        private const val KEY_STORE = "catalog_store_entries"
        private const val MAX_ENTRIES = 50
        fun paramsToJson(params: DevelopmentParams): String =
            HistoryCatalogJsonSerializer.paramsToJson(params)

        fun jsonToParams(json: String): DevelopmentParams =
            HistoryCatalogJsonSerializer.jsonToParams(json)

        fun masksToJson(masks: List<MaskLayerState>): String =
            HistoryCatalogJsonSerializer.masksToJson(masks)

        fun jsonToMasks(json: String): List<MaskLayerState> =
            HistoryCatalogJsonSerializer.jsonToMasks(json)
    }

    data class CatalogEntry(
        val uri: String,
        val filePath: String = "",
        val fileName: String = "",
        val lastEditedAt: Long = System.currentTimeMillis(),
        val devParamsJson: String = "",
        val masksJson: String = "",
        val rating: Int = 0,
        val pickStatus: String = "NONE",
        val colorLabel: String = "NONE",
        val captureDate: String = "",
        val cameraModel: String = "",
        val cameraMake: String = "",
        val lensModel: String = "",
        val fNumber: String = "",
        val exposureTime: String = "",
        val isoSpeed: String = "",
        val focalLength: String = "",
        val width: Int = 0,
        val height: Int = 0
    )

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun entryToJson(entry: CatalogEntry): JSONObject {
        val obj = JSONObject()
        obj.put("uri", entry.uri)
        obj.put("filePath", entry.filePath)
        obj.put("fileName", entry.fileName)
        obj.put("lastEditedAt", entry.lastEditedAt)
        obj.put("devParamsJson", entry.devParamsJson)
        obj.put("masksJson", entry.masksJson)
        obj.put("rating", entry.rating)
        obj.put("pickStatus", entry.pickStatus)
        obj.put("colorLabel", entry.colorLabel)
        obj.put("captureDate", entry.captureDate)
        obj.put("cameraModel", entry.cameraModel)
        obj.put("cameraMake", entry.cameraMake)
        obj.put("lensModel", entry.lensModel)
        obj.put("fNumber", entry.fNumber)
        obj.put("exposureTime", entry.exposureTime)
        obj.put("isoSpeed", entry.isoSpeed)
        obj.put("focalLength", entry.focalLength)
        obj.put("width", entry.width)
        obj.put("height", entry.height)
        return obj
    }

    private fun jsonToEntry(obj: JSONObject): CatalogEntry {
        return CatalogEntry(
            uri = obj.getString("uri"),
            filePath = if (obj.has("filePath")) obj.getString("filePath") else "",
            fileName = if (obj.has("fileName")) obj.getString("fileName") else "",
            lastEditedAt = if (obj.has("lastEditedAt")) obj.getLong("lastEditedAt") else 0L,
            devParamsJson = if (obj.has("devParamsJson")) obj.getString("devParamsJson") else "",
            masksJson = if (obj.has("masksJson")) obj.getString("masksJson") else "",
            rating = if (obj.has("rating")) obj.getInt("rating") else 0,
            pickStatus = if (obj.has("pickStatus")) obj.getString("pickStatus") else "NONE",
            colorLabel = if (obj.has("colorLabel")) obj.getString("colorLabel") else "NONE",
            captureDate = if (obj.has("captureDate")) obj.getString("captureDate") else "",
            cameraModel = if (obj.has("cameraModel")) obj.getString("cameraModel") else "",
            cameraMake = if (obj.has("cameraMake")) obj.getString("cameraMake") else "",
            lensModel = if (obj.has("lensModel")) obj.getString("lensModel") else "",
            fNumber = if (obj.has("fNumber")) obj.getString("fNumber") else "",
            exposureTime = if (obj.has("exposureTime")) obj.getString("exposureTime") else "",
            isoSpeed = if (obj.has("isoSpeed")) obj.getString("isoSpeed") else "",
            focalLength = if (obj.has("focalLength")) obj.getString("focalLength") else "",
            width = if (obj.has("width")) obj.getInt("width") else 0,
            height = if (obj.has("height")) obj.getInt("height") else 0
        )
    }

    @Synchronized
    private fun getAllStoreMap(): MutableMap<String, CatalogEntry> {
        val map = mutableMapOf<String, CatalogEntry>()
        val storeJson = prefs.getString(KEY_STORE, null)
        if (storeJson != null) {
            try {
                val array = JSONArray(storeJson)
                for (i in 0 until array.length()) {
                    val entry = jsonToEntry(array.getJSONObject(i))
                    map[entry.uri] = entry
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else {
            // Migrate from legacy KEY_HISTORY if KEY_STORE was not set
            val legacyRecent = getRecentEntries()
            for (entry in legacyRecent) {
                map[entry.uri] = entry
            }
        }
        return map
    }

    @Synchronized
    private fun saveStoreMap(map: Map<String, CatalogEntry>) {
        val array = JSONArray()
        for (entry in map.values) {
            array.put(entryToJson(entry))
        }
        prefs.edit().putString(KEY_STORE, array.toString()).apply()
    }

    @Synchronized
    fun saveEntry(
        uri: String,
        fileName: String,
        params: DevelopmentParams,
        filePath: String = "",
        metadata: CullingItemMetadata? = null,
        masks: List<MaskLayerState>? = null
    ) {
        val storeMap = getAllStoreMap()
        val existing = storeMap[uri]

        val resolvedFilePath = if (filePath.isNotEmpty()) filePath else (existing?.filePath ?: "")
        val resolvedRating = metadata?.rating ?: existing?.rating ?: 0
        val resolvedPickStatus = metadata?.pickStatus?.name ?: existing?.pickStatus ?: "NONE"
        val resolvedColorLabel = metadata?.colorLabel?.name ?: existing?.colorLabel ?: "NONE"
        val resolvedCaptureDate = metadata?.captureDate ?: (existing?.captureDate ?: "")
        val resolvedCameraModel = metadata?.cameraModel ?: (existing?.cameraModel ?: "")
        val resolvedCameraMake = metadata?.cameraMake ?: (existing?.cameraMake ?: "")
        val resolvedLensModel = metadata?.lensModel ?: (existing?.lensModel ?: "")
        val resolvedFNumber = metadata?.fNumber ?: (existing?.fNumber ?: "")
        val resolvedExposureTime = metadata?.exposureTime ?: (existing?.exposureTime ?: "")
        val resolvedIsoSpeed = metadata?.isoSpeed ?: (existing?.isoSpeed ?: "")
        val resolvedFocalLength = metadata?.focalLength ?: (existing?.focalLength ?: "")
        val resolvedWidth = if ((metadata?.width ?: 0) > 0) metadata!!.width else (existing?.width ?: 0)
        val resolvedHeight = if ((metadata?.height ?: 0) > 0) metadata!!.height else (existing?.height ?: 0)
        val resolvedMasksJson = if (masks != null) masksToJson(masks) else (existing?.masksJson ?: "")

        val newEntry = CatalogEntry(
            uri = uri,
            filePath = resolvedFilePath,
            fileName = fileName.ifEmpty { existing?.fileName ?: "" },
            lastEditedAt = System.currentTimeMillis(),
            devParamsJson = paramsToJson(params),
            masksJson = resolvedMasksJson,
            rating = resolvedRating,
            pickStatus = resolvedPickStatus,
            colorLabel = resolvedColorLabel,
            captureDate = resolvedCaptureDate,
            cameraModel = resolvedCameraModel,
            cameraMake = resolvedCameraMake,
            lensModel = resolvedLensModel,
            fNumber = resolvedFNumber,
            exposureTime = resolvedExposureTime,
            isoSpeed = resolvedIsoSpeed,
            focalLength = resolvedFocalLength,
            width = resolvedWidth,
            height = resolvedHeight
        )

        // 1. Always persist permanently in storeMap (NO 50 LIMIT DELETION)
        storeMap[uri] = newEntry
        saveStoreMap(storeMap)

        // 2. Maintain recent 50 history entries for quick access
        val currentEntries = getRecentEntries().toMutableList()
        currentEntries.removeAll { it.uri == uri }
        currentEntries.add(0, newEntry)

        if (currentEntries.size > MAX_ENTRIES) {
            currentEntries.subList(MAX_ENTRIES, currentEntries.size).clear()
        }

        val jsonArray = JSONArray()
        for (entry in currentEntries) {
            jsonArray.put(entryToJson(entry))
        }
        prefs.edit().putString(KEY_HISTORY, jsonArray.toString()).apply()
    }

    suspend fun saveEntryAsync(
        uri: String,
        fileName: String,
        params: DevelopmentParams,
        filePath: String = "",
        metadata: CullingItemMetadata? = null,
        masks: List<MaskLayerState>? = null
    ) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        saveEntry(uri, fileName, params, filePath, metadata, masks)
    }

    @Synchronized
    fun saveMetadataOnly(
        uri: String,
        fileName: String,
        filePath: String,
        metadata: CullingItemMetadata,
        params: DevelopmentParams? = null
    ) {
        val existing = getEntryForUri(uri)
        val devParams = params ?: (existing?.devParamsJson?.let { jsonToParams(it) } ?: DevelopmentParams())
        saveEntry(
            uri = uri,
            fileName = fileName.ifEmpty { existing?.fileName ?: "" },
            params = devParams,
            filePath = if (filePath.isNotEmpty()) filePath else (existing?.filePath ?: ""),
            metadata = metadata,
            masks = existing?.masksJson?.let { jsonToMasks(it) }
        )
    }

    @Synchronized
    fun getRecentEntries(): List<CatalogEntry> {
        val jsonStr = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        val list = mutableListOf<CatalogEntry>()
        try {
            val jsonArray = JSONArray(jsonStr)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(jsonToEntry(obj))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list.sortedByDescending { it.lastEditedAt }
    }

    suspend fun getRecentEntriesAsync(): List<CatalogEntry> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        getRecentEntries()
    }

    /**
     * 最近の編集履歴から特定のURIのエントリを削除する。
     */
    @Synchronized
    fun removeRecentEntry(uri: String): Boolean {
        val currentEntries = getRecentEntries().toMutableList()
        val removed = currentEntries.removeAll { it.uri == uri }
        if (removed) {
            val jsonArray = JSONArray()
            for (entry in currentEntries) {
                jsonArray.put(entryToJson(entry))
            }
            prefs.edit().putString(KEY_HISTORY, jsonArray.toString()).apply()
        }
        return removed
    }

    /**
     * 最近の編集履歴から複数のURIのエントリを一括削除する。
     */
    @Synchronized
    fun removeRecentEntries(uris: Collection<String>): Int {
        if (uris.isEmpty()) return 0
        val uriSet = uris.toSet()
        val currentEntries = getRecentEntries().toMutableList()
        val initialSize = currentEntries.size
        currentEntries.removeAll { it.uri in uriSet }
        val removedCount = initialSize - currentEntries.size
        if (removedCount > 0) {
            val jsonArray = JSONArray()
            for (entry in currentEntries) {
                jsonArray.put(entryToJson(entry))
            }
            prefs.edit().putString(KEY_HISTORY, jsonArray.toString()).apply()
        }
        return removedCount
    }

    /**
     * 最近の編集履歴を全消去する。
     */
    @Synchronized
    fun clearRecentEntries() {
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    @Synchronized
    fun getEntryForUri(uri: String): CatalogEntry? {
        val storeMap = getAllStoreMap()
        return storeMap[uri] ?: getRecentEntries().find { it.uri == uri }
    }

    fun getParamsForUri(uri: String): DevelopmentParams? {
        val entry = getEntryForUri(uri) ?: return null
        return if (entry.devParamsJson.isNotEmpty()) jsonToParams(entry.devParamsJson) else null
    }

    fun getMasksForUri(uri: String): List<MaskLayerState> {
        val entry = getEntryForUri(uri) ?: return emptyList()
        return if (entry.masksJson.isNotEmpty()) jsonToMasks(entry.masksJson) else emptyList()
    }

    fun applyMetadataFromCatalog(uri: String, meta: CullingItemMetadata) {
        val entry = getEntryForUri(uri) ?: return
        if (entry.rating > 0) meta.rating = entry.rating
        if (entry.pickStatus != "NONE") {
            try {
                meta.pickStatus = PickStatus.valueOf(entry.pickStatus)
            } catch (_: Exception) {}
        }
        if (entry.colorLabel != "NONE") {
            try {
                meta.colorLabel = ColorLabel.valueOf(entry.colorLabel)
            } catch (_: Exception) {}
        }
        meta.cameraModel = entry.cameraModel
        meta.cameraMake = entry.cameraMake
        meta.lensModel = entry.lensModel
        meta.fNumber = entry.fNumber
        meta.exposureTime = entry.exposureTime
        meta.isoSpeed = entry.isoSpeed
        meta.focalLength = entry.focalLength
        if (entry.captureDate.isNotEmpty() && meta.captureDate.isEmpty()) meta.captureDate = entry.captureDate
        if (entry.width > 0) meta.width = entry.width
        if (entry.height > 0) meta.height = entry.height
    }
}
