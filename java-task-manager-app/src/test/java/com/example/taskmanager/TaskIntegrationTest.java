package com.example.taskmanager;

import com.example.taskmanager.entity.Task;
import com.example.taskmanager.enums.TaskPriority;
import com.example.taskmanager.enums.TaskStatus;
import com.example.taskmanager.repository.TaskRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * 結合テスト。Spring コンテキスト全体を起動し、Controller から Service、Repository、H2 までを通して検証する。
 * アプリケーション本来のファイルDB（./data/taskdb）を汚さないよう、テストではインメモリDBを使用する。
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = "spring.datasource.url=jdbc:h2:mem:integrationtest;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@Transactional
class TaskIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TaskRepository taskRepository;

    private Task persistTask(String title, TaskStatus status) {
        Task task = new Task();
        task.setTitle(title);
        task.setDescription(title + "の説明");
        task.setStatus(status);
        task.setPriority(TaskPriority.HIGH);
        task.setDueDate(LocalDate.of(2026, 5, 20));
        return taskRepository.saveAndFlush(task);
    }

    private Task findByTitle(String title) {
        return taskRepository.findAll().stream()
                .filter(task -> title.equals(task.getTitle()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("タスクが見つかりません: " + title));
    }

    @Test
    @DisplayName("一覧画面: カンバンの4列（ステータス表示名）が描画される")
    void list_rendersAllStatusColumns() throws Exception {
        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(view().name("task/list"))
                .andExpect(content().string(containsString("タスク一覧")))
                .andExpect(content().string(containsString("未着手")))
                .andExpect(content().string(containsString("進行中")))
                .andExpect(content().string(containsString("保留")))
                .andExpect(content().string(containsString("完了")));
    }

    @Test
    @DisplayName("作成フロー: POST /tasks で作成したタスクが DB に保存され、一覧画面に表示される")
    void createFlow_taskIsPersistedAndShownInList() throws Exception {
        mockMvc.perform(post("/tasks")
                        .param("title", "結合テスト作成タスク")
                        .param("description", "結合テストで作成した説明")
                        .param("status", "IN_PROGRESS")
                        .param("priority", "HIGH")
                        .param("dueDate", "2026-06-30"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tasks"))
                .andExpect(flash().attribute("message", "タスクを作成しました"));

        Task saved = findByTitle("結合テスト作成タスク");
        assertThat(saved.getDescription()).isEqualTo("結合テストで作成した説明");
        assertThat(saved.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(saved.getPriority()).isEqualTo(TaskPriority.HIGH);
        assertThat(saved.getDueDate()).isEqualTo(LocalDate.of(2026, 6, 30));
        assertThat(saved.getCreatedAt()).isNotNull();

        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("結合テスト作成タスク")));
    }

    @Test
    @DisplayName("作成フロー: 入力エラーの場合は保存されず、エラーメッセージ付きで作成画面が再表示される")
    void createFlow_invalidInput_isNotPersisted() throws Exception {
        long before = taskRepository.count();

        mockMvc.perform(post("/tasks")
                        .param("title", "")
                        .param("status", "TODO")
                        .param("priority", "MEDIUM"))
                .andExpect(status().isOk())
                .andExpect(view().name("task/create"))
                .andExpect(model().attributeHasFieldErrors("taskDto", "title"))
                .andExpect(content().string(containsString("タイトルは必須です")));

        assertThat(taskRepository.count()).isEqualTo(before);
    }

    @Test
    @DisplayName("詳細表示: タスクの全項目が詳細画面に描画される")
    void detail_rendersAllFields() throws Exception {
        Task task = persistTask("詳細表示タスク", TaskStatus.ON_HOLD);

        mockMvc.perform(get("/tasks/" + task.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("task/detail"))
                .andExpect(content().string(containsString("詳細表示タスク")))
                .andExpect(content().string(containsString("詳細表示タスクの説明")))
                .andExpect(content().string(containsString("保留")))
                .andExpect(content().string(containsString("高")))
                .andExpect(content().string(containsString("2026年05月20日")));
    }

    @Test
    @DisplayName("編集画面: 既存の値がフォームに設定されて描画される")
    void editForm_rendersCurrentValues() throws Exception {
        Task task = persistTask("編集フォームタスク", TaskStatus.TODO);

        mockMvc.perform(get("/tasks/" + task.getId() + "/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("task/edit"))
                .andExpect(content().string(containsString("編集フォームタスク")))
                .andExpect(content().string(containsString("編集フォームタスクの説明")))
                .andExpect(content().string(containsString("2026-05-20")));
    }

    @Test
    @DisplayName("更新フロー: POST /tasks/{id} で更新した内容が DB に反映され、詳細画面に描画される")
    void updateFlow_changesAreReflectedInDetail() throws Exception {
        Task task = persistTask("更新前タスク", TaskStatus.TODO);

        mockMvc.perform(post("/tasks/" + task.getId())
                        .param("title", "更新後タスク")
                        .param("description", "更新後の説明")
                        .param("status", "DONE")
                        .param("priority", "LOW")
                        .param("dueDate", "2026-07-01"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tasks/" + task.getId()))
                .andExpect(flash().attribute("message", "タスクを更新しました"));

        taskRepository.flush();
        Task updated = taskRepository.findById(task.getId()).orElseThrow();
        assertThat(updated.getTitle()).isEqualTo("更新後タスク");
        assertThat(updated.getDescription()).isEqualTo("更新後の説明");
        assertThat(updated.getStatus()).isEqualTo(TaskStatus.DONE);
        assertThat(updated.getPriority()).isEqualTo(TaskPriority.LOW);
        assertThat(updated.getDueDate()).isEqualTo(LocalDate.of(2026, 7, 1));

        mockMvc.perform(get("/tasks/" + task.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("更新後タスク")))
                .andExpect(content().string(containsString("更新後の説明")))
                .andExpect(content().string(containsString("2026年07月01日")));
    }

    @Test
    @DisplayName("更新フロー: 入力エラーの場合は更新されず、編集画面が再表示される")
    void updateFlow_invalidInput_isNotUpdated() throws Exception {
        Task task = persistTask("更新エラータスク", TaskStatus.TODO);

        mockMvc.perform(post("/tasks/" + task.getId())
                        .param("title", "")
                        .param("status", "DONE")
                        .param("priority", "LOW"))
                .andExpect(status().isOk())
                .andExpect(view().name("task/edit"))
                .andExpect(model().attributeHasFieldErrors("taskDto", "title"));

        taskRepository.flush();
        Task unchanged = taskRepository.findById(task.getId()).orElseThrow();
        assertThat(unchanged.getTitle()).isEqualTo("更新エラータスク");
        assertThat(unchanged.getStatus()).isEqualTo(TaskStatus.TODO);
    }

    @Test
    @DisplayName("削除フロー: POST /tasks/{id}/delete で DB から削除され、一覧に表示されず、詳細は404画面になる")
    void deleteFlow_taskIsRemoved() throws Exception {
        Task task = persistTask("削除対象タスク", TaskStatus.TODO);

        mockMvc.perform(post("/tasks/" + task.getId() + "/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tasks"))
                .andExpect(flash().attribute("message", "タスクを削除しました"));

        taskRepository.flush();
        assertThat(taskRepository.findById(task.getId())).isEmpty();

        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("削除対象タスク"))));

        mockMvc.perform(get("/tasks/" + task.getId()))
                .andExpect(view().name("error/404"));
    }

    @Test
    @DisplayName("例外処理: 存在しないIDの詳細表示は404画面とメッセージが描画される")
    void notFound_detail_rendersErrorPage() throws Exception {
        mockMvc.perform(get("/tasks/999999"))
                .andExpect(view().name("error/404"))
                .andExpect(model().attribute("error", "タスクが見つかりません: ID=999999"))
                .andExpect(content().string(containsString("404")))
                .andExpect(content().string(containsString("ページが見つかりません")));
    }

    @Test
    @DisplayName("例外処理: 存在しないIDの編集・更新・削除はいずれも404画面になる")
    void notFound_editUpdateDelete_rendersErrorPage() throws Exception {
        mockMvc.perform(get("/tasks/999999/edit"))
                .andExpect(view().name("error/404"));

        mockMvc.perform(post("/tasks/999999")
                        .param("title", "存在しない")
                        .param("status", "TODO")
                        .param("priority", "MEDIUM"))
                .andExpect(view().name("error/404"));

        mockMvc.perform(post("/tasks/999999/delete"))
                .andExpect(view().name("error/404"));
    }

    @Test
    @DisplayName("例外処理: 不正なステータス値のPOSTは500画面が描画される")
    void invalidStatusValue_rendersServerErrorPage() throws Exception {
        mockMvc.perform(post("/tasks")
                        .param("title", "不正ステータス")
                        .param("status", "UNKNOWN")
                        .param("priority", "MEDIUM"))
                .andExpect(view().name("error/500"))
                .andExpect(model().attribute("error", "予期しないエラーが発生しました"))
                .andExpect(content().string(containsString("サーバーエラー")));
    }

    @Test
    @DisplayName("ルート: / へのアクセスは /tasks へリダイレクトされる")
    void root_redirectsToTasks() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tasks"));
    }
}
