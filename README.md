# お金の天秤 (Okane no Tenbin / tenbin)

2人の間の「奢った／奢られた／立て替えた」といった金銭のやり取りを **天秤** として記録・可視化する Android ネイティブアプリ。完全オフライン（サーバ・アカウント・同期なし）。

## コンセプト

一般的な割り勘アプリが「最終的に精算して残高をゼロにする」のをゴールにするのに対し、本アプリは **精算を目的としない**。「この前奢ってもらった」という貸し借りの記憶を残し、関係の収支をゆるく見える化することそのものに価値を置く。**残高がゼロにならないのが普通の状態**。お硬い債務管理アプリではなく、奢り・奢られをカジュアルに「記憶」するためのもの。

## 主な機能（MVP）

- 相手（Person）の登録・編集・アーカイブ（論理削除）・解除
- 取引（Transaction）の記録・編集・削除（金額・払った側・日付・メモ）
- 残高の計算と表示（貸し／借り／トントン）— 1円単位の正確性（Long 整数演算）
- 天秤ビジュアルによる残高の可視化（対数カーブで傾き、±15° 頭打ち）
- Room によるローカル永続化
- 広告枠のプレースホルダ余白（AdMob SDK は未統合）

詳細仕様は [`docs/spec.md`](docs/spec.md) を正典とする。

## 技術スタック

| 項目 | 採用 |
|---|---|
| 言語 / UI | Kotlin / Jetpack Compose (Material 3) |
| アーキテクチャ | MVVM（UI → ViewModel → Repository → DAO）+ StateFlow |
| 永続化 | Room (SQLite) |
| ナビゲーション | Navigation Compose |
| DI | 手動DI（Hilt 不使用） |
| ビルド | Gradle Kotlin DSL + Version Catalog / JDK 17 / ktlint |
| compileSdk / targetSdk / minSdk | 36 / 36 / 24 |
| applicationId | `com.gatowostudio.tenbin` |

## ビルド / テスト

初回は Android Studio で開いて Gradle Sync するのが確実（SDK パスは `local.properties`、未コミット）。

```bash
# デバッグビルド（出力: app/build/outputs/apk/debug/app-debug.apk）
./gradlew assembleDebug

# ユニットテスト（64 テスト: 残高/傾き・集計・マイグレーション・ViewModel・整形/日付・Compose UI）
./gradlew :app:testDebugUnitTest

# Lint / 整形
./gradlew ktlintCheck
./gradlew ktlintFormat

# 実機/エミュへインストール
./gradlew installDebug
```

> bash から叩く場合は `export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"` を先に設定。

## プロジェクト構成

```
app/src/main/java/com/gatowostudio/tenbin/
├─ data/          Room エンティティ・DAO・Database・Converter
├─ domain/        残高ロジック（純粋関数。符号→BalanceState、傾き）
├─ repository/    データ窓口
├─ di/            手動DI（AppContainer）
├─ ui/            画面（home / detail / transaction / person / archived）・天秤 Canvas・テーマ
└─ util/          整形・日付ユーティリティ
docs/             仕様・用語集・設計判断(ADR)・開発手順
```

## スコープ外（将来 / 意図的に含めない）

返済・精算機能（設計思想に反する）／3人以上の按分／JSON エクスポート・インポート／クラウド同期・アカウント／AdMob SDK 本統合・Play 公開／通貨切替。

## 同梱フォント

UI フォントに **Zen Maru Gothic**（丸ゴシック）を同梱（`app/src/main/res/font/`）。SIL Open Font License 1.1。
ライセンス全文は [`docs/licenses/ZenMaruGothic-OFL.txt`](docs/licenses/ZenMaruGothic-OFL.txt)。© The Zen Maru Gothic Project Authors。

## ライセンス / ステータス

個人開発・個人利用が主目的。MVP は実装・ビルド・テスト検証済み（実機での手動チェックは別途）。
