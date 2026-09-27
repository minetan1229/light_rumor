# 修正履歴: 初期安全モジュール化リファクタリング

- **日時**: 2026-09-27
- **コミット**:
  - `e806922`: test: add pinning unit tests for DevelopmentParams, EditHistoryCatalog, HistoryManager, and RAW detection
  - `8dff43e`: refactor: extract HistoryCatalogJsonSerializer from EditHistoryCatalog
  - `ecb1f90`: refactor: extract DevelopTopBar, XmpProgressOverlay, and StudioMode from DevelopStudioScreen
  - `253869d`: refactor: extract PhotoRepository from MainActivity

---

## 1. 目的と背景
コードベースの肥大化・スパゲッティ化を解消するため、専門サブエージェントによる事前調査を実施。
過去のバグ修正やエッジケース対応で導入された「絶対に消してはいけない不変条件」を100%保護しながら、無変更抽出（Extract）と監査役サブエージェントによる差分レビューを徹底した段階的リファクタリングを実施。

---

## 2. 実施内容

### (1) 防護テスト網の構築（Phase 1）
- `app/src/test/java/com/lightrumor/DevelopmentParamsTest.kt`（新設）: 自前 `equals`/`hashCode`、`deepCopy()` 完全性、`BatchSyncOptions.merge()` の選択的マージ。
- `app/src/test/java/com/lightrumor/EditHistoryCatalogTest.kt`（新設）: `paramsToJson`/`jsonToParams`、`masksToJson`/`jsonToMasks` のラウンドトリップ完全性。
- `app/src/test/java/com/lightrumor/HistoryManagerTest.kt`（拡充）: 操作ごとの `revision` インクリメント、ノード100件超過時の `currentNodeId` 保護。
- `app/src/test/java/com/lightrumor/XmpSidecarAndExifTest.kt`（新設）: RAWファイル拡張子判定とXMPサイドカー保護。

### (2) データ・永続化層の分離（Phase 2）
- `EditHistoryCatalog.kt` から JSON シリアライザ（約400行）を `HistoryCatalogJsonSerializer.kt` へ無変更抽出。
- `EditHistoryCatalog.Companion` に委譲メソッドを残し、完全な後方互換性を維持（725行 → 298行へ削減）。

### (3) UIサブコンポーネントの切り出し（Phase 3）
- `DevelopStudioScreen.kt` から `DevelopTopBar.kt`（ヘッダーHUD）、`XmpProgressOverlay.kt`（処理中HUD）、`StudioMode.kt`（Enum定義）を抽出（582行 → 390行へ削減）。

### (4) ファイルI/O・リポジトリ層の分離（Phase 4）
- `MainActivity.kt` から URI解決、EXIF抽出、アトミックリネーム付きRAWキャッシュ、500MBトリムを `PhotoRepository.kt` へ抽出（382行 → 299行へ削減）。
- 撮影日時（`metadata.captureDate`）保護ロジックを確実に温存。

---

## 3. 検証結果
- サブエージェントによる全コード差分監査: **承認（APPROVED）**
- `./gradlew testDebugUnitTest`: **全件成功**
- `./gradlew assembleDebug`: **ビルド成功 (APK生成完了)**
