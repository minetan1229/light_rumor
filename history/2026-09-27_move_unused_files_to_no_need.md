# 修正履歴: 不要ファイルの `no_need/` ディレクトリへの移動

- **日時**: 2026-09-27
- **作業内容**: 不要ファイルおよび過去のフェーズドキュメント・生成物を `no_need/` ディレクトリへ移動・整理。

---

## 1. 事前調査（サブエージェントによる全体・個別依存関係の把握）
リサーチサブエージェント（`Unused File & Dependency Auditor`）により、以下の依存関係を事前に精査：
- `CMakeLists.txt`, `README.md`, `app/build.gradle.kts`, `src/`, `test/` からの静的・動的参照を調査。
- `test_output_*` はテスト実行時の出力先ターゲット（成果物）であり、テストの入力アセットではないことを確認。
- `phase*.md` および `phase1_complete.patch` はコードやビルドから直接参照されておらず、移動してもビルド・テストに一切影響しないことを確認。

---

## 2. 移動したファイル一覧

| 移動元 (ルート) | 移動先 (`no_need/`) | 種別 |
| :--- | :--- | :--- |
| `phase1.md` 〜 `phase6.md` | `no_need/phase1.md` 〜 `phase6.md` | 過去フェーズの仕様・開発メモ |
| `phase1_complete.patch` | `no_need/phase1_complete.patch` | 過去のPhase 1パッチファイル |
| `test_output_master16.tif` | `no_need/test_output_master16.tif` | テスト生成画像 (TIFF 16-bit, 23MB) |
| `test_output_45mp.jpg` | `no_need/test_output_45mp.jpg` | テスト生成画像 (45MP JPEG, 12.5MB) |
| `test_output_master.jpg` | `no_need/test_output_master.jpg` | テスト生成画像 (JPEG, 3.58MB) |
| `test_output_monochrome.jpg` | `no_need/test_output_monochrome.jpg` | テスト生成画像 (モノクロJPEG) |
| `test_output_geom_params.jpg` | `no_need/test_output_geom_params.jpg` | テスト生成画像 (幾何変換JPEG) |

---

## 3. 検証結果
- ルートディレクトリから不要な中間生成物・メモファイルが整理され、プロジェクト構成が明確化。
- Gradle単体テストおよびAPKビルドに影響がないことを確認。
