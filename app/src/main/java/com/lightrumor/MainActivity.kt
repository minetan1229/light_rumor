package com.lightrumor

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.lightrumor.ui.BatchSyncDialog
import com.lightrumor.ui.CullingScreen
import com.lightrumor.ui.DevelopStudioScreen
import com.lightrumor.ui.MultiCompareView
import com.lightrumor.ui.QuickOpenScreen
import kotlinx.coroutines.launch
import java.io.File

/**
 * Main Activity of light_rumor.
 * Seamlessly transitions from Collection to Culling Screen or Develop Studio.
 */
class MainActivity : ComponentActivity() {

    private lateinit var pickerLauncher: PhotoPickerLauncher
    private lateinit var cacheManager: CullingCacheManager
    private lateinit var editHistoryCatalog: EditHistoryCatalog
    private lateinit var photoRepository: PhotoRepository

    // Mutable state hoisted to Activity level so PhotoPickerLauncher callback can update it
    private val _photoItems = mutableStateOf<List<PhotoItem>>(emptyList())
    private val _currentIndex = mutableStateOf(0)

    private suspend fun resolvePhotoItem(uri: Uri): PhotoItem =
        photoRepository.resolvePhotoItem(uri)

    private fun handleIncomingIntent(intent: android.content.Intent?) {
        if (intent == null) return
        val uris = mutableListOf<Uri>()

        @Suppress("DEPRECATION")
        val intentUris = intent.getParcelableArrayListExtra<Uri>(IntentHandlerActivity.EXTRA_PHOTO_URIS)
        if (intentUris != null) {
            uris.addAll(intentUris)
        }

        intent.data?.let { dataUri ->
            if (!uris.contains(dataUri)) uris.add(dataUri)
        }

        if (intent.action == android.content.Intent.ACTION_SEND) {
            @Suppress("DEPRECATION")
            (intent.getParcelableExtra<Uri>(android.content.Intent.EXTRA_STREAM))?.let {
                if (!uris.contains(it)) uris.add(it)
            }
        } else if (intent.action == android.content.Intent.ACTION_SEND_MULTIPLE) {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayListExtra<Uri>(android.content.Intent.EXTRA_STREAM)?.let { list ->
                for (u in list) {
                    if (!uris.contains(u)) uris.add(u)
                }
            }
        }

        if (uris.isNotEmpty()) {
            lifecycleScope.launch {
                val newItems = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    uris.map { resolvePhotoItem(it) }
                }
                _photoItems.value = newItems
                _currentIndex.value = 0
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cacheManager = CullingCacheManager(this)
        editHistoryCatalog = EditHistoryCatalog(this)
        photoRepository = PhotoRepository(this, editHistoryCatalog)

        // Register ActivityResult launchers BEFORE setContent (must be in CREATED state)
        pickerLauncher = PhotoPickerLauncher(this) { selectedUris ->
            lifecycleScope.launch {
                val newItems = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    selectedUris.map { resolvePhotoItem(it) }
                }
                if (_photoItems.value.isEmpty()) {
                    _photoItems.value = newItems
                    _currentIndex.value = 0
                } else {
                    val existingUris = _photoItems.value.map { it.uri.toString() }.toSet()
                    val toAppend = newItems.filter { !existingUris.contains(it.uri.toString()) }
                    _photoItems.value = _photoItems.value + toAppend
                }
            }
        }

        // Handle incoming URIs from IntentHandlerActivity or external share
        handleIncomingIntent(intent)

        enableEdgeToEdge()
        setContent {
            LightRumorTheme(isDark = true) {
                val context = LocalContext.current
                val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                val coroutineScope = rememberCoroutineScope()

                val photoItems by _photoItems
                var currentIndex by _currentIndex
                var isCompareMode by remember { mutableStateOf(false) }
                var isBatchSyncOpen by remember { mutableStateOf(false) }
                var activeDevelopItem by remember { mutableStateOf<PhotoItem?>(null) }

                // 権限管理＆コレクション写真リスト
                var hasStoragePermission by remember { mutableStateOf(MediaCollectionManager.hasPermission(context)) }
                var devicePhotos by remember { mutableStateOf<List<PhotoItem>>(emptyList()) }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { isGranted ->
                    hasStoragePermission = isGranted
                    if (isGranted) {
                        coroutineScope.launch {
                            devicePhotos = MediaCollectionManager.queryDevicePhotos(context)
                        }
                    }
                }

                DisposableEffect(lifecycleOwner, hasStoragePermission) {
                    val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                        if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME && hasStoragePermission) {
                            coroutineScope.launch {
                                devicePhotos = MediaCollectionManager.queryDevicePhotos(context)
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                var recentItems by remember { mutableStateOf<List<PhotoItem>>(emptyList()) }
                LaunchedEffect(photoItems.isEmpty()) {
                    if (photoItems.isEmpty()) {
                        val items = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            val recentEntries = editHistoryCatalog.getRecentEntries()
                            recentEntries.map { entry ->
                                PhotoItem(
                                    uri = Uri.parse(entry.uri),
                                    filePath = entry.filePath,
                                    fileName = entry.fileName,
                                    isRaw = ThumbnailLoader.isRawFile(entry.fileName.ifEmpty { entry.filePath }),
                                    developParams = editHistoryCatalog.getParamsForUri(entry.uri) ?: DevelopmentParams(),
                                    maskLayers = editHistoryCatalog.getMasksForUri(entry.uri)
                                ).apply {
                                    editHistoryCatalog.applyMetadataFromCatalog(entry.uri, metadata)
                                    // 撮影日時が未設定の場合のみ編集日時でフォールバックし、既存の撮影日時は上書きしない
                                    if (metadata.captureDate.isEmpty() && entry.lastEditedAt > 0) {
                                        metadata.captureDate = java.text.SimpleDateFormat("yyyy/MM/dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(entry.lastEditedAt))
                                    }
                                }
                            }
                        }
                        recentItems = items
                    }
                }

                when {
                    // 1. コレクション画面 (写真未選択時)
                    photoItems.isEmpty() -> {
                        QuickOpenScreen(
                            cacheManager = cacheManager,
                            hasPermission = hasStoragePermission,
                            onRequestPermission = {
                                permissionLauncher.launch(MediaCollectionManager.getRequiredPermission())
                            },
                            onOpenMultiplePhotos = { pickerLauncher.openMultiplePhotos() },
                            devicePhotos = devicePhotos,
                            recentItems = recentItems,
                            onOpenBatch = { selectedList ->
                                coroutineScope.launch {
                                    val resolvedList = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        selectedList.map { item ->
                                            resolvePhotoItem(item.uri)
                                        }
                                    }
                                    _photoItems.value = resolvedList
                                    _currentIndex.value = 0
                                }
                            },
                            onDeleteRecentItems = { urisToDelete ->
                                editHistoryCatalog.removeRecentEntries(urisToDelete)
                                val remaining = recentItems.filterNot { it.uri.toString() in urisToDelete }
                                recentItems = remaining
                            }
                        )
                    }

                    // 2. マスター現像スタジオ (Phase 3)
                    activeDevelopItem != null -> {
                        DevelopStudioScreen(
                            photoItem = activeDevelopItem!!,
                            cacheManager = cacheManager,
                            onBack = { updatedParams, updatedMasks ->
                                activeDevelopItem?.let { item ->
                                    item.developParams = updatedParams
                                    item.maskLayers = updatedMasks
                                    editHistoryCatalog.saveEntry(
                                        uri = item.uri.toString(),
                                        fileName = item.fileName,
                                        params = updatedParams,
                                        filePath = item.filePath,
                                        metadata = item.metadata,
                                        masks = updatedMasks
                                    )
                                }
                                activeDevelopItem = null
                            }
                        )
                    }

                    // 3. 複数画面比較モード (2画面/4画面)
                    isCompareMode -> {
                        MultiCompareView(
                            items = photoItems,
                            cacheManager = cacheManager,
                            editHistoryCatalog = editHistoryCatalog,
                            onCloseCompare = { isCompareMode = false },
                            onSelectWinner = { winner ->
                                val idx = photoItems.indexOf(winner)
                                if (idx >= 0) currentIndex = idx
                                isCompareMode = false
                            },
                            onMetadataChanged = { changedItem, updatedMeta ->
                                changedItem.metadata = updatedMeta
                                val idx = photoItems.indexOfFirst { it.uri == changedItem.uri }
                                if (idx >= 0) {
                                    photoItems[idx].metadata = updatedMeta
                                }
                            }
                        )
                    }

                    // 4. 高速選別画面 (CullingScreen)
                    else -> {
                        CullingScreen(
                            items = photoItems,
                            currentIndex = currentIndex,
                            onIndexChanged = { newIdx -> currentIndex = newIdx },
                            cacheManager = cacheManager,
                            onOpenMultiCompare = { isCompareMode = true },
                            onOpenBatchSync = { isBatchSyncOpen = true },
                            onOpenDevelop = { item -> activeDevelopItem = item },
                            onAddPhotos = { pickerLauncher.openMultiplePhotos() },
                            editHistoryCatalog = editHistoryCatalog,
                            onBackToLauncher = { _photoItems.value = emptyList() }
                        )

                        // 一括同期ダイアログ
                        if (isBatchSyncOpen && photoItems.isNotEmpty()) {
                            val safeIndex = currentIndex.coerceIn(photoItems.indices)
                            val currentItem = photoItems[safeIndex]
                            val targetItems = photoItems.filterIndexed { idx, _ -> idx != safeIndex }
                            BatchSyncDialog(
                                sourceItem = currentItem,
                                targetItems = targetItems,
                                onDismiss = { isBatchSyncOpen = false },
                                onSyncApplied = {
                                    isBatchSyncOpen = false
                                    targetItems.forEach { target ->
                                        editHistoryCatalog.saveEntry(
                                            uri = target.uri.toString(),
                                            fileName = target.fileName,
                                            params = target.developParams,
                                            filePath = target.filePath,
                                            metadata = target.metadata
                                        )
                                    }
                                    _photoItems.value = _photoItems.value.map { it.copy() }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cacheManager.cancel()
    }
}
