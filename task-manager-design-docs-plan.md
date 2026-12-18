# TaskManager 設計書作成プラン

## トップレベル概要

### 目的
既存のタスク管理Webアプリ（`java-task-manager-app`）のソースコードを解析し、リバースエンジニアリングにより
要件定義書・基本設計書・詳細設計書の3種類を作成する。

### スコープ
- 出力先: `java-task-manager-app/docs/`
  - `requirements.md`（要件定義書）
  - `basic_design.md`（基本設計書）
  - `detailed_design.md`（詳細設計書）
- 準拠テンプレート: `templates/requirements_template.md` / `templates/basic_design_template.md` / `templates/detailed_design_template.md`
- アプリに該当しないテンプレート章（バッチ処理、外部IF、認証・認可など）は章を残し「該当なし」と明記する。
- アプリ本体のソースコードは変更しない（設計書の追加のみ）。

### 進め方（プロジェクトルール準拠）
- 作成順は 要件定義書 → 基本設計書 → 詳細設計書。
- 1ファイルにつき1章ずつ生成して保存する（一括出力しない）。
- 図は Mermaid で作成する（角括弧内にダブルクォート・括弧を使わない）。
- 基本設計書・詳細設計書には詳細なコードは書かない（詳細設計書は必要に応じて短いコード例のみ可）。
- 設計書内の記述は、ソースコードで確認できた事実のみを根拠とする。README との差異や懸念点は設計書に記載しない。

### 解析結果サマリ（根拠）

| 項目 | 内容 | 根拠 |
|------|------|------|
| 技術スタック | Java 25, Spring Boot 4.1.1, Spring MVC, Thymeleaf, Spring Data JPA, Bean Validation, H2, Lombok, DevTools, Maven | `pom.xml` |
| アーキテクチャ | Controller → Service(interface + impl) → Repository(JpaRepository) → H2。サーバーサイドレンダリング | `controller/` `service/` `repository/` |
| エンティティ | `Task`（id, title, description, status, priority, dueDate, createdAt, updatedAt） | `entity/Task.java` |
| 列挙型 | `TaskStatus`: TODO/IN_PROGRESS/ON_HOLD/DONE、`TaskPriority`: HIGH/MEDIUM/LOW | `enums/` |
| DTO | `TaskDto`（title必須・200字以内、description 5000字以内、status必須、priority必須、dueDate任意） | `dto/TaskDto.java` |
| エンドポイント | `GET /`（→`/tasks`へリダイレクト）, `GET /tasks`, `GET /tasks/{id}`, `GET /tasks/new`, `POST /tasks`, `GET /tasks/{id}/edit`, `POST /tasks/{id}`, `POST /tasks/{id}/delete` | `TaskController` `HomeController` |
| 画面 | 一覧（カンバン4列）, 詳細, 作成, 編集, エラー404, エラー500, 共通レイアウト | `templates/` |
| 例外処理 | `TaskNotFoundException`→404画面、その他 `Exception`→500画面 | `GlobalExceptionHandler` |
| DB | H2ファイルDB `jdbc:h2:file:./data/taskdb`、`ddl-auto=update`、H2コンソール有効、`data.sql` で5件の初期データ | `application.properties` `data.sql` |
| 認証 | なし（単一ユーザー想定） | README / 依存関係にSecurityなし |
| テスト | `src/test` は存在しない（テストコードは後日追加予定。設計書には「現状テストなし」とは書かず、JUnit使用の方針のみ記載する） | ディレクトリ構成 / ユーザー回答 |

### 解析で判明した事項（ユーザー指示: 課題・リスク欄や注記には載せず、コードの現状仕様のみを設計書に記載する。以下は設計時の参照メモ）
1. README のカンバン列名に `COMPLETED` とあるが、コード上の列挙値は `DONE`（`TaskStatus`）。設計書はコードを正とする。
2. README のH2コンソール JDBC URL は `jdbc:h2:mem:taskdb` だが、実際の設定は `jdbc:h2:file:./data/taskdb`。設計書は `application.properties` を正とする。
3. `data.sql` の初期データ投入の挙動は未検証。設計書には「`data.sql` で5件のサンプルデータを投入する」という記述に留め、README の「初回のみ」といった断定は載せない。
4. `TaskServiceImpl` は `TaskStatus.valueOf` / `TaskPriority.valueOf` を直接使用している（コード上の事実）。設計書では処理内容として記述し、課題としては載せない。
5. `TaskController#updateTask` はIDの存在確認を保存時に行うため、存在しないIDは404画面になる。
6. `script.js` の `confirmDelete()` は未使用（`detail.html` はインラインの `confirm` を使用）。
7. `TaskRepository#findByStatus` は定義のみで呼び出し箇所なし（要確認）。

### 全体フロー

```mermaid
flowchart LR
    A[ソース解析] --> B[要件定義書]
    B --> C[基本設計書]
    C --> D[詳細設計書]
    D --> E[整合性確認と最終レビュー]
```

---

## サブタスク

### サブタスク1: docsディレクトリ準備と要件定義書の作成
- **Intent**: アプリの目的・要求・データ・業務機能・非機能要求を要件定義書として整理する。
- **Expected Outcomes**: `java-task-manager-app/docs/requirements.md` がテンプレートの全章（1〜13章）を備えて完成する。
- **Todo List**:
  1. `requirements_template.md` を再確認し、章構成を取得する。
  2. ドキュメント管理情報・変更履歴を作成して保存する。
  3. 第1章 ビジネスコンセプト（個人向けのシンプルなタスク管理、デモ用途）を記述して保存する。
  4. 第2章 ステークホルダー（利用者、開発者など。根拠のある範囲で）を記述して保存する。
  5. 第3章 要求分析（要求一覧、受入条件）を記述して保存する。
  6. 第4章 データモデル（ER図: Task）を記述して保存する。
  7. 第5章 ビジネスプロセスモデル（機能構成、業務処理定義）を記述して保存する。
  8. 第6章 状態遷移図（ステータス遷移。コード上は遷移制約がなく任意に変更可能である事実を明記）を記述して保存する。
  9. 第7章 用語定義、第8章 各種一覧（画面一覧、エンティティ一覧）を記述して保存する。
  10. 第9章 インターフェース（画面遷移図、画面レイアウトは `detailed_design.md` を参照）を記述して保存する。
  11. 第10章 データ定義（エンティティ定義、ドメイン、コード定義）、第11章 CRUD図を記述して保存する。
  12. 第12章 非機能要求、第13章 運用・移行・テスト（該当なしを含む）を記述して保存する。
- **Relevant Context**: `README.md`, `pom.xml`, `entity/Task.java`, `enums/*`, `dto/TaskDto.java`, `application.properties`, `templates/requirements_template.md`
- **Status**: [x] done
- **完了メモ（サブタスク2以降への補足）**:
  - 成果物: `java-task-manager-app/docs/requirements.md`（全13章、約710行）。
  - 要件定義書で採番したIDは、基本設計書・詳細設計書でも同じ値を使用して整合させること。
    - 画面ID: SCR-01 タスク一覧 / SCR-02 タスク詳細 / SCR-03 タスク作成 / SCR-04 タスク編集 / SCR-05 404エラー / SCR-06 500エラー（`layout/default.html` は「共通レイアウト」として画面IDなし）
    - 業務処理ID: BP-01 一覧表示 / BP-02 詳細表示 / BP-03 作成画面表示 / BP-04 作成 / BP-05 編集画面表示 / BP-06 更新 / BP-07 削除 / BP-08 ルートパスのリダイレクト
    - 要求ID: BR-01、UR-01〜UR-06、SR-01〜SR-11
  - 要件定義書の 9.4 は画面レイアウト（ワイヤーフレーム）を `detailed_design.md` に記載すると明記している。サブタスク3で画面ごとのワイヤーフレームを必ず作成すること（基本設計書にも簡易ワイヤーフレームを含める）。
  - 要件定義書の 13.3 は、統合テストのテストコードを後日追加し、フレームワークは JUnit を使用する旨を記載済み（「現状テストなし」とは書いていない）。
  - 外部IF・帳票・バッチ・移行は「該当なし」とした。ブラウザがCDN（`cdn.jsdelivr.net`）から Bootstrap 5.3.0 / Bootstrap Icons 1.10.0 を取得する点は、外部IF一覧には含めず注記のみとした。基本設計書の外部依存の章で同様に扱うこと。
  - 要件定義書では、列挙値の画面表示名（`displayName`）を用語定義とコード定義に記載済み: TODO=未着手、IN_PROGRESS=進行中、ON_HOLD=保留、DONE=完了、HIGH=高、MEDIUM=中、LOW=低。
  - 状態遷移はコード上の制約がなく、任意のステータス間で変更可能と記載済み（6章）。
  - Mermaid はダブルクォートと角括弧内の括弧を使用しない形式で作成済み。サブタスク2・3でも同じ方針とすること。
  - 編集画面のキャンセルボタンは `/tasks`（一覧）へ、戻るボタンは `/tasks/{id}`（詳細）へ遷移する。作成画面の戻る・キャンセルはどちらも `/tasks`。画面遷移図はこの仕様で作成済み。
  - 一覧画面（`list.html`）のタスクカードは、説明を先頭60文字で省略表示し、期限は `MM/dd` 形式で表示する。詳細画面は `yyyy年MM月dd日`、作成日時・更新日時は `yyyy/MM/dd HH:mm:ss` 形式。

### サブタスク2: 基本設計書の作成
- **Intent**: システム構成・機能・画面・DB論理設計・エラー処理などをアーキテクチャ視点で整理する。
- **Expected Outcomes**: `java-task-manager-app/docs/basic_design.md` がテンプレートの全章（1〜17章）を備えて完成する。
- **Todo List**:
  1. `basic_design_template.md` の章構成に沿って、1章ずつ保存しながら作成する。
  2. 第1〜2章 概要・システムアーキテクチャ（構成図、技術スタック、レイヤ構成、ディレクトリ構成、デプロイ構成）。
  3. 第3〜4章 機能設計・画面設計（機能一覧、画面一覧、画面遷移図、UI/UX方針、ワイヤーフレーム）。
  4. 第5章 API設計（本アプリはHTML返却のMVCエンドポイント。8エンドポイントの一覧と詳細、共通仕様）。
  5. 第6章 データベース設計（ER図、`task` テーブル論理定義）。
  6. 第7〜10章 外部IF・セキュリティ・非機能・バッチ（外部IF/バッチ/認証は該当なし。CDNのBootstrap利用は外部依存として記載）。
  7. 第11〜12章 エラー処理設計・テスト設計（テストコードは後日追加する前提。テスト設計は今後の方針として、フレームワークはJUnitを使用する旨のみ記載する。「現状テストなし」とは書かない）。
  8. 第13〜17章 運用・移行・制約・課題リスク・付録（README との差異や懸念点は載せない。課題・リスク章はコードから確認できる現状の制約のみ記載し、該当がなければ「該当なし」とする）。
- **Relevant Context**: サブタスク1の成果物、`controller/*`, `service/*`, `exception/*`, `templates/*`, `application.properties`
- **Status**: [x] done
- **完了メモ（サブタスク3以降への補足）**:
  - 成果物: `java-task-manager-app/docs/basic_design.md`（全17章、約1370行）。テンプレートの全章を備え、バッチ・外部IF・認証認可・移行は「該当なし」と記載済み。
  - 基本設計書で追加採番したIDは、詳細設計書でも同じ値を使用して整合させること。
    - 機能ID: 要件定義書の業務処理ID（BP-01〜BP-08）をそのまま使用。共通機能として CM-01（エラー画面表示）、CM-02（処理結果メッセージ表示）を追加。
    - API ID: API001 `GET /` / API002 `GET /tasks` / API003 `GET /tasks/{id}` / API004 `GET /tasks/new` / API005 `POST /tasks` / API006 `GET /tasks/{id}/edit` / API007 `POST /tasks/{id}` / API008 `POST /tasks/{id}/delete`
    - 画面項目ID: ITM-01xx（SCR-01）〜ITM-06xx（SCR-06）、画面アクションID: ACT-01xx〜ACT-06xx（4.3 に定義）。
  - 基本設計書 4.3 に画面ごとの簡易ワイヤーフレームを記載済み。詳細設計書ではこれを実装レベル（Thymeleaf のフラグメント、Bootstrap のクラス、条件分岐）に詳細化すること。
  - 基本設計書 5.2 に API ごとのシーケンス図（Controller→Service→Repository→H2）を記載済み。詳細設計書の処理フロー設計（第5章）では、メソッド名・引数・戻り値・トランザクション境界など実装レベルまで掘り下げること。
  - `TaskStatus` / `TaskPriority` の `displayName` は基本設計書でも画面表示名として使用済み。`TaskController#listTasks` が `Collectors.groupingBy` でグループ化し、`list.html` が `tasksByStatus.get(status)` で参照する点は基本設計書では概要のみ。詳細設計書で詳述すること。
  - 設計書内で記載した実装上の事実（詳細設計書でも同じ記述とすること）:
    - `GlobalExceptionHandler` はログ出力もHTTPステータスの設定も行わない（モデルの `error` に設定して `error/404`、`error/500` を返す）。
    - Service クラスは `@Transactional`、参照系メソッド（`findAll`、`findById`）は `readOnly = true`。
    - `TaskServiceImpl#update`、`#deleteById` は `findById` を経由するため、存在しないIDは `TaskNotFoundException`（404画面）となる。
    - `Task` の `status` は初期値 `TODO`、`priority` は初期値 `MEDIUM`（エンティティのフィールド初期値。DB列のデフォルト値ではない）。
    - 基本設計書 6.2 のインデックスは主キーのみ。外部キーなし。
  - `script.js` の `confirmDelete()`、`TaskRepository#findByStatus` は基本設計書では触れていない（コードの事実として詳細設計書のクラス設計・フロントエンド実装設計に記載する場合は「現状は呼び出し箇所なし」程度の事実記述に留め、課題・リスクとしては載せない）。
  - 基本設計書の第12章はテストコードを後日追加する前提で、JUnit 使用の方針のみ記載（「現状テストなし」とは書いていない）。詳細設計書の第10章も同じ方針とすること。
  - 第16章（課題・リスク）は「該当なし」とした。サブタスク3でも同様に、README との差異や懸念点は載せない。
  - Mermaid はダブルクォートと角括弧・波括弧内の括弧を使用しない形式で作成し、チェック済み（問題なし）。

### サブタスク3: 詳細設計書の作成
- **Intent**: クラス・処理フロー・DB物理設計・バリデーション・画面実装・設定を実装レベルで文書化する。
- **Expected Outcomes**: `java-task-manager-app/docs/detailed_design.md` がテンプレートの全章（1〜15章）を備えて完成する。React等のSPA前提の章（状態管理、カスタムフック、Docker など）は「該当なし」とする。
- **Todo List**:
  1. `detailed_design_template.md` の章構成に沿って、1章ずつ保存しながら作成する。
  2. 第1〜2章 概要・プロジェクト構成（ディレクトリ、命名規則、依存関係図）。
  3. 第3章 DB物理設計（H2ファイルDB、`task` テーブルの物理定義、`ddl-auto=update`、`data.sql`）。
  4. 第4章 クラス設計（クラス図、各クラスの責務とメソッド）。
  5. 第5章 処理フロー設計（一覧・詳細・作成・編集・削除のシーケンス図）。
  6. 第6章 エンドポイント実装・バリデーション設計（`TaskDto` の制約とメッセージ）。
  7. 第7章 フロントエンド実装設計（Thymeleafレイアウト/フラグメント、カンバン表示ロジック、`script.js`）。
  8. 第8〜9章 エラーハンドリング・ロギング設計（`application.properties` のログレベル）。
  9. 第10章 テスト実装設計（テストコードは後日追加する前提。JUnit使用の方針案のみ記載し、具体的なテストケースは今回は作成しない）。
  10. 第11〜15章 性能・セキュリティ・環境設定・デプロイ・付録。
- **Relevant Context**: サブタスク1・2の成果物、全ソースコード、`pom.xml`、`application.properties`
- **Status**: [x] done
- **完了メモ（サブタスク4への補足）**:
  - 成果物: `java-task-manager-app/docs/detailed_design.md`（全15章、約1300行）。
  - テンプレートの全15章に沿って作成済み。SPA前提の章（7.2 状態管理設計、7.3 カスタムフック設計、14.2 Docker設定）およびアプリ非該当の章（12.1 認証実装、12.2 パスワードハッシュ化、13.1 環境変数定義）は章を残して「該当なし」と明記。
  - 要件定義書（`requirements.md`）・基本設計書（`basic_design.md`）と ID（SCR-01〜06、BP-01〜08、API001〜008、CM-01〜02）、用語（未着手・進行中・保留・完了、高・中・低）、記述を完全に一致させた。
  - 全図（モジュール依存関係図、クラス図、各シーケンス図）を Mermaid で記述し、角括弧内にダブルクォートや括弧を含めない形式を徹底。
  - クラス、メソッド、アノテーション、バリデーションメッセージ、Thymeleaf式、プロパティ設定は実際のソースコードの事実のみを根拠として記述（README の記載差異や課題・懸念点は載せていない）。
  - 第10章（テスト実装設計）はJUnit 5 / Mockito / MockMvc を用いた実装方針案のみを記載し、「現状テストなし」の文言や個別テストケースは含めていない。

### サブタスク4: 整合性確認と仕上げ
- **Intent**: 3つの設計書間の用語・ID・図の整合性を確認し、コードとの齟齬を最終確認する。
- **Expected Outcomes**: 3文書の記述がコードの現状仕様と一致している（README との差異や懸念点は設計書に載せない）。
- **Todo List**:
  1. 画面ID・機能ID・エンドポイント・項目名が3文書で一致していることを確認する。
  2. Mermaid 図のパースエラーがないか確認する。
  3. 設計書の記述が README ではなくコード（`TaskStatus.DONE`、`jdbc:h2:file:./data/taskdb` など）に基づいていることを確認する。
  4. 各文書の変更履歴を更新する。
- **Relevant Context**: `java-task-manager-app/docs/*.md`
- **Status**: [x] done
- **完了メモ**:
  - ID（SCR-01〜06、BP-01〜08、API001〜008、CM-01〜02）は3文書で一致していることを grep で確認した。
  - 用語（ステータス表示名、優先度表示名、`DONE`、`jdbc:h2:file:./data/taskdb`）は3文書でコードと一致。`COMPLETED`、`jdbc:h2:mem`、「現状テストなし」の記述は3文書に存在しない。
  - Mermaid 図は mermaid の構文パーサーで全31図（要件定義書10、基本設計書12、詳細設計書9）をチェックし、エラー0件。
  - 詳細設計書の第3章（H2バージョン、インデックス名、`TIMESTAMP(6)`、DDL）と 15.2（`.gitignore` の除外対象）は、コードで確認できない記述を修正した。
  - 3文書の変更履歴とバージョン（1.0.1）を更新した。
