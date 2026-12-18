package com.example.taskmanager.controller;

import com.example.taskmanager.dto.TaskDto;
import com.example.taskmanager.entity.Task;
import com.example.taskmanager.enums.TaskPriority;
import com.example.taskmanager.enums.TaskStatus;
import com.example.taskmanager.exception.TaskNotFoundException;
import com.example.taskmanager.service.TaskService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest({TaskController.class, HomeController.class})
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    private Task createTask(Long id, TaskStatus status) {
        Task task = new Task();
        task.setId(id);
        task.setTitle("タスク" + id);
        task.setDescription("説明" + id);
        task.setStatus(status);
        task.setPriority(TaskPriority.HIGH);
        task.setDueDate(LocalDate.of(2026, 3, 1));
        return task;
    }

    @Test
    @DisplayName("GET / : /tasks へリダイレクトする")
    void home_redirectsToTasks() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tasks"));
    }

    @Test
    @DisplayName("GET /tasks : ステータス別にグループ化したタスクと全ステータスをモデルに設定して一覧画面を返す")
    @SuppressWarnings("unchecked")
    void listTasks_groupsTasksByStatus() throws Exception {
        Task todo = createTask(1L, TaskStatus.TODO);
        Task done = createTask(2L, TaskStatus.DONE);
        when(taskService.findAll()).thenReturn(List.of(todo, done));

        var result = mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(view().name("task/list"))
                .andExpect(model().attributeExists("tasksByStatus", "statuses"))
                .andExpect(model().attribute("statuses", TaskStatus.values()))
                .andReturn();

        Map<TaskStatus, List<Task>> grouped =
                (Map<TaskStatus, List<Task>>) result.getModelAndView().getModel().get("tasksByStatus");
        assertThat(grouped.get(TaskStatus.TODO)).containsExactly(todo);
        assertThat(grouped.get(TaskStatus.DONE)).containsExactly(done);
        assertThat(grouped.get(TaskStatus.IN_PROGRESS)).isNull();
    }

    @Test
    @DisplayName("GET /tasks : タスクが0件でも一覧画面を返す")
    void listTasks_noTasks_returnsListView() throws Exception {
        when(taskService.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(view().name("task/list"));
    }

    @Test
    @DisplayName("GET /tasks/{id} : 該当タスクをモデルに設定して詳細画面を返す")
    void showTask_existingId_returnsDetailView() throws Exception {
        Task task = createTask(1L, TaskStatus.TODO);
        when(taskService.findById(1L)).thenReturn(task);

        mockMvc.perform(get("/tasks/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("task/detail"))
                .andExpect(model().attribute("task", task));
    }

    @Test
    @DisplayName("GET /tasks/{id} : 存在しないIDの場合は404エラー画面とメッセージを返す")
    void showTask_missingId_returnsNotFoundView() throws Exception {
        when(taskService.findById(99L)).thenThrow(new TaskNotFoundException("タスクが見つかりません: ID=99"));

        mockMvc.perform(get("/tasks/99"))
                .andExpect(status().isOk())
                .andExpect(view().name("error/404"))
                .andExpect(model().attribute("error", "タスクが見つかりません: ID=99"));
    }

    @Test
    @DisplayName("GET /tasks/{id} : 予期しない例外の場合は500エラー画面を返す")
    void showTask_unexpectedException_returnsServerErrorView() throws Exception {
        when(taskService.findById(1L)).thenThrow(new RuntimeException("想定外"));

        mockMvc.perform(get("/tasks/1"))
                .andExpect(view().name("error/500"))
                .andExpect(model().attribute("error", "予期しないエラーが発生しました"));
    }

    @Test
    @DisplayName("GET /tasks/new : 空のフォームとステータス・優先度の選択肢を設定して作成画面を返す")
    void createTaskForm_returnsCreateView() throws Exception {
        mockMvc.perform(get("/tasks/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("task/create"))
                .andExpect(model().attributeExists("taskDto"))
                .andExpect(model().attribute("statuses", TaskStatus.values()))
                .andExpect(model().attribute("priorities", TaskPriority.values()));
    }

    @Test
    @DisplayName("POST /tasks : 入力が正しい場合は保存して一覧へリダイレクトし、メッセージを設定する")
    void createTask_validInput_savesAndRedirects() throws Exception {
        mockMvc.perform(post("/tasks")
                        .param("title", "新規タスク")
                        .param("description", "説明")
                        .param("status", "TODO")
                        .param("priority", "MEDIUM")
                        .param("dueDate", "2026-03-15"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tasks"))
                .andExpect(flash().attribute("message", "タスクを作成しました"));

        ArgumentCaptor<TaskDto> captor = ArgumentCaptor.forClass(TaskDto.class);
        verify(taskService).save(captor.capture());
        TaskDto dto = captor.getValue();
        assertThat(dto.getTitle()).isEqualTo("新規タスク");
        assertThat(dto.getDescription()).isEqualTo("説明");
        assertThat(dto.getStatus()).isEqualTo("TODO");
        assertThat(dto.getPriority()).isEqualTo("MEDIUM");
        assertThat(dto.getDueDate()).isEqualTo(LocalDate.of(2026, 3, 15));
    }

    @Test
    @DisplayName("POST /tasks : 入力エラーの場合は保存せず作成画面を再表示する")
    void createTask_invalidInput_returnsCreateView() throws Exception {
        mockMvc.perform(post("/tasks")
                        .param("title", "")
                        .param("status", "TODO")
                        .param("priority", "MEDIUM"))
                .andExpect(status().isOk())
                .andExpect(view().name("task/create"))
                .andExpect(model().attributeHasFieldErrors("taskDto", "title"))
                .andExpect(model().attribute("statuses", TaskStatus.values()))
                .andExpect(model().attribute("priorities", TaskPriority.values()));

        verify(taskService, never()).save(any());
    }

    @Test
    @DisplayName("GET /tasks/{id}/edit : 既存値を設定した編集フォームを返す")
    void editTaskForm_existingId_returnsEditViewWithCurrentValues() throws Exception {
        Task task = createTask(1L, TaskStatus.ON_HOLD);
        when(taskService.findById(1L)).thenReturn(task);

        var result = mockMvc.perform(get("/tasks/1/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("task/edit"))
                .andExpect(model().attribute("taskId", 1L))
                .andExpect(model().attribute("statuses", TaskStatus.values()))
                .andExpect(model().attribute("priorities", TaskPriority.values()))
                .andReturn();

        TaskDto dto = (TaskDto) result.getModelAndView().getModel().get("taskDto");
        assertThat(dto.getTitle()).isEqualTo("タスク1");
        assertThat(dto.getDescription()).isEqualTo("説明1");
        assertThat(dto.getStatus()).isEqualTo("ON_HOLD");
        assertThat(dto.getPriority()).isEqualTo("HIGH");
        assertThat(dto.getDueDate()).isEqualTo(LocalDate.of(2026, 3, 1));
    }

    @Test
    @DisplayName("GET /tasks/{id}/edit : 存在しないIDの場合は404エラー画面を返す")
    void editTaskForm_missingId_returnsNotFoundView() throws Exception {
        when(taskService.findById(99L)).thenThrow(new TaskNotFoundException("タスクが見つかりません: ID=99"));

        mockMvc.perform(get("/tasks/99/edit"))
                .andExpect(view().name("error/404"));
    }

    @Test
    @DisplayName("POST /tasks/{id} : 入力が正しい場合は更新して詳細へリダイレクトし、メッセージを設定する")
    void updateTask_validInput_updatesAndRedirects() throws Exception {
        mockMvc.perform(post("/tasks/1")
                        .param("title", "更新後")
                        .param("description", "更新後の説明")
                        .param("status", "DONE")
                        .param("priority", "LOW"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tasks/1"))
                .andExpect(flash().attribute("message", "タスクを更新しました"));

        ArgumentCaptor<TaskDto> captor = ArgumentCaptor.forClass(TaskDto.class);
        verify(taskService).update(eq(1L), captor.capture());
        assertThat(captor.getValue().getTitle()).isEqualTo("更新後");
        assertThat(captor.getValue().getStatus()).isEqualTo("DONE");
        assertThat(captor.getValue().getPriority()).isEqualTo("LOW");
    }

    @Test
    @DisplayName("POST /tasks/{id} : 入力エラーの場合は更新せず編集画面を再表示する")
    void updateTask_invalidInput_returnsEditView() throws Exception {
        mockMvc.perform(post("/tasks/1")
                        .param("title", "")
                        .param("status", "TODO")
                        .param("priority", "MEDIUM"))
                .andExpect(status().isOk())
                .andExpect(view().name("task/edit"))
                .andExpect(model().attributeHasFieldErrors("taskDto", "title"))
                .andExpect(model().attribute("taskId", 1L))
                .andExpect(model().attribute("statuses", TaskStatus.values()))
                .andExpect(model().attribute("priorities", TaskPriority.values()));

        verify(taskService, never()).update(any(), any());
    }

    @Test
    @DisplayName("POST /tasks/{id} : 存在しないIDの場合は404エラー画面を返す")
    void updateTask_missingId_returnsNotFoundView() throws Exception {
        when(taskService.update(eq(99L), any(TaskDto.class)))
                .thenThrow(new TaskNotFoundException("タスクが見つかりません: ID=99"));

        mockMvc.perform(post("/tasks/99")
                        .param("title", "更新後")
                        .param("status", "TODO")
                        .param("priority", "MEDIUM"))
                .andExpect(view().name("error/404"));
    }

    @Test
    @DisplayName("POST /tasks/{id}/delete : 削除して一覧へリダイレクトし、メッセージを設定する")
    void deleteTask_existingId_deletesAndRedirects() throws Exception {
        mockMvc.perform(post("/tasks/1/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tasks"))
                .andExpect(flash().attribute("message", "タスクを削除しました"));

        verify(taskService).deleteById(1L);
    }

    @Test
    @DisplayName("POST /tasks/{id}/delete : 存在しないIDの場合は404エラー画面を返す")
    void deleteTask_missingId_returnsNotFoundView() throws Exception {
        doThrow(new TaskNotFoundException("タスクが見つかりません: ID=99")).when(taskService).deleteById(99L);

        mockMvc.perform(post("/tasks/99/delete"))
                .andExpect(view().name("error/404"));
    }
}
