# 修正履歴: C++ Core パイプライン機能実装と堅牢化 (Step 1)

- **実施日時**: 2026-09-28
- **担当専門領域**: `cpp-core`
- **コミットハッシュ**: `7b36e3d`
- **ブランチ**: `feature/step1-cpp-core-pipeline-fix`

---

## 修正内容詳細

### 1. `src/ExportPipeline.cpp`
- **Split Toning（明暗別色補正）の実装**:
  - ハイライト（明部）とシャドウ（暗部）に別々の色相・彩度を適用。
  - balance（-100〜+100）に応じた pivot 計算と smoothstep 重み関数による自然なトーン分離。
  - 最大50%の線形補間ブレンドによる極端な白飛び/黒つぶれの防止。

### 2. `src/ImageWriter.cpp`
- **Linear DNG ColorMatrix1 の適正化**:
  - sRGB linear → CIE XYZ D65 標準変換マトリクス（IEC 61966-2-1:1999）を定義（分母10,000の SRATIONAL 形式）。
  - 第三者RAW現像ソフト（Lightroom等）でのDNG読み込み時の色再現精度を担保。

### 3. `src/DenoiseEngine.cpp`
- **Sharpening の radius & detail 制御の実装**:
  - `radiusScale` (0.5〜3.0): 広い近傍サンプリング幅による輪郭抽出スケール制御。
  - `detailThreshold` (0〜100): 最低エッジ強度以下の微小ノイズに対するシャープニング抑制。
  - 広い半径適用時の強度発散を防ぐ正規化係数の導入。

### 4. `src/MaskEngine.cpp`
- **SobelEdge マスクの空データガード**:
  - ピクセルデータが空の場合にゼロ（完全透明）初期化して安全に早期リターン。
- **ローカル Dehaze（霞除去/霞追加）の実装**:
  - マスク領域内限定での大気散乱補正（ダークチャンネル透過率推定による輝度回復・大気散乱追加）。

---

## 検証結果
- **C++ ネイティブビルド**: Android NDK arm64-v8a / armeabi-v7a / x86_64 すべてコンパイル・リンク成功
- **単体テスト**: `./gradlew testDebugUnitTest --rerun-tasks` → 全件PASS (BUILD SUCCESSFUL in 28s)
- **ビルド完全性**: `./gradlew assembleDebug` → BUILD SUCCESSFUL
