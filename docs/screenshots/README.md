# スクリーンショット置き場

ルート [`README.md`](../../README.md) の「スクリーンショット」節で参照する画像を置きます。

推奨ファイル名（README のコメント内で参照済み）:

| ファイル | 画面 |
|---|---|
| `home.png` | ホーム（貸し借りダッシュボード） |
| `detail.png` | 残高詳細（天秤ビジュアル） |
| `add_transaction.png` | 取引の追加 |

## 撮り方（エミュレータ / 実機）

- Android Studio の **Running Devices** ツールウィンドウのカメラアイコン、または
- コマンド: `adb exec-out screencap -p > home.png`

画像をここに置いたら、ルート README のコメントアウト（`<!-- ... -->`）を外して表を有効化してください。
