# Git使用方法ガイド - IBM Bob (VSCode)での実践

このガイドでは、IBM Bob (VSCode)を使用してGitの基本操作を実践的に学びます。

## 目次
1. [事前準備](#事前準備)
2. [リポジトリのクローン](#1-リポジトリのクローン)
3. [新規ファイルの追加とコミット](#2-新規ファイルの追加とコミット)
4. [GitHubからファイルを取得](#3-githubからファイルを取得)
5. [ファイルの変更とプッシュ](#4-ファイルの変更とプッシュ)
6. [よく使うGitコマンド一覧](#よく使うgitコマンド一覧)
7. [コラボレーター管理](#コラボレーター管理)
8. [トラブルシューティング](#トラブルシューティング)
9. [Git作業フロー図](#git作業フロー図)

---

## Git作業フロー図

### 基本的なGitワークフロー

```mermaid
graph TB
    Start([開始]) --> Clone[リポジトリをクローン<br/>git clone URL]
    Clone --> Pull[最新状態を取得<br/>git pull]
    Pull --> Edit[ファイルを編集]
    Edit --> Status[変更を確認<br/>git status]
    Status --> Add[ステージングに追加<br/>git add .]
    Add --> Commit[コミット<br/>git commit -m 'メッセージ']
    Commit --> Push[リモートにプッシュ<br/>git push origin main]
    Push --> Check{他の作業は?}
    Check -->|はい| Pull
    Check -->|いいえ| End([完了])
    
    style Start fill:#e1f5e1
    style End fill:#e1f5e1
    style Clone fill:#fff4e1
    style Pull fill:#e1f0ff
    style Edit fill:#ffe1f0
    style Add fill:#f0e1ff
    style Commit fill:#fff0e1
    style Push fill:#e1ffe1
```

### ブランチを使った開発フロー

```mermaid
graph TB
    Start([開始]) --> CheckoutMain[mainブランチに移動<br/>git checkout main]
    CheckoutMain --> PullMain[最新状態を取得<br/>git pull origin main]
    PullMain --> CreateBranch[新しいブランチを作成<br/>git checkout -b feature/xxx]
    CreateBranch --> Develop[開発作業]
    Develop --> AddCommit[変更をコミット<br/>git add .<br/>git commit -m 'メッセージ']
    AddCommit --> MoreWork{追加作業は?}
    MoreWork -->|はい| Develop
    MoreWork -->|いいえ| PushBranch[ブランチをプッシュ<br/>git push origin feature/xxx]
    PushBranch --> CreatePR[プルリクエストを作成]
    CreatePR --> Review[コードレビュー]
    Review --> Approved{承認された?}
    Approved -->|いいえ| FixCode[修正作業]
    FixCode --> AddCommit
    Approved -->|はい| Merge[mainにマージ]
    Merge --> DeleteBranch[ブランチを削除<br/>git branch -d feature/xxx]
    DeleteBranch --> End([完了])
    
    style Start fill:#e1f5e1
    style End fill:#e1f5e1
    style CreateBranch fill:#fff4e1
    style Develop fill:#ffe1f0
    style CreatePR fill:#e1f0ff
    style Review fill:#f0e1ff
    style Merge fill:#e1ffe1
```

### チーム開発でのブランチ戦略フロー

```mermaid
graph TB
    Main[main<br/>本番環境]
    Develop[develop<br/>開発統合]
    Feature1[feature/機能A]
    Feature2[feature/機能B]
    Bugfix[bugfix/バグ修正]
    Hotfix[hotfix/緊急修正]
    Release[release/v1.0]
    
    Main -->|分岐| Hotfix
    Hotfix -->|マージ| Main
    Hotfix -->|マージ| Develop
    
    Main -->|分岐| Release
    Release -->|マージ| Main
    Release -->|マージ| Develop
    
    Develop -->|分岐| Feature1
    Develop -->|分岐| Feature2
    Develop -->|分岐| Bugfix
    Develop -->|分岐| Release
    
    Feature1 -->|マージ| Develop
    Feature2 -->|マージ| Develop
    Bugfix -->|マージ| Develop
    
    style Main fill:#ff6b6b
    style Develop fill:#4ecdc4
    style Feature1 fill:#95e1d3
    style Feature2 fill:#95e1d3
    style Bugfix fill:#ffe66d
    style Hotfix fill:#ff6b9d
    style Release fill:#c7ceea
```

### コンフリクト解決フロー

```mermaid
graph TB
    Start([プル/マージ実行]) --> Conflict{コンフリクト<br/>発生?}
    Conflict -->|なし| Success([完了])
    Conflict -->|あり| CheckStatus[git statusで確認]
    CheckStatus --> OpenFile[コンフリクトファイルを開く]
    OpenFile --> FindMarkers[マーカーを探す<br/><<<<<<< HEAD<br/>=======<br/>>>>>>>> branch]
    FindMarkers --> Resolve[手動で修正]
    Resolve --> Test[動作確認]
    Test --> TestOK{テストOK?}
    TestOK -->|いいえ| Resolve
    TestOK -->|はい| AddFile[git add ファイル名]
    AddFile --> CommitMerge[git commit<br/>コンフリクト解決をコミット]
    CommitMerge --> Push[git push]
    Push --> End([完了])
    
    style Start fill:#e1f5e1
    style Success fill:#e1ffe1
    style End fill:#e1ffe1
    style Conflict fill:#ffe1e1
    style Resolve fill:#fff4e1
    style Test fill:#e1f0ff
```

### 日常的な作業サイクル

```mermaid
graph LR
    A[朝: 最新を取得<br/>git pull] --> B[作業開始<br/>コード編集]
    B --> C[こまめにコミット<br/>git commit]
    C --> D{区切りの<br/>良いところ?}
    D -->|いいえ| B
    D -->|はい| E[プッシュ<br/>git push]
    E --> F{作業終了?}
    F -->|いいえ| B
    F -->|はい| G[終了]
    
    style A fill:#e1f0ff
    style B fill:#ffe1f0
    style C fill:#fff0e1
    style E fill:#e1ffe1
    style G fill:#e1f5e1
```

---

## 事前準備

### 必要なもの
- Gitのインストール
- GitHubアカウント
- IBM Bob (VSCode)

### Gitの初期設定
初めてGitを使用する場合、ユーザー情報を設定します。

```bash
# ユーザー名の設定
git config --global user.name "あなたの名前"

# メールアドレスの設定
git config --global user.email "your.email@example.com"

# 設定の確認
git config --list
```

---

## 1. リポジトリのクローン

### 手順1: GitHubリポジトリのURLを取得
1. GitHubでリポジトリのページを開く
2. 緑色の「Code」ボタンをクリック
3. HTTPSのURLをコピー（例: `https://github.com/username/repository-name.git`）

### 手順2: IBM Bobでリポジトリをクローン

#### 方法A: VSCodeのターミナルを使用
1. IBM Bob (VSCode)を開く
2. メニューから「ターミナル」→「新しいターミナル」を選択
3. クローンしたいディレクトリに移動
4. 以下のコマンドを実行

```bash
# 作業ディレクトリに移動（例）
cd ~/Documents/development

# リポジトリをクローン
git clone https://github.com/username/repository-name.git

# クローンしたディレクトリに移動
cd repository-name
```

#### 方法B: VSCodeのGit機能を使用
1. `Cmd + Shift + P` (Mac) または `Ctrl + Shift + P` (Windows)でコマンドパレットを開く
2. 「Git: Clone」と入力して選択
3. リポジトリのURLを貼り付け
4. クローン先のディレクトリを選択

### 確認
```bash
# 現在のブランチとリモートリポジトリを確認
git status
git remote -v
```

---

## 2. 新規ファイルの追加とコミット

### 手順1: 新規ファイルを作成

#### IBM Bobを使用してファイルを作成
1. VSCodeのエクスプローラーで右クリック
2. 「新しいファイル」を選択
3. ファイル名を入力（例: `sample.txt`）
4. ファイルに内容を記述

または、ターミナルで作成:
```bash
# 新規ファイルを作成
echo "これはサンプルファイルです" > sample.txt

# ファイルの確認
cat sample.txt
```

### 手順2: ファイルをステージングエリアに追加

```bash
# 特定のファイルを追加
git add sample.txt

# または、すべての変更を追加
git add .

# ステージングされたファイルを確認
git status
```

### 手順3: コミット

```bash
# コミットメッセージを付けてコミット
git commit -m "サンプルファイルを追加"

# コミット履歴を確認
git log --oneline
```

### 手順4: GitHubにプッシュ

```bash
# リモートリポジトリにプッシュ
git push origin main

# または、ブランチ名が master の場合
git push origin master
```

**注意**: 初回プッシュ時にGitHubの認証が求められる場合があります。

---

## 3. GitHubからファイルを取得

### 最新の変更を取得（プル）

```bash
# リモートリポジトリの最新状態を取得
git fetch origin

# 現在のブランチに最新の変更をマージ
git pull origin main

# または、一度に実行
git pull
```

### 特定のブランチから取得

```bash
# 特定のブランチをチェックアウト
git checkout -b feature-branch origin/feature-branch

# または、既存のブランチに切り替え
git checkout feature-branch
git pull origin feature-branch
```

### 変更内容の確認

```bash
# 最新のコミット履歴を確認
git log --oneline -10

# 特定のコミットの詳細を確認
git show <commit-hash>

# ファイルの変更履歴を確認
git log --follow -- path/to/file
```

---

## 4. ファイルの変更とプッシュ

### 手順1: ファイルを変更

#### IBM Bobでファイルを編集
1. VSCodeのエクスプローラーで変更したいファイルを開く
2. ファイルを編集
3. `Cmd + S` (Mac) または `Ctrl + S` (Windows)で保存

### 手順2: 変更内容を確認

```bash
# 変更されたファイルを確認
git status

# 変更内容の詳細を確認
git diff

# 特定のファイルの変更内容を確認
git diff path/to/file
```

### 手順3: 変更をステージング

```bash
# 特定のファイルをステージング
git add path/to/file

# すべての変更をステージング
git add .

# 一部の変更のみをステージング（対話的）
git add -p
```

### 手順4: コミット

```bash
# コミットメッセージを付けてコミット
git commit -m "ファイルを更新: 機能Xを追加"

# より詳細なコミットメッセージを書く場合
git commit
# エディタが開くので、詳細なメッセージを記述
```

### 手順5: GitHubにプッシュ

```bash
# リモートリポジトリにプッシュ
git push origin main

# 強制プッシュ（注意: 他の人の変更を上書きする可能性があります）
# git push -f origin main  # 通常は使用しない
```

### 手順6: GitHubで確認
1. GitHubのリポジトリページを開く
2. 最新のコミットが反映されていることを確認
3. ファイルの変更内容を確認

---

## よく使うGitコマンド一覧

### 基本操作

```bash
# リポジトリの状態を確認
git status

# 変更内容を確認
git diff

# コミット履歴を確認
git log
git log --oneline
git log --graph --all --decorate

# 特定のファイルの履歴を確認
git log -- path/to/file
```

### ブランチ操作

```bash
# ブランチ一覧を表示
git branch
git branch -a  # リモートブランチも含む

# 新しいブランチを作成
git branch feature-branch

# ブランチを切り替え
git checkout feature-branch

# ブランチを作成して切り替え（一度に実行）
git checkout -b feature-branch

# ブランチを削除
git branch -d feature-branch

# リモートブランチを削除
git push origin --delete feature-branch
```

### リモート操作

```bash
# リモートリポジトリを確認
git remote -v

# リモートリポジトリを追加
git remote add origin https://github.com/username/repo.git

# リモートから最新情報を取得
git fetch origin

# リモートから取得してマージ
git pull origin main

# リモートにプッシュ
git push origin main
```

### 変更の取り消し

```bash
# ステージングを取り消し（ファイルは変更されたまま）
git reset HEAD file.txt

# ファイルの変更を取り消し（注意: 変更が失われます）
git checkout -- file.txt

# 最新のコミットを取り消し（変更は保持）
git reset --soft HEAD~1

# 最新のコミットを取り消し（変更も破棄）
git reset --hard HEAD~1

# 特定のコミットに戻る
git reset --hard <commit-hash>
```

### その他の便利なコマンド

```bash
# 一時的に変更を退避
git stash
git stash list
git stash apply

# 特定のコミットを現在のブランチに適用
git cherry-pick <commit-hash>

# ファイルを無視する設定
echo "node_modules/" >> .gitignore
git add .gitignore
git commit -m ".gitignoreを追加"
```

---

## コラボレーター管理

GitHubリポジトリでは、他のユーザーをコラボレーターとして招待することで、チームでの開発を効率的に進めることができます。

### コラボレーターとは

コラボレーターは、リポジトリへの書き込み権限を持つユーザーです。以下のことができます：
- リポジトリへのプッシュ
- ブランチの作成・削除
- プルリクエストのマージ
- Issueの管理
- リポジトリ設定の一部変更

### コラボレーターの追加方法

#### GitHubのWebインターフェースから追加

1. **リポジトリの設定を開く**
   - GitHubでリポジトリのページを開く
   - 「Settings」タブをクリック

2. **コラボレーターセクションに移動**
   - 左側のメニューから「Collaborators」または「Collaborators and teams」を選択
   - パスワードの再入力を求められる場合があります

3. **コラボレーターを招待**
   - 「Add people」ボタンをクリック
   - 招待したいユーザーのGitHubユーザー名またはメールアドレスを入力
   - 候補から正しいユーザーを選択
   - 「Add [username] to this repository」をクリック

4. **招待の確認**
   - 招待されたユーザーにメール通知が送信されます
   - ユーザーが招待を承認すると、コラボレーターとして追加されます

### コラボレーターの権限レベル

GitHubでは、組織のリポジトリの場合、以下の権限レベルを設定できます：

| 権限レベル | 説明 | できること |
|----------|------|----------|
| **Read** | 読み取り専用 | コードの閲覧、Issueの作成、プルリクエストの作成 |
| **Triage** | Issue管理 | Readの権限 + Issueとプルリクエストの管理 |
| **Write** | 書き込み | Triageの権限 + プッシュ、ブランチ管理 |
| **Maintain** | メンテナンス | Writeの権限 + リポジトリ設定の一部管理 |
| **Admin** | 管理者 | すべての権限 + リポジトリの削除、設定変更 |

**注**: 個人リポジトリの場合、コラボレーターは自動的に「Write」権限を持ちます。

### コラボレーターの削除方法

1. リポジトリの「Settings」→「Collaborators」に移動
2. 削除したいコラボレーターを見つける
3. ユーザー名の横にある「Remove」ボタンをクリック
4. 確認ダイアログで「Remove collaborator」をクリック

### チーム開発でのベストプラクティス

#### 1. 適切な権限管理
```bash
# コラボレーターの権限を確認
# GitHubのWebインターフェースで確認するのが最も簡単です
```

**推奨事項**:
- 必要最小限の権限を付与
- 定期的に権限を見直す
- 退職者や外部協力者の権限は速やかに削除

#### 2. ブランチ保護ルールの設定

重要なブランチ（`main`、`develop`など）を保護します：

1. **Settings」→「Branches」に移動**
2. **「Add branch protection rule」をクリック**
3. **保護するブランチ名を入力**（例: `main`）
4. **以下のオプションを設定**:
   - ☑ Require a pull request before merging
     - ☑ Require approvals（承認数を設定）
   - ☑ Require status checks to pass before merging
   - ☑ Require conversation resolution before merging
   - ☑ Include administrators（管理者にもルールを適用）

```bash
# ブランチ保護により、以下のような直接プッシュは拒否されます
git push origin main  # エラー: protected branch

# 代わりにプルリクエストを使用
git checkout -b feature/new-feature
git push origin feature/new-feature
# GitHubでプルリクエストを作成
```

#### 3. コードレビューのワークフロー

**レビュアーとしての役割**:
```bash
# 1. プルリクエストのブランチをローカルで確認
git fetch origin
git checkout -b review-branch origin/feature/new-feature

# 2. 変更内容を確認
git log main..review-branch
git diff main...review-branch

# 3. ローカルでテスト
npm test  # または適切なテストコマンド

# 4. GitHubでレビューコメントを追加
# - 承認: Approve
# - 変更要求: Request changes
# - コメントのみ: Comment
```

**プルリクエスト作成者としての役割**:
```bash
# 1. レビューコメントに対応
git checkout feature/new-feature

# 2. 修正を実施
# ファイルを編集...

# 3. 修正をコミット
git add .
git commit -m "fix: レビューコメントに対応"

# 4. プッシュ（プルリクエストが自動更新されます）
git push origin feature/new-feature
```

#### 4. コミュニケーションのベストプラクティス

**プルリクエストのテンプレート**:

リポジトリに `.github/pull_request_template.md` を作成：

```markdown
## 変更内容
<!-- 何を変更したか簡潔に説明 -->

## 変更理由
<!-- なぜこの変更が必要か -->

## テスト方法
<!-- どのようにテストしたか -->

## チェックリスト
- [ ] コードが正常に動作することを確認
- [ ] テストを追加/更新
- [ ] ドキュメントを更新
- [ ] コードレビューを依頼

## スクリーンショット（該当する場合）
<!-- UIの変更がある場合、スクリーンショットを添付 -->

## 関連Issue
<!-- 関連するIssue番号を記載（例: #123） -->
```

**コミットメッセージの規約**:
```bash
# Conventional Commitsの形式を推奨
git commit -m "feat: 新機能を追加"
git commit -m "fix: バグを修正"
git commit -m "docs: ドキュメントを更新"
git commit -m "style: コードスタイルを修正"
git commit -m "refactor: コードをリファクタリング"
git commit -m "test: テストを追加"
git commit -m "chore: ビルド設定を更新"
```

#### 5. コンフリクトの予防と解決

**コンフリクトを防ぐための習慣**:
```bash
# 作業開始前に必ず最新を取得
git checkout main
git pull origin main

# 作業中も定期的に最新を取り込む
git fetch origin
git merge origin/main

# または rebase を使用（履歴をきれいに保つ）
git rebase origin/main
```

**コンフリクト発生時の対応**:
```bash
# 1. コンフリクトを確認
git status

# 2. コンフリクトファイルを開いて手動で解決
# <<<<<<< HEAD
# 自分の変更
# =======
# 他の人の変更
# >>>>>>> origin/main

# 3. 解決後、マークを削除してステージング
git add resolved-file.txt

# 4. マージを完了
git commit -m "merge: コンフリクトを解決"

# 5. プッシュ
git push origin feature/your-branch
```

### コラボレーター向けのクイックスタートガイド

新しくプロジェクトに参加したコラボレーター向けの手順：

```bash
# 1. リポジトリをクローン
git clone https://github.com/username/repository.git
cd repository

# 2. 開発環境をセットアップ
# プロジェクトのREADME.mdに従ってセットアップ

# 3. 新しいブランチで作業開始
git checkout -b feature/your-first-feature

# 4. 変更を加える
# ファイルを編集...

# 5. 変更をコミット
git add .
git commit -m "feat: 初めての機能を追加"

# 6. リモートにプッシュ
git push origin feature/your-first-feature

# 7. GitHubでプルリクエストを作成
# ブラウザでリポジトリを開き、「Compare & pull request」をクリック
```

### セキュリティのベストプラクティス

#### 1. 機密情報の管理
```bash
# .gitignoreに機密ファイルを追加
echo ".env" >> .gitignore
echo "config/secrets.yml" >> .gitignore
echo "*.key" >> .gitignore
echo "*.pem" >> .gitignore

git add .gitignore
git commit -m "chore: 機密ファイルを.gitignoreに追加"
```

#### 2. 環境変数の使用
```bash
# 機密情報は環境変数で管理
# .env.example を作成（実際の値は含めない）
cat > .env.example << EOF
DATABASE_URL=postgresql://localhost/mydb
API_KEY=your_api_key_here
SECRET_KEY=your_secret_key_here
EOF

git add .env.example
git commit -m "docs: 環境変数のサンプルを追加"
```

#### 3. 誤ってコミットした機密情報の削除
```bash
# 注意: 履歴から完全に削除する場合は慎重に
# BFG Repo-Cleanerまたはgit filter-branchを使用

# 簡易的な方法（最新のコミットのみ）
git rm --cached sensitive-file.txt
echo "sensitive-file.txt" >> .gitignore
git add .gitignore
git commit -m "fix: 機密ファイルを削除"
git push origin main

# 注意: すでにプッシュされた機密情報は、
# GitHubのサポートに連絡して完全削除を依頼することを推奨
```

### チーム開発のトラブルシューティング

#### 問題1: プルリクエストがマージできない

**原因と解決方法**:
```bash
# 原因1: コンフリクトがある
git fetch origin
git merge origin/main
# コンフリクトを解決してプッシュ

# 原因2: ブランチ保護ルールを満たしていない
# - 必要な承認数を確認
# - CIテストが通っているか確認
# - レビューコメントが解決されているか確認

# 原因3: ブランチが古い
git fetch origin
git rebase origin/main
git push -f origin feature/your-branch
```

#### 問題2: 他のコラボレーターの変更で自分の作業が影響を受ける

**解決方法**:
```bash
# 定期的に最新を取り込む習慣をつける
git fetch origin
git merge origin/main

# または、作業を一時退避してから更新
git stash
git pull origin main
git stash pop
```

#### 問題3: 誤って他人のブランチにプッシュしてしまった

**解決方法**:
```bash
# 1. 誤ったコミットを確認
git log --oneline

# 2. コミットを取り消す
git reset --hard HEAD~1

# 3. 強制プッシュ（注意: チームメンバーに事前連絡）
git push -f origin branch-name

# 4. 正しいブランチに切り替えて再度作業
git checkout correct-branch
```

---

## IBM Bob (VSCode)でのGit操作

### VSCodeのGit機能を使用

#### 1. ソース管理ビューを開く
- サイドバーの「ソース管理」アイコンをクリック
- または `Ctrl + Shift + G`

#### 2. 変更をステージング
- 変更されたファイルの横の「+」アイコンをクリック

#### 3. コミット
- メッセージボックスにコミットメッセージを入力
- `Cmd + Enter` (Mac) または `Ctrl + Enter` (Windows)でコミット

#### 4. プッシュ/プル
- 「...」メニューから「プッシュ」または「プル」を選択

### VSCodeの拡張機能

推奨される拡張機能:
- **GitLens**: Gitの履歴や変更を視覚的に表示
- **Git Graph**: ブランチの履歴をグラフで表示
- **Git History**: ファイルやブランチの履歴を確認

---

## トラブルシューティング

### 問題1: プッシュ時に認証エラーが発生

**解決方法**:
```bash
# Personal Access Token (PAT)を使用
# GitHubで設定 → Developer settings → Personal access tokens
# 生成したトークンをパスワードとして使用
```

### 問題2: コンフリクト（競合）が発生

**解決方法**:
```bash
# 1. 現在の状態を確認
git status

# 2. コンフリクトしているファイルを開いて手動で修正
# <<<<<<< HEAD
# 自分の変更
# =======
# 他の人の変更
# >>>>>>> branch-name

# 3. 修正後、ファイルをステージング
git add conflicted-file.txt

# 4. マージを完了
git commit -m "コンフリクトを解決"
```

### 問題3: 間違ったファイルをコミットしてしまった

**解決方法**:
```bash
# まだプッシュしていない場合
git reset --soft HEAD~1
git reset HEAD unwanted-file.txt
git commit -m "正しいファイルのみをコミット"

# すでにプッシュしてしまった場合
git rm --cached unwanted-file.txt
git commit -m "不要なファイルを削除"
git push origin main
```

### 問題4: リモートの変更とローカルの変更が競合

**解決方法**:
```bash
# 方法1: リモートの変更を優先
git fetch origin
git reset --hard origin/main

# 方法2: ローカルの変更を一時退避してからプル
git stash
git pull origin main
git stash pop
```

---

## ベストプラクティス

### コミットメッセージの書き方

良い例:
```
feat: ユーザー認証機能を追加

- ログイン画面を実装
- JWT認証を導入
- セッション管理を追加
```

悪い例:
```
update
fix
変更
```

### コミットの粒度
- 1つのコミットには1つの論理的な変更を含める
- 大きな変更は複数のコミットに分割
- 動作しない状態でコミットしない

### ブランチ戦略

#### 基本的なブランチの種類

**1. メインブランチ**
- `main` (または `master`): 本番環境用の安定版
  - 常にデプロイ可能な状態を保つ
  - 直接コミットは禁止
  - プルリクエスト経由でのみマージ

**2. 開発ブランチ**
- `develop`: 開発用の統合ブランチ
  - 次のリリースに向けた開発の中心
  - 機能ブランチはここから分岐し、ここにマージ
  - 定期的に `main` にマージ

**3. 機能開発ブランチ**
- `feature/機能名`: 新機能開発用
  - 例: `feature/user-authentication`, `feature/add-search-function`
  - `develop` から分岐
  - 開発完了後、`develop` にマージ
  - マージ後は削除

**4. バグ修正ブランチ**
- `bugfix/バグ名`: バグ修正用
  - 例: `bugfix/fix-login-error`, `bugfix/correct-calculation`
  - `develop` から分岐
  - 修正完了後、`develop` にマージ
  - マージ後は削除

**5. 緊急修正ブランチ**
- `hotfix/修正内容`: 本番環境の緊急修正用
  - 例: `hotfix/critical-security-fix`
  - `main` から直接分岐
  - 修正完了後、`main` と `develop` の両方にマージ
  - マージ後は削除

**6. リリースブランチ**
- `release/バージョン`: リリース準備用
  - 例: `release/v1.0.0`, `release/v2.1.0`
  - `develop` から分岐
  - バグ修正のみ許可（新機能は追加しない）
  - 準備完了後、`main` と `develop` にマージ

#### ブランチ戦略の実践例

##### シナリオ1: 新機能の開発

```bash
# 1. 最新のdevelopブランチを取得
git checkout develop
git pull origin develop

# 2. 機能開発用のブランチを作成
git checkout -b feature/add-user-profile

# 3. 開発作業を行う
# ファイルを編集...

# 4. 変更をコミット
git add .
git commit -m "feat: ユーザープロフィール機能を追加"

# 5. 定期的にdevelopの変更を取り込む
git checkout develop
git pull origin develop
git checkout feature/add-user-profile
git merge develop

# 6. 開発完了後、リモートにプッシュ
git push origin feature/add-user-profile

# 7. GitHubでプルリクエストを作成
# develop ← feature/add-user-profile

# 8. レビュー・承認後、マージ
# GitHubのUIでマージボタンをクリック

# 9. ローカルのブランチを削除
git checkout develop
git pull origin develop
git branch -d feature/add-user-profile

# 10. リモートのブランチを削除
git push origin --delete feature/add-user-profile
```

##### シナリオ2: バグ修正

```bash
# 1. developブランチから分岐
git checkout develop
git pull origin develop
git checkout -b bugfix/fix-date-format

# 2. バグを修正
# ファイルを編集...

# 3. 修正をコミット
git add .
git commit -m "fix: 日付フォーマットのバグを修正"

# 4. テストを実行
npm test  # または適切なテストコマンド

# 5. リモートにプッシュ
git push origin bugfix/fix-date-format

# 6. プルリクエストを作成してマージ
# develop ← bugfix/fix-date-format

# 7. マージ後、ブランチを削除
git checkout develop
git pull origin develop
git branch -d bugfix/fix-date-format
git push origin --delete bugfix/fix-date-format
```

##### シナリオ3: 緊急修正（Hotfix）

```bash
# 1. mainブランチから分岐
git checkout main
git pull origin main
git checkout -b hotfix/security-patch

# 2. 緊急修正を実施
# ファイルを編集...

# 3. 修正をコミット
git add .
git commit -m "hotfix: セキュリティ脆弱性を修正"

# 4. テストを実行
npm test

# 5. mainにマージ
git checkout main
git merge hotfix/security-patch
git push origin main

# 6. タグを付ける
git tag -a v1.0.1 -m "セキュリティパッチ v1.0.1"
git push origin v1.0.1

# 7. developにもマージ
git checkout develop
git merge hotfix/security-patch
git push origin develop

# 8. hotfixブランチを削除
git branch -d hotfix/security-patch
git push origin --delete hotfix/security-patch
```

#### ブランチ命名規則

**推奨される命名規則**:
- 小文字とハイフンを使用
- 簡潔で説明的な名前
- プレフィックスで種類を明示

**良い例**:
```
feature/user-authentication
feature/add-payment-gateway
bugfix/fix-login-redirect
bugfix/correct-tax-calculation
hotfix/critical-data-loss
release/v2.0.0
```

**悪い例**:
```
new-feature
fix
update
test
my-branch
```

#### ブランチ管理のベストプラクティス

1. **ブランチは小さく保つ**
   - 1つのブランチで1つの機能またはバグ修正
   - 大きな機能は複数のブランチに分割

2. **定期的にマージ**
   - 長期間放置しない
   - コンフリクトを最小限に抑える

3. **マージ前にテスト**
   - すべてのテストが通ることを確認
   - コードレビューを受ける

4. **不要なブランチは削除**
   - マージ済みのブランチは速やかに削除
   - リモートとローカルの両方を削除

5. **コミットメッセージを明確に**
   - 何を変更したか、なぜ変更したかを記述
   - 一貫したフォーマットを使用

#### IBM Bobでのブランチ操作

**VSCodeのGUI機能を使用**:

1. **ブランチの作成**
   - 左下のブランチ名をクリック
   - 「新しいブランチを作成」を選択
   - ブランチ名を入力

2. **ブランチの切り替え**
   - 左下のブランチ名をクリック
   - 切り替えたいブランチを選択

3. **ブランチのマージ**
   - コマンドパレット（`Cmd + Shift + P`）を開く
   - 「Git: Merge Branch」と入力
   - マージしたいブランチを選択

4. **ブランチの削除**
   - コマンドパレット（`Cmd + Shift + P`）を開く
   - 「Git: Delete Branch」と入力
   - 削除したいブランチを選択

#### チーム開発でのワークフロー

**1. 作業開始前**
```bash
# 最新の状態を取得
git checkout develop
git pull origin develop
```

**2. 作業中**
```bash
# 新しいブランチで作業
git checkout -b feature/your-feature

# 定期的にコミット
git add .
git commit -m "作業内容の説明"

# 定期的にdevelopの変更を取り込む
git fetch origin
git merge origin/develop
```

**3. 作業完了後**
```bash
# リモートにプッシュ
git push origin feature/your-feature

# GitHubでプルリクエストを作成
# レビューを依頼
# 承認後にマージ
```

**4. マージ後**
```bash
# ローカルを更新
git checkout develop
git pull origin develop

# 作業ブランチを削除
git branch -d feature/your-feature
git push origin --delete feature/your-feature
```

### プルリクエストの活用
1. 新しいブランチで作業
2. 変更をコミット
3. GitHubでプルリクエストを作成
4. レビューを受ける
5. 承認後にマージ

---

## 実践演習

### 演習1: 基本的なワークフロー
1. リポジトリをクローン
2. 新しいファイル `hello.txt` を作成
3. ファイルに「Hello, Git!」と記述
4. ファイルをステージング、コミット、プッシュ

### 演習2: ブランチを使った開発
1. 新しいブランチ `feature/add-readme` を作成
2. `README.md` を編集
3. 変更をコミット
4. `main` ブランチにマージ
5. リモートにプッシュ

### 演習3: 変更の取り消し
1. ファイルを編集
2. `git status` で確認
3. `git checkout -- filename` で変更を取り消し
4. 再度 `git status` で確認

---

## まとめ

このガイドでは、IBM Bob (VSCode)を使用したGitの基本操作を学びました。

**重要なポイント**:
- `git clone`: リポジトリを取得
- `git add`: 変更をステージング
- `git commit`: 変更を記録
- `git push`: リモートに送信
- `git pull`: リモートから取得

**次のステップ**:
- ブランチを使った開発フローを学ぶ
- プルリクエストを使ったコードレビュー
- Git Flowなどのワークフローを導入

---

## 参考リンク

- [Git公式ドキュメント](https://git-scm.com/doc)
- [GitHub Docs](https://docs.github.com/)
- [Pro Git Book（日本語版）](https://git-scm.com/book/ja/v2)
- [VSCode Git機能](https://code.visualstudio.com/docs/sourcecontrol/overview)

---

**作成日**: 2026-05-14  
**対象**: Git初心者向け  
**環境**: IBM Bob (VSCode), macOS/Windows