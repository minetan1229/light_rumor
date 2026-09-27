# 修正履歴: 最近の項目（履歴）の削除および星順・日付順ソート機能の実装

- **実施日時**: 2026-09-28
- **担当専門領域**: `android-ui` / `android-bridge`
- **コミットハッシュ**: `4b6dbca`
- **ブランチ**: `feature/recent-items-sort-and-delete`

---

## 修正内容詳細

### 1. `app/src/main/java/com/lightrumor/EditHistoryCatalog.kt`
- **履歴削除メソッドの追加**:
  - `removeRecentEntry(uri: String): Boolean`: 指定URIの単一エントリを最近の履歴から削除。
  - `removeRecentEntries(uris: Collection<String>): Int`: 複数URIの一括削除。
  - `clearRecentEntries()`: 最近の編集履歴全削除。
- **安全性**: 端末ストレージの元画像ファイルは削除せず、アプリ内の履歴カタログ（KEY_HISTORY）からの安全な除外処理を徹底。

### 2. `app/src/main/java/com/lightrumor/ui/PhotoSortOrder.kt` (新規作成)
- **ソート定義とソート拡張関数**:
  - `PhotoSortOrder`: `DATE_DESC`（日付 新しい順 ↓）、`DATE_ASC`（日付 古い順 ↑）、`RATING_DESC`（星順 ★↓）、`NAME_ASC`（名前順 A-Z）。
  - `List<PhotoItem>.sortedByOrder(order: PhotoSortOrder): List<PhotoItem>`: 日付・星評価・ファイル名の優先度付けによる安定ソート純粋関数。

### 3. `app/src/main/java/com/lightrumor/ui/QuickOpenScreen.kt`
- **ソート切り替えUI**:
  - タブバー直下に「並び順:」チップバーを追加。ワンタップで星順・日付順・名前順を切り替え可能に。
- **履歴削除アクション**:
  - 「最近の編集」タブで写真を選択中、下部アクションバーに「履歴から削除」ボタン（赤）を表示。
  - 「まとめて開く」ボタンと並べて安全・直感的に操作可能に。

### 4. `app/src/main/java/com/lightrumor/MainActivity.kt`
- `QuickOpenScreen` に `onDeleteRecentItems` コールバックを接続し、カタログからの削除と画面State（ecentItems）の即時更新を連動。

### 5. `app/src/test/java/com/lightrumor/PhotoSortAndCatalogDeleteTest.kt` (新規単体テスト)
- 日付降順・昇順ソートの正確性テスト
- 星評価降順ソート（★5最新 → ★5旧 → ★3 → ★0）の正確性テスト
- ファイル名アルファベット順ソートの正確性テスト
- カタログエントリの単一削除・一括削除・存在しないURI削除の正確性テスト

---

## 検証結果
- **単体テスト**: `./gradlew testDebugUnitTest --rerun-tasks` → 全件PASS (BUILD SUCCESSFUL in 13s)
- **ビルド完全性**: `./gradlew assembleDebug` → 全41タスク完了 BUILD SUCCESSFUL (11s)
