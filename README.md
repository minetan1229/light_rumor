# light_rumor

次世代プロフェッショナルRAW現像・写真編集スタジオ (Android)

[![Build & Release APK](https://github.com/minetan1229/light_rumor/actions/workflows/build-and-release.yml/badge.svg)](https://github.com/minetan1229/light_rumor/actions/workflows/build-and-release.yml)
[![Release](https://img.shields.io/github/v/release/minetan1229/light_rumor?color=FF7900&label=APK%20Release)](https://github.com/minetan1229/light_rumor/releases/latest)

---

## 概要

**light_rumor** は、スマートフォン上で本格的なRAW現像と画像編集を実現する、完全オフラインのAndroid向け写真編集アプリケーションです。

AI任せの自動補正に頼らず、写真家自身が光と色彩を直感的にコントロールできる手動調整を重視。32-bit浮動小数点リニア色空間パイプライン、Vulkanコンピュートシェーダー、プロ向け測定計器（RGB波形モニターなど）を備え、スタジオワークからフィールド撮影まで高精度な編集環境を提供します。

---

## 主な機能

### 📷 RAW & 高画質画像処理
- **幅広いフォーマット対応**: 各社RAWファイル（ARW / CR2 / CR3 / NEF / DNG等）および汎用画像（JPEG / PNG / HEIC / WebP / TIFF）のデコード
- **高階調現像パイプライン**: 32-bit浮動小数点リニア色空間による高品質な現像処理
- **多様なエクスポート**: 最高品質JPEG、16-bit TIFF、Linear DNG、WebP出力、メタデータ（Exif）保持、撮影情報ウォーターマーク合成

### 🎨 本格的な現像パラメーター
- **基本補正**: 露出、コントラスト、ハイライト、シャドウ、白レベル、黒レベル、自然な彩度、明瞭度、かすみ除去（Dehaze）
- **カラー調整**: ホワイトバランス（ケルビン・色合い）、8バンドHSLカラーミキサー、3ウェイカラーホイール、本格モノクロ現像
- **トーンカーブ**: RGBマスターおよび各色チャンネルカーブ、直感的なターゲット調整ツール（TAT）
- **ディテール & 光学補正**: 輝度・カラーノイズ低減、マスキング付きシャープネス、レンズ補正（歪曲収差・周辺光量・色収差）
- **ジオメトリ**: 自由・固定比率トリミング、精密回転、パース補正

### 📊 プロフェッショナル測定計器
- **リアルタイム計器**: リアルタイムRGB波形モニター（Waveform）、RGBパレード、ベクトルスコープ、RGBヒストグラム
- **撮影アシスト**: フォルスカラー、ゼブラパターン、フォーカスピーキング

### 🖌️ 高度なマスク & レタッチ
- **多彩なマスク機能**: 線形グラデーション、円形/楕円、筆圧対応ブラシ、輝度マスク、カラーマスク
- **スポット修復**: 局所領域の不要物除去（コピースタンプ・修復ブラシ）

### ⚙️ 撮影現場支援 & ワークフロー
- **ゼロ遅延カリング & 選別**: 高速プレビュー、レーティング・カラーラベル付け、4画面連動等倍比較
- **効率的なワークフロー**: パラメーター一括同期（Batch Sync）、XMPサイドカー互換、プリセット管理
- **高度な合成（スタッキング）**: フォーカススタッキング（深度合成）、星景追尾スタック、長時間露光合成、多重露光
- **テザー撮影**: USB-C接続によるカメラテザー撮影対応

### 🔒 完全オフライン & プライバシー保護
- 外部通信権限（インターネット権限）を一切持たず、すべての処理が端末ローカルで完結します。

---

## ダウンロード & インストール

最新バージョンのAPKは [Releases](https://github.com/minetan1229/light_rumor/releases/latest) からダウンロードできます。

### ⬇️ [**light_rumor v1.3.0 をダウンロード (APK)**](https://github.com/minetan1229/light_rumor/releases/download/v1.3.0/light_rumor-v1.3.0.apk)

**最新バージョン: v1.3.0 更新内容**
- **8色HSLカラーミキサー & モノクロミキサーのリアルタイム反映（`BeforeAfterOverlay.kt`, `ColorWaveformView.kt`）**:
  - カラーミキサーで赤・橙・黄・緑・水色・青・紫・マゼンタの各色相・彩度・輝度、およびカメラプライマリキャリブレーションを操作した際、画面上の写真プレビューとリアルタイムRGB波形モニターに即時（60fps）反映されるようカラーフィルターマトリクス演算を抜本拡張。
  - モノクロミキサーにおいて、8色すべての重みが正確にRGB輝度寄与ベクトルへ射影合成されるよう修正。
- **直感的で視覚的な操作UIへの全面刷新（`ColorMixerScreen.kt`, `LightroomSlider.kt`）**:
  - **8色光学カラーパレット（常時一覧表示）**: スクロール不要で8色すべてが一目で確認・選択可能。調整が加わっている色にはアンバー色のLED発光インジケーターを点灯。
  - **動的グラデーショントラック**:
    - 色相: マイナス方向の色 ← 原色 → プラス方向の色のグラデーションバー
    - 彩度: 無彩色グレー ← 原色（高彩度）のグラデーションバー
    - 輝度: ディープブラック ← 原色 → クリーンホワイトのグラデーションバー
    - モノクロ: 各色のティントから白へのモノクロ輝度グラデーションバー
  - **デュアル調整モード**:
    - `[色別]`: 選択した1色についての3スライダー集中調整（ワンタップで初期値に戻せる「RESET」ボタン付き）
    - `[色相 / 彩度 / 輝度]`: 8色のスライダーを一覧で比較しながらバランス調整
  - **カメラプライマリキャリブレーション**: 開閉可能なアコーディオンパネルとして整理。

**過去のバージョン: v1.2.0 更新内容**
- **XMPバリデーションと入出力完全性の強化 (`XmpPresetParser.kt`, `DevelopStudioScreen.kt`)**:
  - XMP以外のテキストやXMLを読み込んだ際に設定が初期値にリセットされる不具合を防止するため、XMP署名に加えCamera Raw (`crs:`) 調整設定項目の厳密なバリデーションを導入。
  - HSL（8色各色相・彩度・輝度）、トーンカーブLUT、ジオメトリ/クロップ（CropLeft/Top/Width/Height/Angle/Steps/Flip/Perspective/CompositionGuide）、スプリットトーン、レンズ補正、キャリブレーション等のCamera Raw標準全項目をシリアライズ・デシリアライズ対象に網羅。
  - ファイルI/OおよびXMLパース・シリアライズをコルーチン非同期（`Dispatchers.IO` / `Dispatchers.Default`）に移行し、処理中HUDを表示して画面フリーズを解消。
- **比較画面における採用フラグの即時UI反映とカタログ連動 (`MultiCompareView.kt`, `MainActivity.kt`)**:
  - 比較画面で採用・解除を切り替えた際に、即座にボタン表示（「採用中」/「採用」）が追従するようCompose State化。
  - 解除時も含め `onMetadataChanged` を新設して親画面のアイテムリストと即時同期し、`editHistoryCatalog.saveMetadataOnly` によって再読み込み時にも確実にフラグが復元されるよう統一。
- **比較モードにおける拡大時写真パンと長押し比較の適正化 (`BeforeAfterOverlay.kt`)**:
  - 左右分割・上下分割・並列比較モード中であっても、拡大時（`zoomScale > 1.05f`）の写真ドラッグパンおよびピンチズームが正常に動作するようジェスチャー制御を改善。
  - 触れた瞬間に作動していた長押しRAW比較の判定を修正し、一定時間（350ms）のホールドを検出した場合のみ補正前画像を表示するように改善。
- **履歴表示（フィルムリール）の確実なリコンポジション追従 (`HistoryManager.kt`, `AnalogReelHistoryBar.kt`)**:
  - `HistoryManager` の `revision` カウンタおよび `currentNodeId` をUIの監視キーに追加し、内容が同一のノード間移動時でも確実にステップ表示とUndo/Redo状態が追従するよう改善。
- **XMPプリセットのインポート・エクスポート連携 (`DevelopStudioScreen.kt`, `PresetBrowser.kt`)**:
  - Android Storage Access Framework (SAF) を用いて、外部のAdobe Camera Raw互換 `.xmp` ファイルの直接読み込みおよび現在のパラメータの `.xmp` 保存機能を接続。
- **EXIFメタデータ保存結果の厳密通知 (`DirectExifWriter.kt`, `ThumbZoneBottomBar.kt`)**:
  - 原画像直接保存・サイドカー保存・保存失敗の判定を厳密化し、正確なトースト通知を表示。
  - `XmpSidecarManager` のエラー伝播を整備し、`ColorLabel.NONE` 時に既存のカラーラベルを安全に解除可能化。
- **撮影日時の保護 (`MainActivity.kt`)**:
  - 履歴復元時に写真本来の `metadata.captureDate` が編集日時で上書きされていた不具合を解消。
- **写真選択ジェスチャーの改善と一貫した複数オープン (`QuickOpenScreen.kt`)**:
  - サムネイルタップ時のクロージャ固定を解消し、端末写真と最近の履歴を跨いだ複数選択時も過不足なくまとめて開けるよう修正。
- **幾何変換の履歴記録 (`CropRotateScreen.kt`)**:
  - 回転・反転操作時に Undo/Redo 履歴を確実に記録。
- **リアルタイム波形モニターの最適化と現像反映 (`ColorWaveformView.kt`)**:
  - 最小化時の不要な画素計算を即時スキップ。露出・色温度・コントラスト等を忠実に反映した波形表示に改善。
- **等倍ズームと写真比較選択の改善 (`MultiCompareView.kt`)**:
  - 固定倍率から解像度に応じた動的100%等倍ターゲットへの切り替えと、比較スロットごとの写真切り替えに対応。
- **CTestへのネイティブテスト全件登録 (`CMakeLists.txt`)**:
  - CTestに `phase1_test` 〜 `phase6_test` を登録し、全6件の自動回帰テストが100%パスすることを確認。

### インストール手順
1. 上記リンクから最新の `.apk` ファイルを端末にダウンロードします。
2. ダウンロードしたファイルをタップして開きます。
3. 「提供元不明のアプリのインストール」の許可を求められた場合は、画面の案内に従って許可してください。
4. インストールを完了し、アプリを起動します。

> [!TIP]
> **完全オフライン動作**: インターネット通信権限を一切持たないため、データ通信量を消費せず、プライベートな写真も安心して編集できます。

---

## 動作要件

- **OS**: Android 8.0 (API レベル 26) 以上
- **推奨アーキテクチャ**: 64-bit ARM (arm64-v8a)

---

## ビルド方法

### 必要環境
- Android Studio（または Android SDK Command-line Tools）
- Android SDK (API 35)
- Android NDK (27.0.12077973)
- CMake 3.22.1 以上
- JDK 17 以上

### Android APK のビルド
```bash
# デバッグビルド
./gradlew assembleDebug

# リリースビルド
./gradlew assembleRelease
# 生成先: app/build/outputs/apk/release/
```

### デスクトップ用ネイティブテストのビルド & 実行 (任意)
```bash
cmake -B build -G Ninja
cmake --build build
ctest --test-dir build --output-on-failure
```
