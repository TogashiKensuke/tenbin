# ローカル開発手順

> Android プロジェクト未生成の段階のメモ。プロジェクト生成後、実際のコマンドに合わせて更新すること。

## 前提環境

- **Android Studio**（最新安定版）
- **JDK 17**
- Android SDK: compileSdk/targetSdk **36**（Android 16）、minSdk **24**
- 実機（USBデバッグ有効）または AVD エミュレータ
- 開発機: Windows 11

## プロジェクト生成（まだの場合）

Android Studio の **Empty Activity (Compose)** テンプレートで生成する。
- Language: Kotlin
- Build configuration language: **Kotlin DSL (`build.gradle.kts`)** + **Version Catalog (`libs.versions.toml`)**
- Package name / applicationId: **`com.gatowostudio.tenbin`**
- Minimum SDK: API 24

## 主要 Gradle コマンド（生成後に有効化）

```bash
# デバッグビルド
./gradlew assembleDebug

# ユニットテスト（残高計算ロジックはここで担保）
./gradlew test

# 実機/エミュレータへインストール
./gradlew installDebug

# Lint（ktlint 導入後）
./gradlew ktlintCheck
./gradlew ktlintFormat
```

> Windows のシェルでは `./gradlew` の代わりに `.\gradlew.bat` を使う場合がある。

## 依存ライブラリ（予定）

- Jetpack Compose（BOM 経由）+ Material 3
- Room（runtime / ktx / compiler）— KSP でアノテーション処理
- Navigation Compose
- Lifecycle ViewModel Compose（`collectAsStateWithLifecycle` 用）
- ktlint（Gradle プラグイン）
- ~~Google Mobile Ads SDK~~ … **MVP 対象外**（公開判断時に追加。それまでは余白プレースホルダのみ）

## 手動DIの構成（レビュー反映）

手動DI なので「アプリ全体のオブジェクトグラフをどこが保持するか」を最初に決める:

- `TenbinApplication : Application` を作り、`AndroidManifest` の `application` に登録
- そこに `AppContainer` を1つ保持し、**Room Database / DAO / Repository をシングルトンとして生成**する
- 各画面の ViewModel は `ViewModelProvider.Factory` 経由で `AppContainer` から Repository を受け取る
- **MVP では AdMob SDK を統合しないため `MobileAds.initialize()` は呼ばない**（INTERNET 権限も付けない＝完全オフライン）。SDK 統合は公開判断時に `TenbinApplication.onCreate` 等で行う → `docs/spec.md` §8

## テストの優先順位

1. **残高計算（spec.md §5）のユニットテストを最優先**で書く。SELF/OTHER 混在、ゼロ、大きな金額、空取引などのケースを Long 整数で検証
2. Repository / DAO のテスト（Room in-memory DB）
3. （任意）Compose UI Test

## 注意

- MVP は完全オフライン。INTERNET 権限・AdMob SDK は付けない（統合は公開判断時。`docs/spec.md` §8）
- 金額は Long（円）整数のみ。浮動小数点を使わない（天秤の描画角度計算は Float 可。§7）
- Person は物理削除せず論理削除（`isArchived`）。取引の編集・削除は MVP で実装する
