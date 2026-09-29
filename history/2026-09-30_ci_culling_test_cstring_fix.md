# 2026-09-30 CIテストビルド修正（culling_test.cppのcstring追加）

## 概要
- Ubuntu環境（GitHub Actions GCC）で `test/culling_test.cpp` の `std::memcpy` が未定義となる問題を解決するため、`#include <cstring>` を追加。
- `assembleDebug` および `testDebugUnitTest --rerun-tasks` にて全件パスを検証。
