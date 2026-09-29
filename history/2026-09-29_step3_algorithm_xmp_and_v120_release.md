# 2026-09-29 Step 3 アルゴリズム最適化・XMPリセット保証・JniBridge構文修正・v1.2.0リリース準備

## 概要
- 多重露光平均スタック（FocusStacker.cpp）の再帰的逐次平均化の修正。
- カッパシグマクリッピング（AstroAligner.cpp）の全ソートを std::nth_element による高速化へ改善。
- XmpPresetParser.kt においてCamera Raw互換の初期値ゼロリセットを保証（設定なし時の全項目初期値化）。
- src/JniBridge.cpp のループ外無効 break; 構文エラーの解消と完全ビルド検証。
- .github/workflows/build-and-release.yml のタグ名フォールバック同期（v1.2.0）。

## 検証
- assembleDebug（C++ NDK 3アーキテクチャ + Android APK）ビルド成功。
- testDebugUnitTest（全22タスク）全件パス。
