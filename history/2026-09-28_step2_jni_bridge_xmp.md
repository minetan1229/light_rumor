# 修正履歴: JNI Bridge & XMP 連携機能実装 (Step 2)

- **実施日時**: 2026-09-28
- **担当専門領域**: `android-bridge`
- **コミットハッシュ**: `d5572d4`

---

## 修正内容詳細

### 1. `src/JniBridge.cpp`
- 9種類のマスク（Linear, Radial, Polygon, Brush, Luma, Color, Depth, SobelEdge）の完全なシリアライズ・デシリアライズ対応。
- 可変長 float 配列のアンパック対応（ブラシストローク配列やポリゴン頂点配列の動的サイズ受け渡し）。
- 旧バージョン互換の 16 float フォールバックの安全な維持。

### 2. `app/src/main/java/com/lightrumor/LightRumorNativeEngine.kt`
- マスクレイヤー配列のシリアライズ処理を実装し、C++ ネイティブエンジンへの安全なデータ引き渡しを実現。

### 3. `app/src/main/java/com/lightrumor/XmpPresetBlender.kt` & `XmpSidecarManager.kt`
- マスクレイヤーの XMP サイドカー出力およびプリセットブレンド対応。

---

## 検証結果
- **単体テスト**: `./gradlew testDebugUnitTest --rerun-tasks` → 全件PASS (BUILD SUCCESSFUL)
- **ビルド完全性**: `./gradlew assembleDebug` → BUILD SUCCESSFUL (41タスク完了)
