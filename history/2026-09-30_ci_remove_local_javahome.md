# 2026-09-30 CI修正（gradle.propertiesのWindows固有java.home削除）

## 概要
- gradle.properties から OS固有の `org.gradle.java.home` を削除（ユーザー固有の ~/.gradle/gradle.properties に退避済み）。
- GitHub Actions（Ubuntu）環境での JDK 21 実行およびローカル環境双方の正常動作を確認。
