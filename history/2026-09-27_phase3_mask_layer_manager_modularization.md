# 修正履歴: Phase 3 MaskLayerManager モジュール分割

- **実施日時**: 2026-09-27
- **コミットハッシュ**: `8650377`
- **目的**:
  `MaskLayerManager.kt`（767行）が抱えていた局所調整パネル・スタイラスキャンバス・マスク追加モーダルの責務を分離し、責務単体コンポーネントへ分割する。

---

## 変更内容詳細

### 1. `app/src/main/java/com/lightrumor/ui/MaskParamEditor.kt` (新規作成)
- `LocalAdjustmentsPanel`: 露出・コントラスト・ハイライト・シャドウ・彩度・明瞭度の局所調整パネル
- `LocalSliderMini`: スライダーUI（[−][+]タップで5%ステップ変化）

### 2. `app/src/main/java/com/lightrumor/ui/MaskStylusCanvas.kt` (新規作成)
- `StylusBrushCanvas`: Android MotionEvent筆圧対応のブラシキャンバス（消しゴムモード・全消去・ストローク管理）

### 3. `app/src/main/java/com/lightrumor/ui/AddMaskModal.kt` (新規作成)
- `AddMaskModal`: マスク種別選択モーダル（9種類の MaskType から選択）

### 4. `app/src/main/java/com/lightrumor/ui/MaskLayerManager.kt` (変更)
- 上記3コンポーネントを抽出・削除し、レイヤースタック管理（`MaskLayerManager`, `MaskLayerRow`）のみに集中
- 767行 → 391行（376行削減・約49%圧縮）

### 5. 新規テスト整備
- `app/src/test/java/com/lightrumor/MaskParamEditorTest.kt`: ディープコピー整合性・スライダーステップ計算・境界クランプ

---

## 検証結果
- **単体テスト**: `./gradlew testDebugUnitTest --rerun-tasks` → 全件PASS（BUILD SUCCESSFUL in 13s）
- **ビルド完全性**: `./gradlew assembleDebug` → BUILD SUCCESSFUL（41タスク完了）
