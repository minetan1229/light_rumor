# 修正履歴: Phase 4 BeforeAfterOverlay モジュール分割

- **実施日時**: 2026-09-28
- **担当専門領域**: `android-ui`
- **コミットハッシュ**: `c983be9`

---

## 修正内容詳細

### 1. `app/src/main/java/com/lightrumor/ui/MaskCanvasOverlay.kt` (新規作成)
- `MaskViewportOverlay`: ズーム・パンが適用される内部プレビュー領域内に描画されるマスクキャンバス（ラジアル・リニア・ブラシストローク・中心ピン・半径変更ピン）
- `MaskEmptyQuickBar`: マスクが0件の時に上部に表示されるクイック作成バー（円形・線形グラデ・ブラシ）
- `MaskGestureOverlay`: マスクモード時の2本指ピンチズーム/パンおよび1本指でのピン移動・ブラシ補間描画ジェスチャー処理
- `MaskFloatingHud`: 画面左下のマスク操作HUDコントロール（表示モード切替、4色ルビカラー、ペン/消しゴム、太さ切替、クリア）

### 2. `app/src/main/java/com/lightrumor/ui/BeforeAfterOverlay.kt` (リファクタリング)
- 巨大だったマスク描画・操作部（約500行）を抽出し、上記コンポーネントの宣言的呼び出しに置換。
- **行数**: 1,210行 → 785行（425行削減、純粋な写真プレビュー・比較・クロップ枠・構図ガイドに集中）

### 3. `app/src/test/java/com/lightrumor/MaskCanvasOverlayTest.kt` (新規単体テスト)
- 表示モード3値サイクルの検証
- ブラシサイズ4段階サイクルの検証
- ブラシストローク1200件上限ガードと最新ストローク維持の検証
- ラジアル・リニアマスクの当たり判定とズーム倍率考慮の検証

---

## 検証結果
- **単体テスト**: `./gradlew testDebugUnitTest --rerun-tasks` → 全件PASS (BUILD SUCCESSFUL)
- **ビルド完全性**: `./gradlew assembleDebug` → BUILD SUCCESSFUL (41タスク完了)
