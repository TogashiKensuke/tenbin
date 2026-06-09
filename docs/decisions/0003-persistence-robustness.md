# ADR-0003: データ永続化の堅牢化方針（マイグレーション安全性）

- ステータス: 採用
- 日付: 2026-06-08
- 決定者: 施主（gatowostudio）

## コンテキスト

本アプリは今後のアップデートで **多言語対応・複数通貨対応** を予定している（施主指示 2026-06-08）。
これらは Room（SQLite）のスキーマ変更を伴う。施主の要件は明確で「**それらの更新の際にユーザーデータが消えないこと**」「データ保存方法は今と同じ（Room/SQLite・端末内・外部送信なし）」。

Room でデータ喪失が起きる典型は次の3つ:

1. `fallbackToDestructiveMigration()` 系を付けていると、未対応のスキーマ変更で **DB を黙って作り直す＝全データ消失**。
2. version だけ上げて Migration を書き忘れる（破壊フォールバックが無ければクラッシュで気づけるが、UX は悪い）。
3. マイグレーションが「通る」だけで **データを正しく引き継げていない**（検証が無い）。

監査時点の状態: `AppContainer` は破壊フォールバック未使用（良い）だが、`exportSchema=false` でスキーマが版管理されておらず、マイグレーションの機械検証が存在しなかった。

## 決定（永続化の堅牢化ルール）

以下を本プロジェクトの恒久ルールとする。スキーマに触れる変更では必ず守る。

1. **破壊的フォールバックを使わない。** `fallbackToDestructiveMigration` / `fallbackToDestructiveMigrationOnDowngrade` / `fallbackToDestructiveMigrationFrom` を **付けない**。スキーマ不一致は「黙って消す」より「例外で気づく」を選ぶ。
   - 契約をテストで固定: `MigrationTest.missingMigration_throwsInsteadOfWipingData`（マイグレーション未登録なら例外＝DBは消えない）。
2. **スキーマを版管理する。** `exportSchema=true` ＋ `room.schemaLocation=app/schemas`。各バージョンの JSON（`app/schemas/.../<version>.json`）を **コミット**する。PR でスキーマ差分が見え、マイグレーションテストの基準にもなる。
3. **スキーマ変更はワンセットで行う。** 「version++」「`Migration(n, n+1)` 実装」「`MigrationTest` に**データ保持テスト**追加」を必ず同時に行う。1つでも欠けたら未完成とみなす。
4. **加法的マイグレーションを優先する。** `ADD COLUMN` / 新規 `CREATE TABLE` を基本とする。列の削除・改名・型変更・NOT NULL 化は SQLite ではテーブル再構築が必要で事故りやすい。やむを得ず行う場合は「新テーブル作成 → **データコピー** → 旧 drop → rename」の手順を取り、必ずデータコピーを伴うテストを書く。複雑移行では次も守る:
   - **原子性**: 複数 DDL ＋ データコピーは、途中失敗で部分適用にならないよう `db.beginTransaction()`〜`setTransactionSuccessful()`〜`endTransaction()` で**明示的に包む**（単一 DDL の `MIGRATION_1_2` は Room が各移行をトランザクションで包むため不要）。
   - **FK の再構築順序**: `transactions` は `persons` への外部キーを持つ。`persons` を再構築する場合は、移行中だけ `PRAGMA foreign_keys=OFF`（Room は移行を `foreign_keys=OFF` 下で実行する）を前提に、親→子の順に作り直し、最後に FK 整合を確認する。
   - **API レベル差**: 古い SQLite（min API 24 近辺）は `DROP COLUMN`/`RENAME COLUMN` を未サポート。複雑移行のテストは `@Config(sdk = [24, 34])` で最古 minSdk を含めて回す。
5. **金額は今後も Long の最小単位。浮動小数点は禁止（§5）。** 多通貨化は「列を足すだけ」では**意味が壊れる**点に注意（スキーマ安全性 ≠ 意味整合性）。最低限、次を満たす設計を多通貨 ADR で別途固める:
   - 金額は `(amount: Long, currencyCode, minorUnitExponent)` の三つ組で初めて確定する。`amountYen` という列名は「円(0桁)」前提を内包するため、多通貨化時は **`amountMinor` への正式改名（決定4の安全手順で）も選択肢**として両論を残す（「改名しない」を絶対視しない）。
   - 既存行は「全取引が JPY だった」という MVP 由来の事実を**契約として明記**した上で `currencyCode='JPY'` を埋める。
   - **残高計算（§5）は異種通貨を単純合算しない**。pairwise 天秤を**通貨ごとに分割**する（JPY 天秤と USD 天秤を別管理）方向が「1円単位で正確に」思想に最も忠実。列追加の前にこの方針を決める。
6. **多言語化は保存データの移行リスクではない。** UI 文言はリソース層（`res/values-*`）で扱い、DB には**ロケール由来の値を保存しない**。ユーザー入力（氏名・メモ・種別名）は Unicode TEXT で言語非依存に保持済み。
7. **ダウングレードは未サポート。** `fallbackToDestructiveMigrationOnDowngrade` も付けない（消さないため）。結果として、古い APK へ戻す（version 2→1）と**起動時に例外で落ちる**（データは消えない）。sideload 配布で必要になったら down-migration を書く。

## 実装（2026-06-08 時点）

- `TenbinDatabase`: `exportSchema = true`。`app/build.gradle.kts` に `ksp { arg("room.schemaLocation", "$projectDir/schemas") }`。
- `app/schemas/com.gatowostudio.tenbin.data.TenbinDatabase/2.json` を版管理にコミット（以降のバージョンも自動生成・コミット）。
- `MigrationTest`（Robolectric・unit）:
  - `migrate1To2_preservesData_andAddsNullableCategoryColumns`: 手で作った v1 スキーマ DB に2件投入 → `MIGRATION_1_2` 適用 → 金額・メモが一致し、新列 `categoryEmoji/categoryName` が **TEXT・nullable** で増えることを PRAGMA で確認。
    - **忠実性の担保**: 移行後 Room で開く時点で Room 自身の `validateMigration` がコンパイル済み v2 の TableInfo（affinity/NOT NULL/index/FK）と実スキーマを照合する。手書き v1＋移行が v2 と一致しなければ例外で落ちるため、手書き DDL の乖離は検知される。
  - `missingMigration_throwsAndKeepsDataOnDisk`: マイグレーション未登録で v2 オープン → 例外を確認後、**生 SQLite で開き直して persons/transactions が残存**することまで検証（「消さない契約」を直接担保）。
- `NoDestructiveMigrationTest`: `app/src/main` の Kotlin に `fallbackToDestructiveMigration` が出現したら fail（決定1を機械的に強制）。
- `AppContainer` は従来どおり `addMigrations(MIGRATION_1_2)` のみ（破壊フォールバックなし）を維持。
- **`MigrationTestHelper`／`1.json` を採用しない判断**: `exportSchema` を v2 で導入したため v1 の Room 公式 JSON は存在しない（後追いでは生成不可）。`room-testing` の `MigrationTestHelper` は Robolectric の unit テストでスキーマ asset 探索の取り回しに難があるため、本プロジェクトでは Room の `validateMigration`（開いた時点で機械照合）＋ PRAGMA 検証で同等の機械検証を Robolectric ネイティブに達成する。v2 以降は `app/schemas/<n>.json` が版管理されるため、将来 `MigrationTestHelper` 導入も容易。

## 結果（カバー範囲を正確に）

本 ADR がカバーするのは **「アプリ更新時のスキーマ移行に起因する喪失」のみ**。「構造的に排除」ではなく、機械ガード（テスト3本）＋規律で**この経路の喪失を強く低減**する、が正しい表現。

- カバー済み: ①破壊フォールバックの誤混入（`NoDestructiveMigrationTest` で検出）、②マイグレーション欠落（実行時例外＝消さない／`missingMigration...` で担保）、③移行がスキーマを壊す（Room `validateMigration`＋PRAGMA で検知）、④単一 DDL 移行の原子性（Room がトランザクションで保証）。
- **未カバー（要・別途判断）**:
  - **端末故障・機種変更・アンインストール・ユーザーによるデータ削除** — 実利用で最も起きやすい喪失経路だが本 ADR の対象外。バックアップ手段が無いため、ここは現状「強くない」。→ 施主判断事項（Android Auto Backup の採用可否＝完全オフライン思想とのトレードオフ、移行前 `.bak` ローカル退避、手動エクスポート等）。known-gaps #7。
  - **複雑移行（列削除/改名/再構築）の原子性・API差** — 決定4で規約化したが未発生。入れる時にテストで担保する。
  - **ダウングレード** — 未サポート（決定7。起動不能になるが消えはしない）。
- コスト: バージョンごとにデータ保持テスト1本＋スキーマ JSON 1枚。`app/schemas/` の差分レビューが要る。

## 関連

- ADR-0001（Room 採用・手動DI）、spec.md §9、`MigrationTest`、`docs/decisions/0002-known-gaps.md` #7（バックアップ）。
