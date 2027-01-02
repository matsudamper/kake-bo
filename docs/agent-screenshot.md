# スクリーンショット

## 共通ルール

### UI 変更時
以下の手順は、UI を変更する作業セッション内でのみ適用する。

- `@Preview` を追加/更新し、Android CLI の `android preview` で変更に関係する Preview を撮影する
- 撮影した画像を開いて、崩れや描画の失敗がないか確認する
- 撮影結果はセッションのチャットに貼る
- 撮影できないときは、できなかった理由をチャットで伝える

## リポジトリ固有ルール

### 撮影
KMP ライブラリの Preview は依存元の Android アプリモジュール `:frontend:android:app` を指定して撮影する。

```shell
android preview list :frontend:android:app --all
android preview render :frontend:android:app --fqn=<list で得た完全修飾名>
```

- `--fqn` は必須。複数撮るときは繰り返し指定する
- 画像は一時ディレクトリに出力され、パスが標準出力に出る
- ダイアログだけの Preview は、そのままだとエラーにならず 1x1px の画像になる。Preview 関数で `Modifier.fillMaxSize()` の `Box` に入れる

### 撮影した画像をどうするか
- README から参照されている `README/` の画像は、表示内容が変わったら撮り直した画像で上書きしてコミットする
- それ以外の画像はコミットしない
- README 用の更新手順は `.claude/skills/update-screenshots/SKILL.md` も参照する
