package com.lightrumor.ui

import com.lightrumor.PhotoItem

/**
 * コレクション画面における写真のソート順序。
 */
enum class PhotoSortOrder(val label: String) {
    DATE_DESC("日付 ↓"),
    DATE_ASC("日付 ↑"),
    RATING_DESC("星順 ★↓"),
    NAME_ASC("名前 A-Z")
}

/**
 * 与えられたソート順序に基づいて PhotoItem リストをソートした新しいリストを返す。
 */
fun List<PhotoItem>.sortedByOrder(order: PhotoSortOrder): List<PhotoItem> {
    return when (order) {
        PhotoSortOrder.DATE_DESC -> {
            sortedWith(
                compareByDescending<PhotoItem> { it.metadata.captureDate }
                    .thenByDescending { it.fileName }
            )
        }
        PhotoSortOrder.DATE_ASC -> {
            sortedWith(
                compareBy<PhotoItem> { it.metadata.captureDate.ifEmpty { "9999/99/99" } }
                    .thenBy { it.fileName }
            )
        }
        PhotoSortOrder.RATING_DESC -> {
            sortedWith(
                compareByDescending<PhotoItem> { it.metadata.rating }
                    .thenByDescending { it.metadata.captureDate }
                    .thenBy { it.fileName }
            )
        }
        PhotoSortOrder.NAME_ASC -> {
            sortedWith(
                compareBy<PhotoItem, String>(String.CASE_INSENSITIVE_ORDER) { it.fileName }
                    .thenByDescending { it.metadata.captureDate }
            )
        }
    }
}
