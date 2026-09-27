# 修正履歴: Phase 1 - XmpPresetParser のモジュール化・無変更抽出

- **日付**: 2026-09-27
- **コミット対象**:
  - `app/src/main/java/com/lightrumor/BuiltInPresets.kt` (新規)
  - `app/src/main/java/com/lightrumor/XmpPresetBlender.kt` (新規)
  - `app/src/main/java/com/lightrumor/XmpPresetParser.kt` (委譲化・スリム化: 638行 → 361行)
  - `app/src/test/java/com/lightrumor/BuiltInPresetsAndBlenderTest.kt` (新規テスト)

---

## 1. 目的と変更概要
逆算思考リファクタリング計画の「Phase 1」として、プリセット管理および写真学的ブレンド処理を担う `XmpPresetParser.kt` から、関心の分離に基づき2つのモジュールを無変更抽出しました。

1. **`BuiltInPresets.kt`**:
   - `XmpPresetParser.kt` 内に静的に埋め込まれていた 12 種類のプロフェッショナルプリセット（Velvia 50, Alpine Mist, Golden Coast, Portra 400, Pro Neg Hi, Classic Chrome, Kodachrome 64, Tri-X 400, Ilford HP5 Plus, Acros 100, Cine Teal Orange, Tokyo Neon）を無変更抽出。
   - `object BuiltInPresets` として `val list: List<XmpPreset>` および `fun getBuiltinPresets(): List<XmpPreset>` を提供。
2. **`XmpPresetBlender.kt`**:
   - 写真学的 Amount スライダー（0〜200%）ブレンドロジック（露出オフセット相対加算、5500K基準相対色温度シフト、階調クランプ、30%モノクロ遷移など）を無変更抽出。
3. **`XmpPresetParser.kt` の完全後方互換委譲**:
   - `XmpPresetParser.applyPresetWithAmount` は `XmpPresetBlender.applyPresetWithAmount` に委譲。
   - `XmpPresetParser.getBuiltinPresets()` は `BuiltInPresets.getBuiltinPresets()` に委譲。
   - XML パース（`parseXmpString`）、シリアライズ（`serializeToXmp`）、カテゴリ一覧（`CATEGORIES`）のシグネチャと実装は一切変更せず維持。

---

## 2. 検証結果
- **単体テスト**:
  - `./gradlew testDebugUnitTest --rerun-tasks`: 全22タスク成功（BUILD SUCCESSFUL）。
  - `XmpPresetParserTest`: 既存の入出力・XMLパーステストすべてパス。
  - `BuiltInPresetsAndBlenderTest`: 新設テスト（プリセットID完全一致、ブレンド前後のパラメータ数値の完全等価性検証）すべてパス。
- **フルビルド**:
  - `./gradlew assembleDebug`: CMake/JNI連携、DEXビルド、APK生成すべて成功（BUILD SUCCESSFUL）。
- **コード削減**:
  - `XmpPresetParser.kt`: 638行 → 361行（約43%削減）
