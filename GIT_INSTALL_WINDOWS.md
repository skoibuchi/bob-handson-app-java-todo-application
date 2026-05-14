# Windows Git インストールガイド

このガイドでは、Windows環境へのGitのインストール手順を説明します。

## 目次
1. [インストーラーのダウンロード](#1-インストーラーのダウンロード)
2. [インストーラーの実行](#2-インストーラーの実行)
3. [インストール設定](#3-インストール設定)
4. [インストールの確認](#4-インストールの確認)
5. [初期設定](#5-初期設定)
6. [Git Bashの使用](#6-git-bashの使用)
7. [トラブルシューティング](#7-トラブルシューティング)

---

## 1. インストーラーのダウンロード

公式サイトからGitをダウンロードします。

- **公式サイト**: https://git-scm.com/download/win
- アクセスすると自動的に最新版のダウンロードが開始されます
- または「Click here to download manually」をクリックして手動でダウンロード

---

## 2. インストーラーの実行

1. ダウンロードした `Git-x.xx.x-64-bit.exe` を実行
2. 「このアプリがデバイスに変更を加えることを許可しますか?」→ **はい** をクリック

---

## 3. インストール設定

以下の画面が順番に表示されます。基本的には **デフォルト設定のまま「Next」** で問題ありません。

### 主要な設定項目

#### 3.1 Select Components (コンポーネント選択)
- デフォルトのままでOK
- 「Windows Explorer integration」にチェックが入っていることを確認

#### 3.2 Choosing the default editor (デフォルトエディタ)
- **推奨**: 「Use Visual Studio Code as Git's default editor」を選択
- または使い慣れたエディタを選択

#### 3.3 Adjusting your PATH environment (PATH環境変数)
- **重要**: 「Git from the command line and also from 3rd-party software」を選択 (推奨)
- これによりコマンドプロンプトやPowerShellからGitが使えます

#### 3.4 Choosing HTTPS transport backend
- 「Use the OpenSSL library」を選択 (デフォルト)

#### 3.5 Configuring the line ending conversions (改行コード)
- **推奨**: 「Checkout Windows-style, commit Unix-style line endings」を選択
- Windowsでの開発に最適な設定です

#### 3.6 Configuring the terminal emulator
- 「Use MinTTY」を選択 (デフォルト)

#### 3.7 その他の設定
- すべてデフォルトのまま「Next」で進む

#### 3.8 インストール実行
- 最後に **「Install」** をクリック
- インストールが完了するまで待ちます

---

## 4. インストールの確認

インストール完了後、以下の方法で確認します。

### コマンドプロンプトまたはPowerShellで確認

1. コマンドプロンプトまたはPowerShellを開く
2. 以下のコマンドを実行:

```bash
git --version
```

### 期待される出力

正常にインストールされていれば、バージョン情報が表示されます:

```
git version 2.xx.x.windows.x
```

---

## 5. 初期設定

Gitを使用する前に、ユーザー情報を設定する必要があります。

### ユーザー名とメールアドレスの設定

```bash
git config --global user.name "あなたの名前"
git config --global user.email "your.email@example.com"
```

### 設定の確認

```bash
git config --global --list
```

### 出力例

```
user.name=あなたの名前
user.email=your.email@example.com
```

---

## 6. Git Bashの使用

インストール後、以下の方法でGitを使用できます:

### 使用可能な環境

- **Git Bash**: スタートメニューから「Git Bash」を起動
  - Unix/Linuxライクなコマンドが使用可能
  - 推奨される使用方法
  
- **コマンドプロンプト**: 通常のコマンドプロンプトでも使用可能
  - Windowsの標準コマンドと併用可能
  
- **PowerShell**: PowerShellでも使用可能
  - PowerShellのコマンドレットと併用可能
  
- **VSCode**: 統合ターミナルで使用可能
  - エディタ内で直接Git操作が可能

---

## 7. トラブルシューティング

### 問題1: `git`コマンドが認識されない

#### 解決方法

1. **コマンドプロンプト/PowerShellを再起動**
   - 環境変数の変更を反映させるため

2. **PATH環境変数を確認**
   - 「システムのプロパティ」→「環境変数」を開く
   - システム環境変数の `Path` を確認
   - `C:\Program Files\Git\cmd` が含まれているか確認
   - 含まれていない場合は手動で追加

3. **Gitを再インストール**
   - 上記で解決しない場合、Gitをアンインストールして再インストール

### 問題2: 日本語ファイル名が文字化けする

#### 解決方法

以下のコマンドを実行:

```bash
git config --global core.quotepath false
```

### 問題3: 改行コードの警告が表示される

#### 解決方法

以下のコマンドで改行コードの自動変換を設定:

```bash
# Windows環境での推奨設定
git config --global core.autocrlf true
```

---

## まとめ

これでWindowsへのGitインストールは完了です！

### 次のステップ

1. GitHubやGitLabなどのリモートリポジトリサービスにアカウントを作成
2. SSH鍵の設定（推奨）
3. 実際のプロジェクトでGitを使用開始

### 参考リンク

- [Git公式ドキュメント](https://git-scm.com/doc)
- [Pro Git Book（日本語版）](https://git-scm.com/book/ja/v2)
- [GitHub Docs](https://docs.github.com/ja)

---

**作成日**: 2026-05-14  
**対象OS**: Windows 10/11