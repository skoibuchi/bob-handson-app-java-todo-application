package com.example.taskmanager.service;

import com.example.taskmanager.dto.TaskDto;
import com.example.taskmanager.entity.Task;
import com.example.taskmanager.enums.TaskPriority;
import com.example.taskmanager.enums.TaskStatus;
import com.example.taskmanager.exception.TaskNotFoundException;
import com.example.taskmanager.repository.TaskRepository;
import com.example.taskmanager.service.impl.TaskServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceImplTest {

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private TaskServiceImpl taskService;

    private Task createTask(Long id) {
        Task task = new Task();
        task.setId(id);
        task.setTitle("既存タスク");
        task.setDescription("既存の説明");
        task.setStatus(TaskStatus.TODO);
        task.setPriority(TaskPriority.LOW);
        task.setDueDate(LocalDate.of(2026, 3, 1));
        return task;
    }

    private TaskDto createDto() {
        return new TaskDto("新しいタイトル", "新しい説明", "IN_PROGRESS", "HIGH", LocalDate.of(2026, 4, 1));
    }

    @Test
    @DisplayName("findAll: リポジトリの作成日時降順メソッドの結果をそのまま返す")
    void findAll_returnsTasksFromRepository() {
        List<Task> tasks = List.of(createTask(1L), createTask(2L));
        when(taskRepository.findAllByOrderByCreatedAtDesc()).thenReturn(tasks);

        List<Task> result = taskService.findAll();

        assertThat(result).isSameAs(tasks);
    }

    @Test
    @DisplayName("findAll: タスクが0件の場合は空リストを返す")
    void findAll_returnsEmptyList() {
        when(taskRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of());

        assertThat(taskService.findAll()).isEmpty();
    }

    @Test
    @DisplayName("findById: 存在するIDの場合はタスクを返す")
    void findById_existingId_returnsTask() {
        Task task = createTask(1L);
        when(taskRepository.findById(1L)).thenReturn(Optional.of(task));

        Task result = taskService.findById(1L);

        assertThat(result).isSameAs(task);
    }

    @Test
    @DisplayName("findById: 存在しないIDの場合は TaskNotFoundException をスローする")
    void findById_missingId_throwsTaskNotFoundException() {
        when(taskRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.findById(99L))
                .isInstanceOf(TaskNotFoundException.class)
                .hasMessage("タスクが見つかりません: ID=99");
    }

    @Test
    @DisplayName("save: DTOの各項目をEnum変換してエンティティに設定し、保存結果を返す")
    void save_mapsDtoToEntityAndSaves() {
        TaskDto dto = createDto();
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Task result = taskService.save(dto);

        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(captor.capture());
        Task saved = captor.getValue();
        assertThat(saved.getTitle()).isEqualTo("新しいタイトル");
        assertThat(saved.getDescription()).isEqualTo("新しい説明");
        assertThat(saved.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(saved.getPriority()).isEqualTo(TaskPriority.HIGH);
        assertThat(saved.getDueDate()).isEqualTo(LocalDate.of(2026, 4, 1));
        assertThat(result).isSameAs(saved);
    }

    @Test
    @DisplayName("save: 期限と説明が未設定（null）でも保存できる")
    void save_nullOptionalFields_saves() {
        TaskDto dto = new TaskDto("タイトルのみ", null, "TODO", "MEDIUM", null);
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Task result = taskService.save(dto);

        assertThat(result.getDescription()).isNull();
        assertThat(result.getDueDate()).isNull();
        assertThat(result.getStatus()).isEqualTo(TaskStatus.TODO);
        assertThat(result.getPriority()).isEqualTo(TaskPriority.MEDIUM);
    }

    @Test
    @DisplayName("save: 定義されていないステータス値の場合は IllegalArgumentException をスローし、保存しない")
    void save_invalidStatus_throwsIllegalArgumentException() {
        TaskDto dto = new TaskDto("タイトル", null, "UNKNOWN", "HIGH", null);

        assertThatThrownBy(() -> taskService.save(dto))
                .isInstanceOf(IllegalArgumentException.class);
        verify(taskRepository, never()).save(any());
    }

    @Test
    @DisplayName("save: 定義されていない優先度値の場合は IllegalArgumentException をスローし、保存しない")
    void save_invalidPriority_throwsIllegalArgumentException() {
        TaskDto dto = new TaskDto("タイトル", null, "TODO", "UNKNOWN", null);

        assertThatThrownBy(() -> taskService.save(dto))
                .isInstanceOf(IllegalArgumentException.class);
        verify(taskRepository, never()).save(any());
    }

    @Test
    @DisplayName("update: 既存タスクの全項目をDTOの値で更新して保存する")
    void update_existingId_updatesAllFields() {
        Task existing = createTask(1L);
        when(taskRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Task result = taskService.update(1L, createDto());

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getTitle()).isEqualTo("新しいタイトル");
        assertThat(result.getDescription()).isEqualTo("新しい説明");
        assertThat(result.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(result.getPriority()).isEqualTo(TaskPriority.HIGH);
        assertThat(result.getDueDate()).isEqualTo(LocalDate.of(2026, 4, 1));
        verify(taskRepository).save(existing);
    }

    @Test
    @DisplayName("update: 存在しないIDの場合は TaskNotFoundException をスローし、保存しない")
    void update_missingId_throwsTaskNotFoundException() {
        when(taskRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.update(99L, createDto()))
                .isInstanceOf(TaskNotFoundException.class);
        verify(taskRepository, never()).save(any());
    }

    @Test
    @DisplayName("deleteById: 存在するIDの場合は該当タスクを削除する")
    void deleteById_existingId_deletesTask() {
        Task existing = createTask(1L);
        when(taskRepository.findById(1L)).thenReturn(Optional.of(existing));

        taskService.deleteById(1L);

        verify(taskRepository).delete(existing);
    }

    @Test
    @DisplayName("deleteById: 存在しないIDの場合は TaskNotFoundException をスローし、削除しない")
    void deleteById_missingId_throwsTaskNotFoundException() {
        when(taskRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.deleteById(99L))
                .isInstanceOf(TaskNotFoundException.class);
        verify(taskRepository, never()).delete(any());
    }
}
