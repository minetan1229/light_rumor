# 修正履歴: Phase 2 PhotoGeometry & MaskUiDomain 基盤抽出

- **実施日時**: 2026-09-27
- **担当サブエージェント**: ndroid-ui (Android UI Engineer)
- **コミットハッシュ**: 997a5de
- **目的**:
  Phase 3（MaskLayerManager.kt 分割）および Phase 4（BeforeAfterOverlay.kt 分割）で共通利用される幾何計算・マスクUI状態・ジェスチャー判定を先行して純粋ドメイン層として切り出し、手戻り・競合ゼロの基盤を確立する。

---

## 変更内容詳細

### 1. pp/src/main/java/com/lightrumor/ui/PhotoGeometry.kt (新規作成)
写真表示とビューポート幾何計算の純粋関数およびShapeの集約。
- calculateFittedRect(containerW, containerH, imgW, imgH): Rect: アスペクト比維持でコンテナに内接する矩形を計算
- clampOffset(offset, scale, containerW, containerH): Offset: ズームに応じたパンオフセットの安全な制限
- screenToNormalizedPhoto(pos, totalW, totalH, fitted, zoomScale, panOffset): Offset: スクリーン座標 (px) から正規化写真座標 (0..1) への変換
- 
ormalizedPhotoToScreen(norm, totalW, totalH, fitted, zoomScale, panOffset): Offset: 正規化写真座標からスクリーン座標への可逆逆変換
- FractionalRectShape: 比率矩形クリッピング用 Shape（equals比較最適化）
- CropNormalizedShape: 正規化クロップクリッピング用 Shape（equals比較最適化）

### 2. pp/src/main/java/com/lightrumor/ui/MaskUiDomain.kt (新規作成)
マスク操作とUI表現のドメイン型・判定ロジックの集約。
- num class MaskOverlayColor(val label: String, val color: Color): ルビ色等のオーバーレイ色定義
- num class MaskDisplayMode(val label: String): 適用部/欠けた部/両方色分け表示モード
- num class MaskDragTarget: 操作ターゲットの列挙型 (NONE, CENTER_OR_START, RADIUS_OR_END)
- un hitTestRadialMask(...): ラジアルマスクの中心/エッジ判定（zoomScale考慮）
- un hitTestLinearMask(...): リニアグラデーションマスクの始点/終点判定
- un interpolateBrushStrokePoints(...): ブラシストローク補間（ステップ分割による滑らかな線生成）

### 3. pp/src/main/java/com/lightrumor/ui/BeforeAfterOverlay.kt (リファクタリング)
- 冗長に内包されていた Enum, Shape, 幾何計算の定義を削除し、PhotoGeometry / MaskUiDomain の参照へ移行。
- ジェスチャ処理内の座標変換・ヒットテスト・ブラシ補間ロジックを新モジュールの純粋関数へ委譲。
- **行数**: 1,298行 → 1,210行（88行削減、重複ロジックの完全排除）

### 4. 新規テスト整備
- pp/src/test/java/com/lightrumor/PhotoGeometryTest.kt: 6テスト（フィッティング・クランプ・座標双方向往復変換）
- pp/src/test/java/com/lightrumor/MaskUiDomainTest.kt: 7テスト（ヒットテスト許容値・ブラシ補間ステップ）

---

## 検証結果
- **単体テスト**: ./gradlew testDebugUnitTest --rerun-tasks → 全件PASS（エラー 0件）
- **ビルド完全性**: ./gradlew assembleDebug → BUILD SUCCESSFUL
