# リリースの作り方（管理者向け）

APK は GitHub Actions のワークフロー「Android APK (Japanese)」（`.github/workflows/android-ja.yml`）がビルドします。

| きっかけ | 何が起きるか |
| --- | --- |
| `main` への push、プルリクエスト | APK をビルドし、実行結果の「Artifacts」に置く（動作確認用） |
| 手動実行で「release」にチェック | APK をビルドし、`v<バージョン>`（例: `v2.6-ja.1`）のタグを付けて Releases に公開 |
| `v2.6-ja.1` のようなタグを push | 同上 |

ビルドには 30〜60 分ほどかかります。

## 最初に一度だけやること

### 1. Actions を有効にする

フォークでは Actions が最初は止まっています。リポジトリの **Actions** タブを開き、「I understand my workflows, go ahead and enable them」を押してください。

### 2. 署名鍵を登録する

毎回同じ鍵で署名しないと、アップデートのたびにアンインストールが必要になります（ダウンロード済みのモデルも消えます）。
**Settings → Secrets and variables → Actions → New repository secret** で、次の 4 つを登録してください。

| 名前 | 中身 |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | 鍵ファイル（`.jks`）を base64 にした文字列 |
| `ANDROID_KEYSTORE_PASSWORD` | 鍵ファイルのパスワード |
| `ANDROID_KEY_ALIAS` | 鍵の名前（エイリアス） |
| `ANDROID_KEY_PASSWORD` | 鍵のパスワード |

パスワードにはバックスラッシュ（`\`）を使わないでください（設定ファイルの書式の都合で壊れます）。

鍵ファイルは、Java の入ったパソコンで次のように作れます。

```bash
keytool -genkeypair -v -keystore minicpmv-ja.jks -alias minicpmv-ja \
  -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=MiniCPM-V-ja"
base64 -w0 minicpmv-ja.jks > minicpmv-ja.jks.base64   # macOS は base64 -i minicpmv-ja.jks
```

> [!IMPORTANT]
> 鍵の名前の欄（上の `-dname`）は、配布する APK に埋め込まれ、誰でも読めます。本名・住所・メールアドレスなどは入れないでください。

> [!WARNING]
> 鍵ファイルとパスワードは、リポジトリには絶対に入れず、別の安全な場所に控えを残してください。
> 失くすと同じ署名で二度とアップデートを出せず、利用者全員がアンインストールして入れ直すことになります。

登録しないままでもビルドはできますが、その場合は使い捨ての鍵で署名された「テスト用」の APK になり、リリースは失敗します。
プルリクエストのビルドには、安全のため鍵は渡さず、いつもテスト用の鍵で署名します。

## リリースを出す

1. `MiniCPM-V-demo-Android/app/build.gradle.kts` の `jaRevision` を調整します。同じバージョン番号では公開できないためです。
   - 公式のバージョン（`versionName`）が前回のリリースと同じなら、`jaRevision` を 1 増やす。
   - 公式のバージョンが上がっていたら、`jaRevision` を 1 に戻す。
2. **Actions → Android APK (Japanese) → Run workflow** を開き、「release」にチェックを入れて実行します。
3. 完了すると Releases に `MiniCPM-V-ja-v<バージョン>.apk` が公開されます。

## 公式の更新を取り込む

GitHub のリポジトリ画面にある **Sync fork** で、公式の `main` の更新を取り込めます。
衝突（conflict）が出た場合は、手元で `git merge upstream/main` して解決してください。日本語版で変えたファイルは次のとおりです。

- `MiniCPM-V-demo-Android/app/src/main/res/values-ja/strings.xml`（日本語訳。公式で文言が増えたら、ここにも訳を足す）
- `MiniCPM-V-demo-Android/app/src/main/java/com/example/minicpm_v_demo/LocaleManager.kt` ほか、言語切り替えまわり
- `MiniCPM-V-demo-Android/app/build.gradle.kts` の末尾（アプリ ID とバージョンの上書き）
- `README.md` の冒頭、このファイル、`.github/workflows/android-ja.yml`

公式で増えた文言の訳漏れは、次のコマンドで確認できます。

```bash
cd MiniCPM-V-demo-Android/app/src/main/res
diff <(grep -o 'name="[^"]*"' values/strings.xml | sort) \
     <(grep -o 'name="[^"]*"' values-ja/strings.xml | sort)
```

（`app_title`・`app_title_text`・`ocr_title` はどの言語でも同じ表記なので、訳さなくてかまいません。）
