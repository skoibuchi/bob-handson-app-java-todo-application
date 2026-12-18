# 詳細設計書

## ドキュメント管理情報
| 項目 | 内容 |
|------|------|
| プロジェクト名 | TaskManager |
| システム名 | TaskManager（タスク管理Webアプリケーション） |
| バージョン | 1.0.4 |
| 作成日 | 2026-12-18 |
| 最終更新日 | 2026-12-18 |
| 作成者 | IBM Bob |
| 承認者 | 未定 |
| ステータス | 草案 |

## 変更履歴
| 日付 | バージョン | 変更内容 | 変更者 |
|------|------------|----------|--------|
| 2026-12-18 | 1.0.0 | 初版作成（ソースコード解析に基づくリバースエンジニアリング） | IBM Bob |
| 2026-12-18 | 1.0.1 | 3文書間の整合性確認。3章のDB物理設計（H2バージョン、インデックス名、型、DDL）と15.2の除外設定をコードに合わせて修正 | IBM Bob |
| 2026-12-18 | 1.0.2 | 10.1.1 を単体テストの実装内容（4クラス、48テスト、テスト用スターター）に合わせて更新 | IBM Bob |
| 2026-12-18 | 1.0.3 | 10.2 を結合テストの実装内容（12テスト、インメモリDB使用）に合わせて更新。テストは合計60件 | IBM Bob |
| 2026-12-18 | 1.0.4 | 1.4（H2バージョン、テストフレームワーク）、2.1（src/test）、14.1（テスト実行）、15.2、15.3 を現状に合わせて修正 | IBM Bob |

---

## 1. 概要

### 1.1 目的
本設計書は、TaskManager（タスク管理Webアプリケーション）のソースコード構造、クラス設計、処理フロー、データベース物理設計、API実装仕様、画面実装仕様、エラーハンドリング、環境設定等を実装レベルで詳細に定義することを目的とする。ソースコードの現状仕様をリバースエンジニアリングにより記述したものであり、記載内容に差異がある場合はソースコードを正とする。

### 1.2 スコープ
本詳細設計書が対象とする範囲は以下のとおりである。

| 区分 | 対象内容 |
|------|----------|
| 対象範囲 | `java-task-manager-app` ディレクトリ配下の全Javaクラス、Thymeleafテンプレート、静的リソース（CSS/JS）、設定ファイル、データ定義 |
| 実装対象 | タスク一覧表示（カンバン形式）、タスク詳細表示、タスク新規作成、タスク編集、タスク削除、ルートパスリダイレクト、例外ハンドリング（404/500エラー画面） |
| 対象外（該当なし） | 状態管理ストア（Redux/Vuex等）、カスタムフック、外部API連携、認証・認可、バッチ処理、Dockerコンテナ設定（これらは本アプリケーションに該当しないため各章で「該当なし」と明記） |

### 1.3 関連ドキュメント
本設計書に関連するドキュメントは以下のとおりである。

| ドキュメント名 | ファイルパス | 概要 |
|----------------|--------------|------|
| 要件定義書 | `docs/requirements.md` | システムの目的、ステークホルダー、業務要件、機能要件、非機能要件、データ定義 |
| 基本設計書 | `docs/basic_design.md` | システムアーキテクチャ、機能設計、画面設計、API設計、DB論理設計、エラー処理方針 |
| プロジェクト設定 | `pom.xml` | Mavenビルド設定、依存ライブラリ定義、プラグイン設定 |
| アプリケーション設定 | `src/main/resources/application.properties` | データベース接続、JPA、Thymeleaf、ロギング等のプロパティ設定 |

### 1.4 開発環境
本アプリケーションの実装・ビルド環境を以下に示す。

| 項目 | 技術・バージョン | 補足事項 |
|------|------------------|----------|
| 言語 | Java 25 | `pom.xml` の `java.version` にて定義 |
| フレームワーク | Spring Boot 4.1.1 | `spring-boot-starter-parent` バージョン 4.1.1 |
| Webフレームワーク | Spring MVC | `spring-boot-starter-web` |
| テンプレートエンジン | Thymeleaf | `spring-boot-starter-thymeleaf` |
| ORM / データアクセス | Spring Data JPA / Hibernate | `spring-boot-starter-data-jpa` |
| データベース | H2 Database | ファイルモード永続化（`./data/taskdb`）。`pom.xml` はバージョン未指定で、Spring Boot の管理バージョンを使用 |
| 入力バリデーション | Jakarta Bean Validation / Hibernate Validator | `spring-boot-starter-validation` |
| ボイラープレート削減 | Project Lombok | `@Data`, `@RequiredArgsConstructor` 等を使用 |
| 開発支援ツール | Spring Boot DevTools | `spring-boot-devtools`（ランタイム時任意） |
| ビルドツール | Apache Maven | `maven-compiler-plugin`, `spring-boot-maven-plugin` |
| テストフレームワーク | JUnit 5、Mockito、AssertJ、MockMvc | `spring-boot-starter-test`、`spring-boot-starter-webmvc-test`、`spring-boot-starter-data-jpa-test`（いずれも test スコープ） |
| フロントエンドUI | Bootstrap 5.3.0 / Bootstrap Icons 1.10.0 | jsDelivr CDN経由で読み込み |

---

## 2. プロジェクト構成

### 2.1 ディレクトリ構成
本アプリケーションのディレクトリ構成およびファイル配置は以下のとおりである。

```
java-task-manager-app/
├── pom.xml                                  # Mavenプロジェクト定義ファイル
├── README.md                                # プロジェクト概要説明書
├── SETUP_MAC.md                             # macOS環境セットアップ手順書
├── SETUP_WINDOWS.md                         # Windows環境セットアップ手順書
├── docs/                                    # 設計ドキュメントディレクトリ
│   ├── requirements.md                      # 要件定義書
│   ├── basic_design.md                      # 基本設計書
│   └── detailed_design.md                   # 詳細設計書（本文書）
└── src/
    ├── test/
    │   └── java/
    │       └── com/
    │           └── example/
    │               └── taskmanager/
    │                   ├── TaskIntegrationTest.java           # 結合テスト（@SpringBootTest、MockMvc、インメモリH2）
    │                   ├── controller/
    │                   │   └── TaskControllerTest.java        # Controller層の単体テスト（@WebMvcTest）
    │                   ├── dto/
    │                   │   └── TaskDtoValidationTest.java     # DTOバリデーションの単体テスト
    │                   ├── repository/
    │                   │   └── TaskRepositoryTest.java        # Repository層の単体テスト（@DataJpaTest）
    │                   └── service/
    │                       └── TaskServiceImplTest.java       # Service層の単体テスト（Mockito）
    └── main/
        ├── java/
        │   └── com/
        │       └── example/
        │           └── taskmanager/
        │               ├── TaskManagerApplication.java    # Spring Bootエントリーポイント
        │               ├── controller/                    # プレゼンテーション層（Webコントローラー）
        │               │   ├── HomeController.java        # ルートパスリダイレクトコントローラー
        │               │   └── TaskController.java        # タスクCRUD用Webコントローラー
        │               ├── dto/                           # データ転送オブジェクト層
        │               │   └── TaskDto.java               # 画面フォーム受取用DTO（バリデーション付き）
        │               ├── entity/                        # ドメインエンティティ層（JPA）
        │               │   └── Task.java                  # タスク永続化エンティティ
        │               ├── enums/                         # 列挙型定義層
        │               │   ├── TaskPriority.java          # 優先度列挙型（HIGH, MEDIUM, LOW）
        │               │   └── TaskStatus.java            # ステータス列挙型（TODO, IN_PROGRESS, ON_HOLD, DONE）
        │               ├── exception/                     # 例外処理層
        │               │   ├── GlobalExceptionHandler.java # 全局例外ハンドラー（@ControllerAdvice）
        │               │   └── TaskNotFoundException.java # タスク未検出例外（実行時例外）
        │               ├── repository/                    # データアクセス層（Spring Data JPA）
        │               │   └── TaskRepository.java        # タスクデータアクセスインターフェース
        │               └── service/                       # ビジネスロジック層
        │                   ├── TaskService.java           # タスクサービスインターフェース
        │                   └── impl/
        │                       └── TaskServiceImpl.java   # タスクサービス実装クラス
        └── resources/
            ├── application.properties               # アプリケーション構成プロパティ
            ├── data.sql                             # 初期投入用サンプルデータSQL
            ├── static/                              # 静的Webリソース
            │   ├── css/
            │   │   └── style.css                    # カスタムCSSスタイルシート
            │   └── js/
            │       └── script.js                    # クライアントJavaScript（アラート自動消去等）
            └── templates/                           # Thymeleaf HTMLテンプレート
                ├── error/                           # エラー画面テンプレート
                │   ├── 404.html                     # 404 Not Found 画面
                │   └── 500.html                     # 500 Internal Server Error 画面
                ├── layout/                          # 共通レイアウトテンプレート
                │   └── default.html                 # 共通ベースレイアウト（ヘッダー・フッター含む）
                └── task/                            # タスク業務画面テンプレート
                    ├── create.html                  # タスク作成画面
                    ├── detail.html                  # タスク詳細画面
                    ├── edit.html                    # タスク編集画面
                    └── list.html                    # タスク一覧画面（カンバン形式）
```

### 2.2 ファイル命名規則
本プロジェクトで採用されている命名規則を以下に整理する。

| 種別 | 命名パターン | 適用例 | 規則の根拠・特徴 |
|------|--------------|--------|------------------|
| パッケージ名 | `com.example.taskmanager.<layer>` | `com.example.taskmanager.controller` | 小文字単語、レイヤごとに分割 |
| Spring Boot起動クラス | `<ProjectName>Application.java` | `TaskManagerApplication.java` | `@SpringBootApplication` を付与 |
| コントローラークラス | `<Entity>Controller.java`, `<Purpose>Controller.java` | `TaskController.java`, `HomeController.java` | `@Controller` を付与、Webエンドポイント担当 |
| サービスクラス（IF） | `<Entity>Service.java` | `TaskService.java` | ビジネスロジックのインターフェース |
| サービスクラス（実装） | `<Entity>ServiceImpl.java` | `TaskServiceImpl.java` | `service.impl` 配下、`@Service` と `@Transactional` を付与 |
| リポジトリクラス | `<Entity>Repository.java` | `TaskRepository.java` | `JpaRepository<Entity, ID>` を継承、`@Repository` を付与 |
| エンティティクラス | `<Entity>.java` | `Task.java` | 単数形名詞、`@Entity`, `@Table(name = "task")` を付与 |
| DTOクラス | `<Entity>Dto.java` | `TaskDto.java` | フォームバインディングおよび入力バリデーション用 |
| 列挙型 | `<Entity><Property>.java` | `TaskStatus.java`, `TaskPriority.java` | 表示名を持つEnum定数 |
| 例外クラス | `<Reason>Exception.java` | `TaskNotFoundException.java` | `RuntimeException` を継承 |
| 例外ハンドラー | `GlobalExceptionHandler.java` | `GlobalExceptionHandler.java` | `@ControllerAdvice` を付与 |
| HTMLテンプレート | `<action>.html` | `list.html`, `detail.html`, `create.html`, `edit.html` | 小文字ケバブまたは単語、`templates/<feature>/` 配下 |
| 静的リソース | `<name>.<ext>` | `style.css`, `script.js` | `src/main/resources/static/` 配下 |

### 2.3 モジュール依存関係図
Javaパッケージ間の依存関係および階層構造を以下に示す。上位レイヤから下位レイヤへの単方向依存となっており、逆方向への依存は存在しない。

```mermaid
graph TD
    Client[Webブラウザ] --> Controller[com.example.taskmanager.controller]
    Controller --> ServiceIF[com.example.taskmanager.service.TaskService]
    Controller --> DTO[com.example.taskmanager.dto.TaskDto]
    Controller --> Entity[com.example.taskmanager.entity.Task]
    Controller --> Enums[com.example.taskmanager.enums]

    ServiceIF -.実装.-> ServiceImpl[com.example.taskmanager.service.impl.TaskServiceImpl]
    ServiceImpl --> Repo[com.example.taskmanager.repository.TaskRepository]
    ServiceImpl --> DTO
    ServiceImpl --> Entity
    ServiceImpl --> Enums
    ServiceImpl --> Ex[com.example.taskmanager.exception.TaskNotFoundException]

    Repo --> Entity
    Repo --> Enums
    Repo --> H2[(H2 Database)]

    GlobalEx[com.example.taskmanager.exception.GlobalExceptionHandler] -.捕捉.-> Ex
    Controller -.捕捉.-> GlobalEx

    classDef presentation fill:#e1f5fe,stroke:#0288d1,stroke-width:1px;
    classDef business fill:#e8f5e9,stroke:#388e3c,stroke-width:1px;
    classDef data fill:#fff3e0,stroke:#f57c00,stroke-width:1px;
    classDef domain fill:#f3e5f5,stroke:#7b1fa2,stroke-width:1px;
    classDef exception fill:#ffebee,stroke:#d32f2f,stroke-width:1px;

    class Controller,GlobalEx presentation;
    class ServiceIF,ServiceImpl business;
    class Repo,H2 data;
    class DTO,Entity,Enums domain;
    class Ex exception;
```

---

## 3. データベース物理設計

### 3.1 データベース構成
本アプリケーションで使用するデータベースの物理接続構成およびJPA設定は以下のとおりである。

| 項目 | 設定値 | 根拠・補足 |
|------|--------|------------|
| DBMS | H2 Database | 組み込みファイルモード（`pom.xml` はバージョン未指定で、Spring Boot の管理バージョンを使用） |
| JDBC URL | `jdbc:h2:file:./data/taskdb` | アプリケーション実行ディレクトリ配下の `data/taskdb.mv.db` に永続化 |
| ドライバクラス | `org.h2.Driver` | `spring.datasource.driverClassName` |
| ユーザー名 | `sa` | `spring.datasource.username` |
| パスワード | `（空）` | `spring.datasource.password` |
| 方言（Dialect） | `org.hibernate.dialect.H2Dialect` | `spring.jpa.database-platform` |
| スキーマ自動生成 | `update` | `spring.jpa.hibernate.ddl-auto=update`（起動時にテーブル構造を自動同期） |
| H2コンソール有効化 | `true` | `spring.h2.console.enabled=true`（URL: `/h2-console`） |
| 初期データ投入 | `data.sql` | `spring.jpa.defer-datasource-initialization=true` によりテーブル作成後に実行 |

### 3.2 テーブル物理設計

#### 3.2.1 task テーブル

##### テーブル基本情報
| 項目 | 内容 |
|------|------|
| 物理テーブル名 | `task` |
| 論理テーブル名 | タスク |
| 説明 | システム内で管理されるタスクの属性・進捗状況・優先度・期限および監査情報を保持するテーブル |
| 主キー | `id`（BIGINT IDENTITY） |
| 外部キー | なし |

##### カラム物理定義
`Task.java` のJPAアノテーション定義に基づく物理カラム定義を以下に示す。

| カラム物理名 | カラム論理名 | JPAマッピング型 | DB物理データ型 | 桁数/長さ | NULL | 初期値/デフォルト値 | PK | 説明 |
|--------------|--------------|-----------------|----------------|-----------|------|---------------------|----|------|
| `id` | タスクID | `Long` | `BIGINT` | - | NO | 自動採番（IDENTITY） | ○ | 主キー（自動連番） |
| `title` | タイトル | `String` | `VARCHAR(200)` | 200 | NO | - | - | タスクの名称・要約 |
| `description` | 説明 | `String` | `TEXT` / `CLOB` | - | YES | - | - | タスクの詳細内容（`columnDefinition = "TEXT"`） |
| `status` | ステータス | `TaskStatus` (String) | `VARCHAR(20)` | 20 | NO | `TODO`（エンティティ初期値） | - | 進捗区分（`TODO`, `IN_PROGRESS`, `ON_HOLD`, `DONE`） |
| `priority` | 優先度 | `TaskPriority` (String) | `VARCHAR(20)` | 20 | NO | `MEDIUM`（エンティティ初期値） | - | 優先度区分（`HIGH`, `MEDIUM`, `LOW`） |
| `due_date` | 期限 | `LocalDate` | `DATE` | - | YES | - | - | タスク完了目標日 |
| `created_at` | 作成日時 | `LocalDateTime` | `TIMESTAMP` | - | NO | Hibernate `@CreationTimestamp` | - | レコード作成日時（更新不可） |
| `updated_at` | 更新日時 | `LocalDateTime` | `TIMESTAMP` | - | NO | Hibernate `@UpdateTimestamp` | - | レコード最終更新日時 |

##### インデックス設計
| 対象カラム | ユニーク | 用途・備考 |
|------------|----------|------------|
| `id` | ○ | 主キー制約。明示的なインデックス定義（`@Index` など）はエンティティに存在しない |

##### DDL定義（エンティティ定義に基づく論理的な相当形）
`ddl-auto=update` によりHibernateが生成するため、実際のDDLの文言・制約名・型の細部は実行環境により異なる。
```sql
CREATE TABLE task (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    status VARCHAR(20) NOT NULL,
    priority VARCHAR(20) NOT NULL,
    due_date DATE,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    PRIMARY KEY (id)
);
```

### 3.3 マイグレーション管理
本アプリケーションでは、FlywayやLiquibaseなどの専用マイグレーションツールは導入しておらず、Spring Bootの標準機能（JPA DDL-AutoおよびSQLスクリプト初期化）によってスキーマ管理と初期データ投入を行っている。

1. **テーブルスキーマ同期**:
   - `spring.jpa.hibernate.ddl-auto=update` により、エンティティ `Task.java` の構造定義に基づき起動時にテーブル作成およびカラム追加の更新が実行される。
2. **初期データ投入（`data.sql`）**:
   - `spring.jpa.defer-datasource-initialization=true` が設定されており、Hibernateによるテーブル自動作成完了後に `src/main/resources/data.sql` が実行され、5件の初期サンプルデータ（`IN_PROGRESS`, `DONE`, `TODO`, `ON_HOLD`, `TODO`）が投入される。

---

## 4. クラス設計

### 4.1 クラス図
本アプリケーションを構成する主要Javaクラス・インターフェースの関連図を以下に示す。

```mermaid
classDiagram
    class TaskManagerApplication {
        +main(String[] args)$ void
    }

    class HomeController {
        +home() String
    }

    class TaskController {
        -TaskService taskService
        +listTasks(Model model) String
        +showTask(Long id, Model model) String
        +createTaskForm(Model model) String
        +createTask(TaskDto taskDto, BindingResult result, Model model, RedirectAttributes redirectAttributes) String
        +editTaskForm(Long id, Model model) String
        +updateTask(Long id, TaskDto taskDto, BindingResult result, Model model, RedirectAttributes redirectAttributes) String
        +deleteTask(Long id, RedirectAttributes redirectAttributes) String
    }

    class TaskService {
        <<interface>>
        +findAll() List~Task~
        +findById(Long id) Task
        +save(TaskDto taskDto) Task
        +update(Long id, TaskDto taskDto) Task
        +deleteById(Long id) void
    }

    class TaskServiceImpl {
        -TaskRepository taskRepository
        +findAll() List~Task~
        +findById(Long id) Task
        +save(TaskDto taskDto) Task
        +update(Long id, TaskDto taskDto) Task
        +deleteById(Long id) void
    }

    class TaskRepository {
        <<interface>>
        +findAllByOrderByCreatedAtDesc() List~Task~
        +findByStatus(TaskStatus status) List~Task~
    }

    class Task {
        -Long id
        -String title
        -String description
        -TaskStatus status
        -TaskPriority priority
        -LocalDate dueDate
        -LocalDateTime createdAt
        -LocalDateTime updatedAt
    }

    class TaskDto {
        -String title
        -String description
        -String status
        -String priority
        -LocalDate dueDate
    }

    class TaskStatus {
        <<enumeration>>
        TODO
        IN_PROGRESS
        ON_HOLD
        DONE
        -String displayName
        +getDisplayName() String
    }

    class TaskPriority {
        <<enumeration>>
        HIGH
        MEDIUM
        LOW
        -String displayName
        +getDisplayName() String
    }

    class TaskNotFoundException {
        +TaskNotFoundException(String message)
    }

    class GlobalExceptionHandler {
        +handleTaskNotFound(TaskNotFoundException ex, Model model) String
        +handleGenericException(Exception ex, Model model) String
    }

    TaskController --> TaskService : 依存
    TaskController ..> TaskDto : 参照
    TaskController ..> Task : 参照
    TaskController ..> TaskStatus : 参照
    TaskController ..> TaskPriority : 参照

    TaskService <|.. TaskServiceImpl : 実装
    TaskServiceImpl --> TaskRepository : 依存
    TaskServiceImpl ..> TaskNotFoundException : 生成・送出
    TaskServiceImpl ..> TaskDto : 参照
    TaskServiceImpl ..> Task : 参照・操作
    TaskServiceImpl ..> TaskStatus : 参照
    TaskServiceImpl ..> TaskPriority : 参照

    TaskRepository ..> Task : 操作
    Task --> TaskStatus : 保持
    Task --> TaskPriority : 保持

    GlobalExceptionHandler ..> TaskNotFoundException : 捕捉
```

### 4.2 クラス詳細設計

#### 4.2.1 TaskManagerApplication
- **パッケージ**: `com.example.taskmanager`
- **クラス種別**: クラス（起動エントリーポイント）
- **アノテーション**: `@SpringBootApplication`
- **責務**: Spring Boot アプリケーションの起動処理（`SpringApplication.run`）を行う。

| メソッド名 | 可視性 | 引数 | 戻り値 | 処理内容 |
|------------|--------|------|--------|----------|
| `main` | `public static` | `String[] args` | `void` | `SpringApplication.run(TaskManagerApplication.class, args)` を呼び出し、Spring コンテキストを初期化・起動する。 |

#### 4.2.2 HomeController
- **パッケージ**: `com.example.taskmanager.controller`
- **クラス種別**: コントローラークラス
- **アノテーション**: `@Controller`
- **責務**: アプリケーションのルートURL（`/`）へのHTTP GETリクエストを受け付け、タスク一覧エンドポイント（`/tasks`）へリダイレクトする。

| メソッド名 | HTTPマッピング | 引数 | 戻り値 | 処理内容 |
|------------|----------------|------|--------|----------|
| `home` | `@GetMapping("/")` | なし | `String` | `"redirect:/tasks"` を返却して一覧画面へリダイレクトする。 |

#### 4.2.3 TaskController
- **パッケージ**: `com.example.taskmanager.controller`
- **クラス種別**: コントローラークラス
- **アノテーション**: `@Controller`, `@RequestMapping("/tasks")`, `@RequiredArgsConstructor`
- **インジェクション**: `private final TaskService taskService`（Lombokコンストラクタインジェクション）
- **責務**: タスクのCRUD（一覧、詳細、作成、編集、削除）に関するHTTPリクエストを受け付け、Serviceの呼び出しとThymeleafテンプレートへのModel設定およびリダイレクトを行う。

| メソッド名 | HTTPマッピング | 引数 | 戻り値 | 処理概要 |
|------------|----------------|------|--------|----------|
| `listTasks` | `@GetMapping` | `Model model` | `String` | `taskService.findAll()` で全タスクを取得し、`Collectors.groupingBy(Task::getStatus)` でステータス別にグルーピングしたMap（`tasksByStatus`）と全ステータス配列（`statuses`）をModelに設定して `"task/list"` を返す。 |
| `showTask` | `@GetMapping("/{id}")` | `@PathVariable Long id, Model model` | `String` | `taskService.findById(id)` でタスクを取得し、Model（`task`）に設定して `"task/detail"` を返す。 |
| `createTaskForm` | `@GetMapping("/new")` | `Model model` | `String` | 新規 `TaskDto` インスタンス（`taskDto`）、全ステータス（`statuses`）、全優先度（`priorities`）をModelに設定して `"task/create"` を返す。 |
| `createTask` | `@PostMapping` | `@Valid @ModelAttribute TaskDto taskDto, BindingResult result, Model model, RedirectAttributes redirectAttributes` | `String` | 入力エラー（`result.hasErrors()`）がある場合は `statuses`, `priorities` をModelに再設定して `"task/create"` を返す。正常時は `taskService.save(taskDto)` を実行し、FlashAttribute `message` に「タスクを作成しました」を設定して `"redirect:/tasks"` を返す。 |
| `editTaskForm` | `@GetMapping("/{id}/edit")` | `@PathVariable Long id, Model model` | `String` | `taskService.findById(id)` でタスクを取得し、エンティティから `TaskDto` を生成して `taskDto`, `taskId`, `statuses`, `priorities` をModelに設定して `"task/edit"` を返す。 |
| `updateTask` | `@PostMapping("/{id}")` | `@PathVariable Long id, @Valid @ModelAttribute TaskDto taskDto, BindingResult result, Model model, RedirectAttributes redirectAttributes` | `String` | 入力エラー時は `taskId`, `statuses`, `priorities` を再設定して `"task/edit"` を返す。正常時は `taskService.update(id, taskDto)` を実行し、FlashAttribute `message` に「タスクを更新しました」を設定して `"redirect:/tasks/" + id` を返す。 |
| `deleteTask` | `@PostMapping("/{id}/delete")` | `@PathVariable Long id, RedirectAttributes redirectAttributes` | `String` | `taskService.deleteById(id)` を実行し、FlashAttribute `message` に「タスクを削除しました」を設定して `"redirect:/tasks"` を返す。 |

#### 4.2.4 TaskService
- **パッケージ**: `com.example.taskmanager.service`
- **クラス種別**: インターフェース
- **責務**: タスク管理機能のビジネスロジック仕様を定義する。

| メソッドシグネチャ | 戻り値 | 処理概要 |
|--------------------|--------|----------|
| `List<Task> findAll()` | `List<Task>` | 作成日時の降順で登録されている全タスクを取得する。 |
| `Task findById(Long id)` | `Task` | 指定されたIDのタスクを取得する。存在しない場合は例外を送出する。 |
| `Task save(TaskDto taskDto)` | `Task` | DTOの入力情報から新規タスクを生成して永続化する。 |
| `Task update(Long id, TaskDto taskDto)` | `Task` | 指定IDの既存タスクを取得し、DTOの内容で更新して永続化する。 |
| `void deleteById(Long id)` | `void` | 指定IDのタスクを削除する。 |

#### 4.2.5 TaskServiceImpl
- **パッケージ**: `com.example.taskmanager.service.impl`
- **クラス種別**: サービス実装クラス
- **アノテーション**: `@Service`, `@RequiredArgsConstructor`, `@Transactional`
- **インジェクション**: `private final TaskRepository taskRepository`
- **責務**: `TaskService` インターフェースを実装し、データベーストランザクション管理下でリポジトリ呼び出しとエンティティ変換を行う。

| メソッド名 | トランザクション | 引数 | 戻り値 | 詳細処理ロジック |
|------------|------------------|------|--------|------------------|
| `findAll` | `@Transactional(readOnly = true)` | なし | `List<Task>` | `taskRepository.findAllByOrderByCreatedAtDesc()` を呼び出して全タスクを返す。 |
| `findById` | `@Transactional(readOnly = true)` | `Long id` | `Task` | `taskRepository.findById(id)` を実行し、存在しない場合は `new TaskNotFoundException("タスクが見つかりません: ID=" + id)` をスローする。 |
| `save` | クラスレベル `@Transactional`（更新） | `TaskDto taskDto` | `Task` | 新規 `Task` インスタンスを生成し、`title`, `description`, `TaskStatus.valueOf(taskDto.getStatus())`, `TaskPriority.valueOf(taskDto.getPriority())`, `dueDate` を設定して `taskRepository.save(task)` の結果を返す。 |
| `update` | クラスレベル `@Transactional`（更新） | `Long id, TaskDto taskDto` | `Task` | `findById(id)` で対象エンティティを取得後、各フィールドをDTO値（Enum変換含む）で上書きし、`taskRepository.save(task)` の結果を返す。 |
| `deleteById` | クラスレベル `@Transactional`（更新） | `Long id` | `void` | `findById(id)` で対象エンティティを取得後、`taskRepository.delete(task)` を実行して削除する。 |

#### 4.2.6 TaskRepository
- **パッケージ**: `com.example.taskmanager.repository`
- **クラス種別**: リポジトリインターフェース
- **アノテーション**: `@Repository`
- **継承関係**: `JpaRepository<Task, Long>` を継承
- **責務**: `task` テーブルに対するCRUD操作および派生クエリメソッドを提供する。

| メソッドシグネチャ | 戻り値 | 処理内容・生成SQL概要 |
|--------------------|--------|------------------------|
| `findAllByOrderByCreatedAtDesc()` | `List<Task>` | `SELECT t FROM Task t ORDER BY t.createdAt DESC`（全タスクを作成日時降順で取得） |
| `findByStatus(TaskStatus status)` | `List<Task>` | `SELECT t FROM Task t WHERE t.status = :status`（指定ステータスのタスクを取得。現状Controllerからの直接呼出箇所なし） |

#### 4.2.7 Task
- **パッケージ**: `com.example.taskmanager.entity`
- **クラス種別**: JPAエンティティクラス
- **アノテーション**: `@Entity`, `@Table(name = "task")`, `@Data`, `@NoArgsConstructor`, `@AllArgsConstructor`
- **責務**: データベースの `task` テーブルのレコードをマッピングするドメインモデル。

| フィールド名 | 型 | アノテーション | 説明・初期値 |
|--------------|-----|----------------|--------------|
| `id` | `Long` | `@Id`, `@GeneratedValue(strategy = GenerationType.IDENTITY)` | タスクID（主キー） |
| `title` | `String` | `@Column(nullable = false, length = 200)` | タスクタイトル |
| `description` | `String` | `@Column(columnDefinition = "TEXT")` | タスク説明 |
| `status` | `TaskStatus` | `@Enumerated(EnumType.STRING)`, `@Column(nullable = false, length = 20)` | ステータス（初期値: `TaskStatus.TODO`） |
| `priority` | `TaskPriority` | `@Enumerated(EnumType.STRING)`, `@Column(nullable = false, length = 20)` | 優先度（初期値: `TaskPriority.MEDIUM`） |
| `dueDate` | `LocalDate` | `@Column(name = "due_date")` | 期限 |
| `createdAt` | `LocalDateTime` | `@CreationTimestamp`, `@Column(name = "created_at", nullable = false, updatable = false)` | 作成日時（自動設定・更新不可） |
| `updatedAt` | `LocalDateTime` | `@UpdateTimestamp`, `@Column(name = "updated_at", nullable = false)` | 更新日時（自動更新） |

#### 4.2.8 TaskDto
- **パッケージ**: `com.example.taskmanager.dto`
- **クラス種別**: データ転送オブジェクト（Formバインディング用）
- **アノテーション**: `@Data`, `@NoArgsConstructor`, `@AllArgsConstructor`
- **責務**: 作成・編集画面のフォームからPOSTされた値の保持と、Bean Validationアノテーションによる入力検証。

| フィールド名 | 型 | バリデーションアノテーション | エラーメッセージ定義 |
|--------------|-----|------------------------------|----------------------|
| `title` | `String` | `@NotBlank(message = "タイトルは必須です")`<br>`@Size(max = 200, message = "タイトルは200文字以内で入力してください")` | 未入力時: 「タイトルは必須です」<br>201文字以上: 「タイトルは200文字以内で入力してください」 |
| `description` | `String` | `@Size(max = 5000, message = "説明は5000文字以内で入力してください")` | 5001文字以上: 「説明は5000文字以内で入力してください」 |
| `status` | `String` | `@NotBlank(message = "ステータスは必須です")` | 未選択時: 「ステータスは必須です」 |
| `priority` | `String` | `@NotBlank(message = "優先度は必須です")` | 未選択時: 「優先度は必須です」 |
| `dueDate` | `LocalDate` | なし（任意項目） | - |

#### 4.2.9 TaskStatus
- **パッケージ**: `com.example.taskmanager.enums`
- **クラス種別**: 列挙型（Enum）
- **責務**: タスクの進捗ステータス定数および画面表示用名称を定義する。

| 定数名 | 表示名（`displayName`） | 画面上での用途・ヘッダー背景色 |
|--------|--------------------------|--------------------------------|
| `TODO` | `"未着手"` | カンバン第1列（`bg-secondary text-white`） |
| `IN_PROGRESS` | `"進行中"` | カンバン第2列（`bg-primary text-white`） |
| `ON_HOLD` | `"保留"` | カンバン第3列（`bg-warning`） |
| `DONE` | `"完了"` | カンバン第4列（`bg-success text-white`） |

#### 4.2.10 TaskPriority
- **パッケージ**: `com.example.taskmanager.enums`
- **クラス種別**: 列挙型（Enum）
- **責務**: タスクの優先度定数および画面表示用名称を定義する。

| 定数名 | 表示名（`displayName`） | 画面上での用途・バッジ色 |
|--------|--------------------------|--------------------------|
| `HIGH` | `"高"` | 高優先度バッジ（`bg-danger`） |
| `MEDIUM` | `"中"` | 中優先度バッジ（`bg-warning text-dark`） |
| `LOW` | `"低"` | 低優先度バッジ（`bg-info`） |

#### 4.2.11 TaskNotFoundException
- **パッケージ**: `com.example.taskmanager.exception`
- **クラス種別**: カスタム例外クラス
- **継承関係**: `RuntimeException` を継承
- **責務**: 指定されたIDのタスクがデータベース上に存在しない場合に送出される非チェック例外。

| コンストラクタ | 引数 | 処理内容 |
|----------------|------|----------|
| `TaskNotFoundException` | `String message` | `super(message)` を呼び出し、例外メッセージを設定する。 |

#### 4.2.12 GlobalExceptionHandler
- **パッケージ**: `com.example.taskmanager.exception`
- **クラス種別**: 全局例外ハンドラークラス
- **アノテーション**: `@ControllerAdvice`
- **責務**: コントローラー内で発生した未捕捉例外をインターセプトし、Modelへエラーメッセージを設定して適切なエラー画面テンプレートを返却する。

| ハンドラーメソッド | 対象例外アノテーション | 引数 | 戻り値 | 処理内容 |
|--------------------|------------------------|------|--------|----------|
| `handleTaskNotFound` | `@ExceptionHandler(TaskNotFoundException.class)` | `TaskNotFoundException ex, Model model` | `String` | `model.addAttribute("error", ex.getMessage())` を実行し、`"error/404"` を返す。 |
| `handleGenericException` | `@ExceptionHandler(Exception.class)` | `Exception ex, Model model` | `String` | `model.addAttribute("error", "予期しないエラーが発生しました")` を実行し、`"error/500"` を返す。 |

---

## 5. 処理フロー設計

### 5.1 処理フロー一覧
本アプリケーションで実行される処理フローの一覧を以下に示す。業務処理IDは要件定義書および基本設計書と統一している。

| 処理フローID | 業務処理ID | 処理名 | トリガー | 主な関連クラス |
|--------------|------------|--------|----------|----------------|
| FL-01 | BP-08 | ルートリダイレクト処理 | `GET /` | `HomeController` |
| FL-02 | BP-01 | タスク一覧表示処理（カンバン） | `GET /tasks` | `TaskController`, `TaskService`, `TaskRepository` |
| FL-03 | BP-02 | タスク詳細表示処理 | `GET /tasks/{id}` | `TaskController`, `TaskService`, `TaskRepository` |
| FL-04 | BP-03 | タスク作成画面表示処理 | `GET /tasks/new` | `TaskController` |
| FL-05 | BP-04 | タスク新規作成・保存処理 | `POST /tasks` | `TaskController`, `TaskService`, `TaskRepository` |
| FL-06 | BP-05 | タスク編集画面表示処理 | `GET /tasks/{id}/edit` | `TaskController`, `TaskService`, `TaskRepository` |
| FL-07 | BP-06 | タスク更新処理 | `POST /tasks/{id}` | `TaskController`, `TaskService`, `TaskRepository` |
| FL-08 | BP-07 | タスク削除処理 | `POST /tasks/{id}/delete` | `TaskController`, `TaskService`, `TaskRepository` |
| FL-09 | CM-01 | 存在しないタスク取得時の404エラー処理 | `GET /tasks/{id}` 等（存在しないID） | `TaskServiceImpl`, `GlobalExceptionHandler` |
| FL-10 | CM-01 | 予期しないシステム例外時の500エラー処理 | 任意のリクエスト中の実行時例外 | `GlobalExceptionHandler` |

### 5.2 処理フロー詳細

#### 5.2.1 ルートリダイレクト処理（FL-01 / BP-08）
- **事前条件**: なし
- **事後条件**: HTTP 302 リダイレクト応答により `/tasks` へ遷移する。

```mermaid
sequenceDiagram
    autonumber
    actor User as ユーザー / ブラウザ
    participant HomeCtrl as HomeController

    User->>HomeCtrl: GET /
    Note over HomeCtrl: home() 実行
    HomeCtrl-->>User: HTTP 302 Found (Location: /tasks)
```

#### 5.2.2 タスク一覧表示処理（FL-02 / BP-01）
- **事前条件**: なし
- **事後条件**: 全タスクが取得され、ステータス別（`TODO`, `IN_PROGRESS`, `ON_HOLD`, `DONE`）にグルーピングされてカンバンボード形式で描画される。

```mermaid
sequenceDiagram
    autonumber
    actor User as ユーザー / ブラウザ
    participant Ctrl as TaskController
    participant Svc as TaskServiceImpl
    participant Repo as TaskRepository
    participant DB as H2 Database
    participant View as Thymeleaf (task/list)

    User->>Ctrl: GET /tasks
    Ctrl->>Svc: findAll()
    Note over Svc: @Transactional(readOnly=true)
    Svc->>Repo: findAllByOrderByCreatedAtDesc()
    Repo->>DB: SELECT * FROM task ORDER BY created_at DESC
    DB-->>Repo: List~Task~ レコード一覧
    Repo-->>Svc: List~Task~
    Svc-->>Ctrl: List~Task~
    Note over Ctrl: tasks.stream().collect(groupingBy(Task::getStatus))
    Ctrl->>Ctrl: model.addAttribute(tasksByStatus, map)
    Ctrl->>Ctrl: model.addAttribute(statuses, TaskStatus.values())
    Ctrl->>View: テンプレート描画 ("task/list")
    View-->>User: HTML レスポンス（カンバンボード）
```

#### 5.2.3 タスク詳細表示処理（FL-03 / BP-02）
- **事前条件**: 表示対象のタスクID（`Long`）が存在すること。
- **事後条件**: 指定タスクの情報（タイトル、説明、ステータス、優先度、期限、作成日時、更新日時）が詳細画面に表示される。

```mermaid
sequenceDiagram
    autonumber
    actor User as ユーザー / ブラウザ
    participant Ctrl as TaskController
    participant Svc as TaskServiceImpl
    participant Repo as TaskRepository
    participant DB as H2 Database
    participant View as Thymeleaf (task/detail)

    User->>Ctrl: GET /tasks/{id}
    Ctrl->>Svc: findById(id)
    Note over Svc: @Transactional(readOnly=true)
    Svc->>Repo: findById(id)
    Repo->>DB: SELECT * FROM task WHERE id = ?
    DB-->>Repo: Optional~Task~
    alt タスク存在
        Repo-->>Svc: Optional.of(Task)
        Svc-->>Ctrl: Task
        Ctrl->>Ctrl: model.addAttribute(task, task)
        Ctrl->>View: テンプレート描画 ("task/detail")
        View-->>User: HTML レスポンス（タスク詳細画面）
    else タスク非存在
        Repo-->>Svc: Optional.empty()
        Svc-->>Ctrl: throw TaskNotFoundException
        Note over Ctrl: GlobalExceptionHandler に委譲
    end
```

#### 5.2.4 タスク新規作成・保存処理（FL-04, FL-05 / BP-03, BP-04）
- **事前条件**: 利用者が新規作成フォーム（`GET /tasks/new`）を開き、入力を行って送信すること。
- **事後条件**: 正常時、データベースに新規タスクがINSERTされ、フラッシュメッセージ付きで一覧画面へリダイレクトされる。入力エラー時は作成フォームが再表示される。

```mermaid
sequenceDiagram
    autonumber
    actor User as ユーザー / ブラウザ
    participant Ctrl as TaskController
    participant Svc as TaskServiceImpl
    participant Repo as TaskRepository
    participant DB as H2 Database
    participant View as Thymeleaf (task/create)

    opt 作成画面表示 (BP-03)
        User->>Ctrl: GET /tasks/new
        Ctrl->>Ctrl: model.addAttribute(taskDto, new TaskDto())
        Ctrl->>Ctrl: model.addAttribute(statuses, TaskStatus.values())
        Ctrl->>Ctrl: model.addAttribute(priorities, TaskPriority.values())
        Ctrl->>View: テンプレート描画 ("task/create")
        View-->>User: HTML レスポンス（作成フォーム）
    end

    User->>Ctrl: POST /tasks (form data)
    Note over Ctrl: @Valid による TaskDto 入力検証
    alt 入力検証エラーあり (result.hasErrors)
        Ctrl->>Ctrl: model.addAttribute(statuses, TaskStatus.values())
        Ctrl->>Ctrl: model.addAttribute(priorities, TaskPriority.values())
        Ctrl->>View: テンプレート再描画 ("task/create")
        View-->>User: HTML レスポンス（エラーメッセージ表示）
    else 入力検証正常
        Ctrl->>Svc: save(taskDto)
        Note over Svc: @Transactional 開始
        Note over Svc: Task インスタンス生成および Enum.valueOf 設定
        Svc->>Repo: save(task)
        Repo->>DB: INSERT INTO task (...) VALUES (...)
        DB-->>Repo: 永続化済み Task (ID採番)
        Repo-->>Svc: Task
        Note over Svc: トランザクションコミット
        Svc-->>Ctrl: Task
        Ctrl->>Ctrl: redirectAttributes.addFlashAttribute(message, "タスクを作成しました")
        Ctrl-->>User: HTTP 302 Found (Location: /tasks)
        User->>Ctrl: GET /tasks
        Ctrl-->>User: HTML レスポンス（一覧画面・フラッシュメッセージ表示）
    end
```

#### 5.2.5 タスク編集・更新処理（FL-06, FL-07 / BP-05, BP-06）
- **事前条件**: 対象IDのタスクが存在すること。
- **事後条件**: 正常時、データベース上のタスクレコードがUPDATEされ、フラッシュメッセージ付きで詳細画面へリダイレクトされる。

```mermaid
sequenceDiagram
    autonumber
    actor User as ユーザー / ブラウザ
    participant Ctrl as TaskController
    participant Svc as TaskServiceImpl
    participant Repo as TaskRepository
    participant DB as H2 Database
    participant View as Thymeleaf (task/edit)

    opt 編集画面表示 (BP-05)
        User->>Ctrl: GET /tasks/{id}/edit
        Ctrl->>Svc: findById(id)
        Svc->>Repo: findById(id)
        Repo->>DB: SELECT * FROM task WHERE id = ?
        DB-->>Repo: Optional~Task~
        Repo-->>Svc: Task
        Svc-->>Ctrl: Task
        Note over Ctrl: Task エンティティから TaskDto へのデータ転記
        Ctrl->>Ctrl: model.addAttribute(taskDto, taskDto)
        Ctrl->>Ctrl: model.addAttribute(taskId, id)
        Ctrl->>Ctrl: model.addAttribute(statuses, TaskStatus.values())
        Ctrl->>Ctrl: model.addAttribute(priorities, TaskPriority.values())
        Ctrl->>View: テンプレート描画 ("task/edit")
        View-->>User: HTML レスポンス（編集フォーム）
    end

    User->>Ctrl: POST /tasks/{id} (form data)
    Note over Ctrl: @Valid による TaskDto 入力検証
    alt 入力検証エラーあり (result.hasErrors)
        Ctrl->>Ctrl: model.addAttribute(taskId, id)
        Ctrl->>Ctrl: model.addAttribute(statuses, TaskStatus.values())
        Ctrl->>Ctrl: model.addAttribute(priorities, TaskPriority.values())
        Ctrl->>View: テンプレート再描画 ("task/edit")
        View-->>User: HTML レスポンス（エラーメッセージ表示）
    else 入力検証正常
        Ctrl->>Svc: update(id, taskDto)
        Note over Svc: @Transactional 開始
        Svc->>Svc: findById(id)
        Svc->>Repo: findById(id)
        Repo->>DB: SELECT * FROM task WHERE id = ?
        DB-->>Repo: Task
        Repo-->>Svc: Task
        Note over Svc: 各フィールド上書き (Enum.valueOf 含む)
        Svc->>Repo: save(task)
        Repo->>DB: UPDATE task SET ... WHERE id = ?
        DB-->>Repo: 更新済み Task
        Repo-->>Svc: Task
        Note over Svc: トランザクションコミット
        Svc-->>Ctrl: Task
        Ctrl->>Ctrl: redirectAttributes.addFlashAttribute(message, "タスクを更新しました")
        Ctrl-->>User: HTTP 302 Found (Location: /tasks/{id})
        User->>Ctrl: GET /tasks/{id}
        Ctrl-->>User: HTML レスポンス（詳細画面・フラッシュメッセージ表示）
    end
```

#### 5.2.6 タスク削除処理（FL-08 / BP-07）
- **事前条件**: 対象IDのタスクが存在すること。ブラウザ上の確認ダイアログで「OK」が選択されていること。
- **事後条件**: データベースから対象レコードがDELETEされ、フラッシュメッセージ付きで一覧画面へリダイレクトされる。

```mermaid
sequenceDiagram
    autonumber
    actor User as ユーザー / ブラウザ
    participant Ctrl as TaskController
    participant Svc as TaskServiceImpl
    participant Repo as TaskRepository
    participant DB as H2 Database

    User->>Ctrl: POST /tasks/{id}/delete
    Ctrl->>Svc: deleteById(id)
    Note over Svc: @Transactional 開始
    Svc->>Svc: findById(id)
    Svc->>Repo: findById(id)
    Repo->>DB: SELECT * FROM task WHERE id = ?
    DB-->>Repo: Task
    Repo-->>Svc: Task
    Svc->>Repo: delete(task)
    Repo->>DB: DELETE FROM task WHERE id = ?
    DB-->>Repo: 削除完了
    Repo-->>Svc: void
    Note over Svc: トランザクションコミット
    Svc-->>Ctrl: void
    Ctrl->>Ctrl: redirectAttributes.addFlashAttribute(message, "タスクを削除しました")
    Ctrl-->>User: HTTP 302 Found (Location: /tasks)
    User->>Ctrl: GET /tasks
    Ctrl-->>User: HTML レスポンス（一覧画面・フラッシュメッセージ表示）
```

#### 5.2.7 例外発生・エラー画面表示処理（FL-09, FL-10 / CM-01）
- **事前条件**: 存在しないIDへのアクセスまたはシステム内部での例外発生。
- **事後条件**: `GlobalExceptionHandler` が例外を捕捉し、エラーメッセージをModelに格納して専用のエラー画面を返却する。

```mermaid
sequenceDiagram
    autonumber
    actor User as ユーザー / ブラウザ
    participant Ctrl as TaskController
    participant Svc as TaskServiceImpl
    participant ExHandler as GlobalExceptionHandler
    participant View404 as Thymeleaf (error/404)
    participant View500 as Thymeleaf (error/500)

    alt TaskNotFoundException 発生時 (FL-09)
        User->>Ctrl: GET /tasks/999
        Ctrl->>Svc: findById(999)
        Svc-->>Ctrl: throw TaskNotFoundException
        Ctrl-->>ExHandler: 例外伝播
        ExHandler->>ExHandler: handleTaskNotFound(ex, model)
        ExHandler->>ExHandler: model.addAttribute(error, ex.getMessage())
        ExHandler->>View404: テンプレート描画 ("error/404")
        View404-->>User: HTML レスポンス (404 画面)
    else その他一般例外発生時 (FL-10)
        User->>Ctrl: 任意のリクエスト
        Ctrl-->>ExHandler: throw Exception
        ExHandler->>ExHandler: handleGenericException(ex, model)
        ExHandler->>ExHandler: model.addAttribute(error, "予期しないエラーが発生しました")
        ExHandler->>View500: テンプレート描画 ("error/500")
        View500-->>User: HTML レスポンス (500 画面)
    end
```

---

## 6. API実装設計

### 6.1 エンドポイント実装
本アプリケーションが提供する全8エンドポイントの実装仕様を以下に定義する。エンドポイントIDは基本設計書と統一している。

| エンドポイントID | メソッド | パス | 処理概要 | コントローラー / メソッド | 返却ビュー / 遷移先 |
|------------------|----------|------|----------|--------------------------|---------------------|
| API001 | GET | `/` | ルートパスから一覧へのリダイレクト | `HomeController#home` | `redirect:/tasks` |
| API002 | GET | `/tasks` | タスク一覧画面（カンバン）表示 | `TaskController#listTasks` | `task/list` |
| API003 | GET | `/tasks/{id}` | タスク詳細画面表示 | `TaskController#showTask` | `task/detail` |
| API004 | GET | `/tasks/new` | タスク新規作成画面表示 | `TaskController#createTaskForm` | `task/create` |
| API005 | POST | `/tasks` | タスク新規作成処理 | `TaskController#createTask` | 成功: `redirect:/tasks`<br>エラー: `task/create` |
| API006 | GET | `/tasks/{id}/edit` | タスク編集画面表示 | `TaskController#editTaskForm` | `task/edit` |
| API007 | POST | `/tasks/{id}` | タスク更新処理 | `TaskController#updateTask` | 成功: `redirect:/tasks/{id}`<br>エラー: `task/edit` |
| API008 | POST | `/tasks/{id}/delete` | タスク削除処理 | `TaskController#deleteTask` | `redirect:/tasks` |

#### 6.1.1 API001: ルートリダイレクト (`GET /`)
- **HTTPメソッド / URL**: `GET /`
- **ハンドラー**: `com.example.taskmanager.controller.HomeController#home`
- **リクエスト**: パラメータなし
- **Model設定**: なし
- **レスポンス**: HTTP 302 リダイレクト（`Location: /tasks`）

#### 6.1.2 API002: タスク一覧画面表示 (`GET /tasks`)
- **HTTPメソッド / URL**: `GET /tasks`
- **ハンドラー**: `com.example.taskmanager.controller.TaskController#listTasks(Model model)`
- **リクエスト**: パラメータなし
- **Model属性**:
  - `tasksByStatus`: `Map<TaskStatus, List<Task>>`（ステータスでグループ化したタスク一覧）
  - `statuses`: `TaskStatus[]`（`TaskStatus.values()`: `[TODO, IN_PROGRESS, ON_HOLD, DONE]`）
- **レスポンス**: HTTP 200 OK、テンプレート `task/list.html`

#### 6.1.3 API003: タスク詳細画面表示 (`GET /tasks/{id}`)
- **HTTPメソッド / URL**: `GET /tasks/{id}`
- **ハンドラー**: `com.example.taskmanager.controller.TaskController#showTask(@PathVariable Long id, Model model)`
- **リクエスト**: パス変数 `id`（`Long`）
- **Model属性**:
  - `task`: `Task`（取得したタスクエンティティ）
- **レスポンス**:
  - 正常時: HTTP 200 OK、テンプレート `task/detail.html`
  - 対象ID非存在時: `TaskNotFoundException` 捕捉によりテンプレート `error/404.html`

#### 6.1.4 API004: タスク新規作成画面表示 (`GET /tasks/new`)
- **HTTPメソッド / URL**: `GET /tasks/new`
- **ハンドラー**: `com.example.taskmanager.controller.TaskController#createTaskForm(Model model)`
- **リクエスト**: パラメータなし
- **Model属性**:
  - `taskDto`: `TaskDto`（初期空インスタンス）
  - `statuses`: `TaskStatus[]`（`TaskStatus.values()`）
  - `priorities`: `TaskPriority[]`（`TaskPriority.values()`）
- **レスポンス**: HTTP 200 OK、テンプレート `task/create.html`

#### 6.1.5 API005: タスク新規作成処理 (`POST /tasks`)
- **HTTPメソッド / URL**: `POST /tasks`
- **Content-Type**: `application/x-www-form-urlencoded`
- **ハンドラー**: `com.example.taskmanager.controller.TaskController#createTask(@Valid @ModelAttribute TaskDto taskDto, BindingResult result, Model model, RedirectAttributes redirectAttributes)`
- **リクエストボディ（フォーム項目）**:
  - `title`: `String`（必須、最大200文字）
  - `description`: `String`（任意、最大5000文字）
  - `status`: `String`（必須、`TODO`, `IN_PROGRESS`, `ON_HOLD`, `DONE` のいずれか）
  - `priority`: `String`（必須、`HIGH`, `MEDIUM`, `LOW` のいずれか）
  - `dueDate`: `LocalDate`（任意、`yyyy-MM-dd` 形式）
- **レスポンス**:
  - バリデーション成功時: HTTP 302 リダイレクト（`redirect:/tasks`）、FlashAttribute `message="タスクを作成しました"`
  - バリデーション失敗時: HTTP 200 OK、テンプレート `task/create.html` 再表示（Modelに `statuses`, `priorities` を再設定）

#### 6.1.6 API006: タスク編集画面表示 (`GET /tasks/{id}/edit`)
- **HTTPメソッド / URL**: `GET /tasks/{id}/edit`
- **ハンドラー**: `com.example.taskmanager.controller.TaskController#editTaskForm(@PathVariable Long id, Model model)`
- **リクエスト**: パス変数 `id`（`Long`）
- **Model属性**:
  - `taskDto`: `TaskDto`（既存 `Task` の各値 `title`, `description`, `status.name()`, `priority.name()`, `dueDate` を設定したDTO）
  - `taskId`: `Long`（編集対象のタスクID）
  - `statuses`: `TaskStatus[]`（`TaskStatus.values()`）
  - `priorities`: `TaskPriority[]`（`TaskPriority.values()`）
- **レスポンス**:
  - 正常時: HTTP 200 OK、テンプレート `task/edit.html`
  - 対象ID非存在時: `TaskNotFoundException` 捕捉によりテンプレート `error/404.html`

#### 6.1.7 API007: タスク更新処理 (`POST /tasks/{id}`)
- **HTTPメソッド / URL**: `POST /tasks/{id}`
- **Content-Type**: `application/x-www-form-urlencoded`
- **ハンドラー**: `com.example.taskmanager.controller.TaskController#updateTask(@PathVariable Long id, @Valid @ModelAttribute TaskDto taskDto, BindingResult result, Model model, RedirectAttributes redirectAttributes)`
- **リクエスト**: パス変数 `id`（`Long`）、フォーム項目（`TaskDto`）
- **レスポンス**:
  - バリデーション成功時: HTTP 302 リダイレクト（`redirect:/tasks/{id}`）、FlashAttribute `message="タスクを更新しました"`
  - バリデーション失敗時: HTTP 200 OK、テンプレート `task/edit.html` 再表示（Modelに `taskId`, `statuses`, `priorities` を再設定）
  - 対象ID非存在時: `TaskNotFoundException` 捕捉によりテンプレート `error/404.html`

#### 6.1.8 API008: タスク削除処理 (`POST /tasks/{id}/delete`)
- **HTTPメソッド / URL**: `POST /tasks/{id}/delete`
- **ハンドラー**: `com.example.taskmanager.controller.TaskController#deleteTask(@PathVariable Long id, RedirectAttributes redirectAttributes)`
- **リクエスト**: パス変数 `id`（`Long`）
- **レスポンス**:
  - 正常時: HTTP 302 リダイレクト（`redirect:/tasks`）、FlashAttribute `message="タスクを削除しました"`
  - 対象ID非存在時: `TaskNotFoundException` 捕捉によりテンプレート `error/404.html`

### 6.2 バリデーション設計

#### 6.2.1 DTO入力バリデーション定義
画面からの入力値は `TaskDto` クラスにバインドされ、Jakarta Validation（Hibernate Validator）により検証される。

| 対象フィールド | 検証アノテーション | 検証ルール・条件 | エラーメッセージ |
|----------------|--------------------|------------------|------------------|
| `title` | `@NotBlank(message = "タイトルは必須です")` | null、空文字、空白のみを禁止 | `タイトルは必須です` |
| `title` | `@Size(max = 200, message = "タイトルは200文字以内で入力してください")` | 最大文字数 200 文字 | `タイトルは200文字以内で入力してください` |
| `description` | `@Size(max = 5000, message = "説明は5000文字以内で入力してください")` | 最大文字数 5000 文字（nullおよび空文字は許容） | `説明は5000文字以内で入力してください` |
| `status` | `@NotBlank(message = "ステータスは必須です")` | null、空文字、空白のみを禁止 | `ステータスは必須です` |
| `priority` | `@NotBlank(message = "優先度は必須です")` | null、空文字、空白のみを禁止 | `優先度は必須です` |
| `dueDate` | なし | 形式検証（`yyyy-MM-dd`）。任意入力項目 | 型不一致時はSpring標準の型変換エラーが発生 |

#### 6.2.2 バリデーションエラー処理フローと画面表示
1. コントローラーの引数に `@Valid` を付与し、検証結果を直後の `BindingResult` オブジェクトで受信する。
2. `result.hasErrors()` が `true` の場合、処理を中断しフォーム画面テンプレート（`task/create` または `task/edit`）を返却する。
3. Thymeleaf テンプレート側では以下の式により各フィールドのエラー状態を検知し、Bootstrap 5 のスタイルを適用する。
   - クラス動的付与: `th:classappend="${#fields.hasErrors('フィールド名')} ? 'is-invalid' : ''"`
   - エラーメッセージ描画: `<div class="invalid-feedback" th:if="${#fields.hasErrors('フィールド名')}" th:errors="*{フィールド名}"></div>`

---

## 7. フロントエンド実装設計

### 7.1 コンポーネント設計（Thymeleaf テンプレート設計）
本アプリケーションはサーバーサイドレンダリング（Thymeleaf）を採用しており、共通レイアウトテンプレート（`layout/default.html`）をベースに各画面のフラグメント（`title`, `content`）を差し替えるアーキテクチャとなっている。

#### 7.1.1 共通レイアウト (`layout/default.html`)
- **テンプレートパス**: `templates/layout/default.html`
- **フラグメント定義**: `th:fragment="layout(title, content)"`
- **責務**: HTMLヘッダー、CDNリソース読み込み、ナビゲーションバー、フラッシュメッセージ表示領域、ページコンテンツ差し替え領域、フッターを統括する。
- **読み込み外部CSS/JS**:
  - `https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css`
  - `https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css`
  - `https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js`
  - `@{/css/style.css}`
  - `@{/js/script.js}`
- **フラッシュメッセージ表示仕様**:
  - `th:if="${message}"` 条件により `alert alert-success alert-dismissible fade show` を表示。

#### 7.1.2 SCR-01: タスク一覧画面 (`task/list.html`)
- **テンプレートパス**: `templates/task/list.html`
- **レイアウト適用**: `th:replace="~{layout/default :: layout(~{::title}, ~{::content})}"`
- **画面タイトル**: 「タスク一覧」
- **主要実装ロジック**:
  - **カンバン列ループ**: `th:each="status : ${statuses}"` で4列（`TODO`, `IN_PROGRESS`, `ON_HOLD`, `DONE`）をループ描画。
  - **列ヘッダー装飾**: `th:classappend` でステータスに応じた背景色・アイコンを切り替え。
    - `TODO`: `bg-secondary text-white`, `bi-list-task`
    - `IN_PROGRESS`: `bg-primary text-white`, `bi-arrow-repeat`
    - `ON_HOLD`: `bg-warning`, `bi-pause-circle`
    - `DONE`: `bg-success text-white`, `bi-check-circle`
  - **タスク件数バッジ**: `tasksByStatus.get(status) != null ? tasksByStatus.get(status).size() : 0` で件数を表示。
  - **タスクカードリスト**: `th:each="task : ${tasksByStatus.get(status)}"` で各列のタスクカードを描画。タスクが存在しない場合は `bi-inbox` と「タスクなし」を表示。
  - **説明文の省略表示**: `#strings.length(task.description) > 60 ? #strings.substring(task.description, 0, 60) + '...' : task.description` により、60文字を超える説明を切り詰めて表示。
  - **優先度バッジ**: `HIGH` は `bg-danger`、`MEDIUM` は `bg-warning text-dark`、`LOW` は `bg-info`。
  - **期限フォーマット**: `task.dueDate != null` 時に `#temporals.format(task.dueDate, 'MM/dd')` 形式で表示。
  - **アクションリンク**: 「詳細」（`@{/tasks/{id}(id=${task.id})}`）、「編集」（`@{/tasks/{id}/edit(id=${task.id})}`）。

#### 7.1.3 SCR-02: タスク詳細画面 (`task/detail.html`)
- **テンプレートパス**: `templates/task/detail.html`
- **レイアウト適用**: `th:replace="~{layout/default :: layout(~{::title}, ~{::content})}"`
- **画面タイトル**: 「タスク詳細」
- **主要実装ロジック**:
  - **属性表示**: ステータスバッジ、優先度バッジ、期限（`yyyy年MM月dd日` 形式）、作成日時・更新日時（`yyyy/MM/dd HH:mm:ss` 形式）。
  - **説明文改行保持**: `style="white-space: pre-wrap;"` により改行コードを保持して描画。
  - **アクションボタン**: 「戻る」（`/tasks` へのリンク）、「編集」（`/tasks/{id}/edit` へのリンク）、「削除」フォーム（POST `/tasks/{id}/delete`）。
  - **削除確認ダイアログ**: 削除ボタンにインラインJavaScript `onclick="return confirm('このタスクを削除してもよろしいですか？');"` を実装。

#### 7.1.4 SCR-03: タスク作成画面 (`task/create.html`)
- **テンプレートパス**: `templates/task/create.html`
- **レイアウト適用**: `th:replace="~{layout/default :: layout(~{::title}, ~{::content})}"`
- **画面タイトル**: 「タスク作成」
- **主要実装ロジック**:
  - **フォームバインディング**: `th:action="@{/tasks}" th:object="${taskDto}" method="post"`
  - **入力項目**:
    - `title`: テキスト入力、必須マーク、エラー時に `is-invalid` と `invalid-feedback` を表示。
    - `description`: テキストエリア（rows=5）、エラー時に `is-invalid` と `invalid-feedback` を表示。
    - `status`: セレクトボックス（`statuses` をループ）、必須マーク。
    - `priority`: セレクトボックス（`priorities` をループ）、必須マーク。
    - `dueDate`: 日付入力（`type="date"`）。
  - **ボタン**: 「キャンセル」（`/tasks` へ遷移）、「保存」（submitボタン）。

#### 7.1.5 SCR-04: タスク編集画面 (`task/edit.html`)
- **テンプレートパス**: `templates/task/edit.html`
- **レイアウト適用**: `th:replace="~{layout/default :: layout(~{::title}, ~{::content})}"`
- **画面タイトル**: 「タスク編集」
- **主要実装ロジック**:
  - **フォームバインディング**: `th:action="@{/tasks/{id}(id=${taskId})}" th:object="${taskDto}" method="post"`
  - **入力項目**: 作成画面（SCR-03）と同一のフォーム構造を持ち、既存タスクの値が初期バインドされる。
  - **ヘッダー戻るボタン**: `@{/tasks/{id}(id=${taskId})}`（詳細画面へ戻る）。
  - **下部キャンセルボタン**: `@{/tasks}`（一覧画面へ戻る）。

#### 7.1.6 SCR-05: 404エラー画面 (`error/404.html`)
- **テンプレートパス**: `templates/error/404.html`
- **画面タイトル**: 「404 Not Found」
- **主要要素**: 「404」「ページが見つかりません」見出し、「ホームに戻る」ボタン（`@{/tasks}` へのリンク）。

#### 7.1.7 SCR-06: 500エラー画面 (`error/500.html`)
- **テンプレートパス**: `templates/error/500.html`
- **画面タイトル**: 「500 Internal Server Error」
- **主要要素**: 「500」「サーバーエラー」見出し、「ホームに戻る」ボタン（`@{/tasks}` へのリンク）。

#### 7.1.8 クライアントJavaScript (`static/js/script.js`)
- **ファイルパス**: `src/main/resources/static/js/script.js`
- **実装内容**:
  1. **フラッシュメッセージ自動消去**: `DOMContentLoaded` 時に `.alert-dismissible` クラスを持つ要素を検出し、5000ミリ秒（5秒）後に Bootstrap の `Alert.close()` API で自動フェードアウト消去する。
  2. **削除確認ダイアログ関数**: `function confirmDelete(taskTitle)` が定義されている（※現状 `detail.html` はインラインの `confirm(...)` を直接使用しており、本関数の呼び出し箇所は存在しない）。

#### 7.1.9 カスタムCSSスタイル (`static/css/style.css`)
- **ファイルパス**: `src/main/resources/static/css/style.css`
- **主要スタイル定義**:
  - `body` / `main` / `.footer`: Flexbox による Sticky Footer レイアウト。
  - `.card:hover`: カンバンカードのホバーアニメーション（`translateY(-5px)` および `box-shadow`）。
  - `.card-body::-webkit-scrollbar`: カンバン列のカスタムスクロールバー（幅8px、グレー）。
  - `.alert` (`@keyframes fadeIn`): フラッシュメッセージのフェードインアニメーション。
  - `.card.mb-2` (`@keyframes slideIn`): タスクカードの初期スライドインアニメーション。
  - `@media (max-width: 768px)`: モバイル表示時のカンバン列マージンおよび最大高さ（300px）調整。

### 7.2 状態管理設計

#### 7.2.1 Store構成
**該当なし**
- 本アプリケーションはSpring MVCおよびThymeleafによるサーバーサイドレンダリング型Webアプリケーションであり、クライアントサイドの状態管理ライブラリ（Redux、Pinia、Vuex、Zustand等）は使用していない。

### 7.3 カスタムフック設計
**該当なし**
- 本アプリケーションはReact/Vue等のSPAフレームワークを使用していないため、カスタムフックは存在しない。

---

## 8. エラーハンドリング実装

### 8.1 エラークラス設計
本アプリケーションにおけるエラー処理のクラス構成および処理割り当てを以下に示す。

| 例外クラス名 | 継承元 | 発生条件 / 送出箇所 | ハンドラーメソッド | 遷移先テンプレート | 設定メッセージ |
|--------------|--------|----------------------|--------------------|--------------------|----------------|
| `TaskNotFoundException` | `RuntimeException` | `TaskServiceImpl#findById` にて指定IDが存在しない場合 | `GlobalExceptionHandler#handleTaskNotFound` | `error/404` | `ex.getMessage()`（例: `タスクが見つかりません: ID=999`） |
| `Exception` | `Throwable` | コントローラーまたはサービス内で発生したその他の未捕捉例外全般 | `GlobalExceptionHandler#handleGenericException` | `error/500` | `"予期しないエラーが発生しました"` |

```java
// GlobalExceptionHandler の実装コード概要
@ControllerAdvice
public class GlobalExceptionHandler {
    
    @ExceptionHandler(TaskNotFoundException.class)
    public String handleTaskNotFound(TaskNotFoundException ex, Model model) {
        model.addAttribute("error", ex.getMessage());
        return "error/404";
    }
    
    @ExceptionHandler(Exception.class)
    public String handleGenericException(Exception ex, Model model) {
        model.addAttribute("error", "予期しないエラーが発生しました");
        return "error/500";
    }
}
```

### 8.2 エラーハンドリングミドルウェア
Spring MVCのコントローラーアドバイス機構およびSpring Bootのエラープロパティにより、フレームワーク既定のホワイトラベル画面を抑止しカスタムエラー画面を表示する。

1. **`@ControllerAdvice` による例外捕捉**:
   - Webリクエスト処理中にコントローラーからスローされた例外をグローバルに捕捉し、HTTPレスポンスのビュー名（`error/404` または `error/500`）へマッピングする。
2. **ホワイトラベルエラーページの無効化**:
   - `application.properties` にて `server.error.whitelabel.enabled=false` を設定し、Spring Boot標準の Whitelabel Error Page を無効化している。
   - `server.error.path=/error` を指定している。

---

## 9. ロギング設計

### 9.1 ログレベル定義
`src/main/resources/application.properties` に定義されているパッケージ別ログレベル設定を以下に示す。

| ロガー名 / パッケージ | ログレベル | 設定の目的・出力内容 |
|-----------------------|------------|----------------------|
| `root` | `INFO` | システム全体の標準情報ログを出力 |
| `com.example.taskmanager` | `DEBUG` | アプリケーション固有の処理・デバッグログを出力 |
| `org.springframework.web` | `DEBUG` | Spring MVCのリクエストルーティング・コントローラーマッピング詳細を出力 |
| `org.hibernate.SQL` | `DEBUG` | Hibernateが実行するSQLクエリ文を出力 |
| `org.hibernate.type.descriptor.sql.BasicBinder` | `TRACE` | 実行SQLにバインドされるプレースホルダー（`?`）のパラメータ値を出力 |

### 9.2 ログフォーマット
Spring Boot の標準 Logback フォーマットおよび Hibernate のSQL整形設定に基づきログが出力される。

1. **アプリケーション標準ログフォーマット**:
   ```
   yyyy-MM-dd HH:mm:ss.SSS [スレッド名] ログレベル パッケージ名.クラス名 - メッセージ
   ```
2. **JPA / Hibernate SQLログ整形設定**:
   - `spring.jpa.show-sql=true`: 標準出力にSQLを出力。
   - `spring.jpa.properties.hibernate.format_sql=true`: SQL文を見やすい複数行インデント形式にフォーマット。
   - `spring.jpa.properties.hibernate.use_sql_comments=true`: SQL文内にJPAクエリのコメント情報を付与。

### 9.3 ログ出力方針
- **出力先**: 標準出力（コンソール）
- **運用方針**: 開発環境での容易な動作追跡のため、JPAのSQLバインドパラメータ（`TRACE`）およびWebコントローラーのマッピング（`DEBUG`）を詳細に出力する構成としている。

---

## 10. テスト実装設計

### 10.1 単体テスト方針

#### 10.1.1 テストファイル構成
本アプリケーションの単体テストは、Javaの標準テストフレームワークである JUnit 5（Jupiter）および Mockito、AssertJ を使用して実装する（`pom.xml` の `spring-boot-starter-test`、`spring-boot-starter-webmvc-test`、`spring-boot-starter-data-jpa-test` を利用）。Spring Boot 4 ではテストスライスが技術別のテストスターターに分かれているため、`@WebMvcTest` と `@DataJpaTest` の利用には後者2つが必要となる。

| 対象レイヤ | テストクラス | 主なテスト対象クラス | 使用アノテーション / モック技術 | テスト数 |
|------------|--------------|----------------------|---------------------------------|----------|
| サービス層 | `src/test/java/com/example/taskmanager/service/TaskServiceImplTest.java` | `TaskServiceImpl` | `@ExtendWith(MockitoExtension.class)`, `@Mock TaskRepository`, `@InjectMocks` | 12 |
| コントローラー層 | `src/test/java/com/example/taskmanager/controller/TaskControllerTest.java` | `TaskController`, `HomeController`, `GlobalExceptionHandler` | `@WebMvcTest({TaskController.class, HomeController.class})`, `@MockitoBean TaskService`, `MockMvc` | 16 |
| リポジトリ層 | `src/test/java/com/example/taskmanager/repository/TaskRepositoryTest.java` | `TaskRepository`, `Task` | `@DataJpaTest`, `TestEntityManager` | 6 |
| DTO / バリデーション | `src/test/java/com/example/taskmanager/dto/TaskDtoValidationTest.java` | `TaskDto` | `jakarta.validation.Validator`, `Validation.buildDefaultValidatorFactory()` | 14 |

テストは `mvn test` で実行する。

#### 10.1.2 テストケース設計方針
各クラスに対する単体テストの実装方針を以下のように定める。

1. **Service層（`TaskServiceImpl`）**:
   - `findAll()`: リポジトリが返すタスクリストの整合性を検証する。
   - `findById()`: 存在するIDの場合は該当 `Task` が返却されること、存在しないIDの場合は `TaskNotFoundException` がスローされることを検証する。
   - `save()` / `update()`: DTOの各フィールド値（`String` からの Enum 変換含む）が正しくエンティティに反映され、リポジトリに保存されることを検証する。
   - `deleteById()`: 対象IDが存在する場合にリポジトリの `delete` が呼び出されること、存在しない場合に `TaskNotFoundException` がスローされることを検証する。
2. **Controller層（`TaskController`）**:
   - `MockMvc` を使用し、各HTTPエンドポイント（GET/POST）に対して適切なHTTPステータス、Model属性、返却ビュー名、リダイレクト先URL（`Location` ヘッダー）が設定されることを検証する。
   - バリデーションエラー発生時にフォーム画面へ正しく差し戻されることを検証する。
3. **DTOバリデーション層（`TaskDto`）**:
   - `title` の必須チェック（null、空文字、空白）および最大200文字超過チェック。
   - `description` の最大5000文字超過チェック。
   - `status` および `priority` の必須チェック。
   - 各バリデーションエラー時に期待されるエラーメッセージが設定されることの検証。

### 10.2 結合テスト設計
Spring Boot のコンテキスト全体を起動し、MVCレイヤからサービス、リポジトリ、H2データベースまでの統合動作を検証する。実装は `src/test/java/com/example/taskmanager/TaskIntegrationTest.java`（12テスト）である。

- **テスト構成**: `@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)`、`@AutoConfigureMockMvc`、`@Transactional`。テストごとにロールバックされる。
- **使用するDB**: テストでは `spring.datasource.url` を `jdbc:h2:mem:integrationtest;DB_CLOSE_DELAY=-1`（インメモリ）に上書きする。アプリケーション本来のファイルDB（`./data/taskdb`）は使用せず、テストによるデータの混入を避ける。
- **検証内容**:

| 観点 | テスト内容 |
|------|------------|
| 一覧表示 | 一覧画面にカンバンの4列（未着手、進行中、保留、完了）が描画される |
| 作成フロー | `POST /tasks` で作成したタスクがDBに保存され、一覧画面のHTMLに表示される。入力エラー時は保存されず、エラーメッセージ付きで作成画面が再表示される |
| 詳細表示 | タスクの全項目（タイトル、説明、ステータス、優先度、期限）が詳細画面に描画される |
| 編集画面 | 既存の値がフォームに設定されて描画される |
| 更新フロー | `POST /tasks/{id}` の更新内容がDBに反映され、詳細画面に描画される。入力エラー時は更新されず、編集画面が再表示される |
| 削除フロー | `POST /tasks/{id}/delete` でDBから削除され、一覧に表示されず、詳細表示は404画面になる |
| 例外処理 | 存在しないIDの詳細・編集・更新・削除はいずれも404画面になる。不正なステータス値のPOSTは500画面になる |
| ルート | `/` は `/tasks` へリダイレクトされる |

### 10.3 E2Eテスト設計
**該当なし**
- 本開発スコープではブラウザ自動化（Selenium、Playwright等）によるE2Eテストは対象外とする。画面表示およびフォーム送信の検証は上記 `MockMvc` によるHTMLレンダリング結合テストにてカバーする。
- `data.sql` の初期データ投入は、結合テストでは検証していない。

---

## 11. パフォーマンス最適化

### 11.1 データベース最適化
1. **読み取り専用トランザクションの明示**:
   - `TaskServiceImpl#findAll` および `#findById` において `@Transactional(readOnly = true)` を付与し、Hibernateのフラッシュモード抑止やダーティチェック（変更検知）のオーバーヘッドを削減している。
2. **インデックス利用**:
   - 主キー `id` に対する自動インデックス検索を利用。
3. **ソート済み取得**:
   - `findAllByOrderByCreatedAtDesc` により、全件取得時にDB側で作成日時（`created_at`）降順でソートして取得する。

### 11.2 キャッシュ戦略
1. **Thymeleaf テンプレートキャッシュ**:
   - `spring.thymeleaf.cache=false`（開発時の即時テンプレート再読み込みのため無効化）。
2. **アプリケーションデータキャッシュ**:
   - **該当なし**（データ件数が小規模な個人向けタスク管理アプリのため、RedisやEhcache等の2次キャッシュ機構は導入していない）。

### 11.3 フロントエンド最適化
1. **CDNの活用**:
   - Bootstrap 5.3.0 および Bootstrap Icons 1.10.0 を jsDelivr CDN から読み込むことで、初期ロードの分散とブラウザキャッシュを活用。
2. **CSSアニメーション**:
   - ホバーエフェクト（`transform: translateY(-5px)`）およびカード表示（`fadeIn`, `slideIn`）にCSSトランジション／キーフレームを使用し、GPUアクセラレーションによる軽量な動作を実現。

---

## 12. セキュリティ実装

### 12.1 認証実装
**該当なし**
- 本アプリケーションは単一ユーザーによるローカルまたはデモ環境での利用を想定しており、ログイン認証・セッション管理（Spring Security等）は実装していない。

### 12.2 パスワードハッシュ化
**該当なし**
- ユーザーアカウント管理機能が存在しないため、パスワードハッシュ化（BCrypt等）は該当しない。

### 12.3 入力サニタイゼーションおよび脆弱性対策
1. **クロスサイトスクリプティング（XSS）対策**:
   - Thymeleaf の `th:text` 属性を使用することにより、タスクタイトルや説明文などの動的出力文字列は自動的にHTMLエスケープ処理される（`th:utext` は使用していない）。
2. **SQLインジェクション対策**:
   - データアクセスに Spring Data JPA（Hibernate）を採用しており、プレースホルダーを用いたパラメータバインドクエリが自動生成されるため、SQLインジェクション脆弱性を防止している。
3. **不正入力・文字数制限**:
   - `TaskDto` における Jakarta Bean Validation（`@NotBlank`, `@Size`）により、不正な文字列長や必須項目欠落をサーバーサイドで確実にブロックしている。

---

## 13. 環境設定

### 13.1 環境変数定義
**該当なし**
- 本アプリケーションはすべての接続情報および構成設定を `application.properties` に直接定義しており、外部環境変数の参照設定は現状行われていない。

### 13.2 設定ファイル設計
`src/main/resources/application.properties` に記述された全設定項目の詳細を以下に示す。

| カテゴリ | プロパティキー | 設定値 | 説明 |
|----------|----------------|--------|------|
| アプリケーション | `spring.application.name` | `TaskManager` | アプリケーション名 |
| サーバー | `server.port` | `8080` | HTTPリスニングポート |
| サーバー | `server.servlet.context-path` | `/` | アプリケーションのコンテキストルートパス |
| データソース | `spring.datasource.url` | `jdbc:h2:file:./data/taskdb` | H2データベース接続URL（ファイル永続化モード） |
| データソース | `spring.datasource.driverClassName` | `org.h2.Driver` | H2 JDBCドライバクラス |
| データソース | `spring.datasource.username` | `sa` | DB接続ユーザー名 |
| データソース | `spring.datasource.password` | `（空）` | DB接続パスワード |
| H2コンソール | `spring.h2.console.enabled` | `true` | H2 Webコンソールの有効化 |
| H2コンソール | `spring.h2.console.path` | `/h2-console` | H2 Webコンソールのアクセスパス |
| H2コンソール | `spring.h2.console.settings.web-allow-others` | `false` | 外部ホストからのWebコンソール接続を禁止（ローカル限定） |
| JPA / Hibernate | `spring.jpa.database-platform` | `org.hibernate.dialect.H2Dialect` | H2用Hibernateダイアレクト |
| JPA / Hibernate | `spring.jpa.hibernate.ddl-auto` | `update` | エンティティ定義に基づくテーブル自動更新 |
| JPA / Hibernate | `spring.jpa.show-sql` | `true` | 実行SQLの標準出力表示 |
| JPA / Hibernate | `spring.jpa.properties.hibernate.format_sql` | `true` | 出力SQLのフォーマット整形 |
| JPA / Hibernate | `spring.jpa.properties.hibernate.use_sql_comments` | `true` | 出力SQLへのコメント付与 |
| JPA / Hibernate | `spring.jpa.defer-datasource-initialization` | `true` | JPAテーブル作成完了後に `data.sql` を初期化実行 |
| Thymeleaf | `spring.thymeleaf.cache` | `false` | テンプレートキャッシュの無効化（開発用） |
| Thymeleaf | `spring.thymeleaf.prefix` | `classpath:/templates/` | テンプレート配置先プレフィックス |
| Thymeleaf | `spring.thymeleaf.suffix` | `.html` | テンプレート拡張子サフィックス |
| Thymeleaf | `spring.thymeleaf.mode` | `HTML` | テンプレートパースモード |
| Thymeleaf | `spring.thymeleaf.encoding` | `UTF-8` | テンプレート文字エンコーディング |
| ロギング | `logging.level.root` | `INFO` | ルートロガーのログレベル |
| ロギング | `logging.level.com.example.taskmanager` | `DEBUG` | アプリケーションパッケージのログレベル |
| ロギング | `logging.level.org.springframework.web` | `DEBUG` | Spring Webフレームワークのログレベル |
| ロギング | `logging.level.org.hibernate.SQL` | `DEBUG` | Hibernate SQLクエリのログレベル |
| ロギング | `logging.level.org.hibernate.type.descriptor.sql.BasicBinder` | `TRACE` | SQLバインドパラメータのログレベル |
| MVC日付フォーマット | `spring.mvc.format.date` | `yyyy-MM-dd` | 日付（`LocalDate`）の標準パースフォーマット |
| MVC日付フォーマット | `spring.mvc.format.date-time` | `yyyy-MM-dd HH:mm:ss` | 日時（`LocalDateTime`）の標準パースフォーマット |
| エラー設定 | `server.error.whitelabel.enabled` | `false` | Spring既定ホワイトラベルエラー画面の無効化 |
| エラー設定 | `server.error.path` | `/error` | エラーハンドリングパス |

---

## 14. デプロイメント

### 14.1 ビルド設定
本プロジェクトは Apache Maven を用いてビルドおよびパッケージングを行う。

1. **実行可能JARの生成**:
   - `spring-boot-maven-plugin` により、組み込みTomcatサーバーを含むスタンドアロン実行可能JARが生成される。
   - Lombok は実行時不要なため、プラグインの `excludes` 設定によりJARアーティファクトから除外される。
2. **ビルドコマンド**:
   ```bash
   mvn clean package
   ```
   - 実行後、`target/task-manager-1.0.0.jar` が生成される。
   - `mvn clean package` は `test` フェーズを含むため、`src/test` 配下のテスト（60件）も実行される。
   - テストのみを実行する場合は `mvn test` を使用する。
3. **実行コマンド**:
   ```bash
   # 開発実行
   mvn spring-boot:run

   # JAR直接実行
   java -jar target/task-manager-1.0.0.jar
   ```

### 14.2 Docker設定
**該当なし**
- 本リポジトリには `Dockerfile` や `docker-compose.yml` 等のコンテナ構成ファイルは含まれていない。

---

## 15. 付録

### 15.1 コーディング規約
本アプリケーションの実装で確認できる主なコーディングスタイルを以下に整理する。

| 項目 | 採用規約・特徴 |
|------|----------------|
| パッケージ構成 | レイヤ別パッケージ（`controller`, `service`, `service.impl`, `repository`, `entity`, `dto`, `enums`, `exception`） |
| DI方式 | コンストラクタインジェクション（Lombok `@RequiredArgsConstructor` による `private final` フィールドの自動注入） |
| トランザクション | サービスクラスに `@Transactional` を付与し、参照系メソッドに `@Transactional(readOnly = true)` を明示 |
| DTOバインディング | 画面入力受取に専用の `TaskDto` を使用し、JPAエンティティ（`Task`）と責務を分離 |
| 命名規約 | キャメルケース（クラス名はアッパーキャメル、メソッド・変数名はローワーキャメル）、定数はアッパースネークケース |

### 15.2 Git運用
本リポジトリにおけるGit運用ルールの基本方針を以下に示す。

- **メインブランチ**: `main`（安定版ブランチ）
- **コミットメッセージ**: 変更内容（機能追加・修正・ドキュメント作成）を明確に記述する。
- **除外設定（`.gitignore`）**: `target/`, `.idea/`, `*.iml`, `*.db`（H2ファイルDB）, `logs/` 等のビルド生成物・環境固有ファイルをリポジトリ管理外とする。

### 15.3 レビュー記録
| レビュー日 | レビュアー | レビュー種別 | 結果 / 備考 |
|------------|------------|--------------|-------------|
| 2026-12-18 | IBM Bob | 初版リバースエンジニアリング検証 | ソースコード解析に基づく詳細設計書の作成完了 |
| 2026-12-18 | IBM Bob | 3文書間の整合性確認 | ID（SCR / BP / API / CM）、用語、Mermaid図の構文を確認。第3章のDB物理設計と15.2の記述をコードに合わせて修正 |
| 2026-12-18 | IBM Bob | 単体テスト・結合テストの実装反映 | 10章、2.1、1.4、14.1 をテストの実装内容（60件）に合わせて更新 |

---
