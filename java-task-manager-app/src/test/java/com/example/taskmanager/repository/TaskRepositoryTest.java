package com.example.taskmanager.repository;

import com.example.taskmanager.entity.Task;
import com.example.taskmanager.enums.TaskPriority;
import com.example.taskmanager.enums.TaskStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class TaskRepositoryTest {

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Task persist(String title, TaskStatus status) {
        Task task = new Task();
        task.setTitle(title);
        task.setDescription(title + "の説明");
        task.setStatus(status);
        task.setPriority(TaskPriority.MEDIUM);
        task.setDueDate(LocalDate.of(2026, 3, 1));
        Task saved = entityManager.persistAndFlush(task);
        entityManager.clear();
        return saved;
    }

    @Test
    @DisplayName("save: ID・作成日時・更新日時が自動設定され、初期値が保持される")
    void save_setsGeneratedIdAndTimestamps() {
        Task task = new Task();
        task.setTitle("保存テスト");

        Task saved = taskRepository.saveAndFlush(task);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
        assertThat(saved.getStatus()).isEqualTo(TaskStatus.TODO);
        assertThat(saved.getPriority()).isEqualTo(TaskPriority.MEDIUM);
        assertThat(saved.getDescription()).isNull();
        assertThat(saved.getDueDate()).isNull();
    }

    @Test
    @DisplayName("findById: 保存したタスクの全項目を取得できる")
    void findById_returnsPersistedTask() {
        Task saved = persist("取得テスト", TaskStatus.IN_PROGRESS);

        Task found = taskRepository.findById(saved.getId()).orElseThrow();

        assertThat(found.getTitle()).isEqualTo("取得テスト");
        assertThat(found.getDescription()).isEqualTo("取得テストの説明");
        assertThat(found.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(found.getPriority()).isEqualTo(TaskPriority.MEDIUM);
        assertThat(found.getDueDate()).isEqualTo(LocalDate.of(2026, 3, 1));
    }

    @Test
    @DisplayName("findById: 存在しないIDの場合は空を返す")
    void findById_missingId_returnsEmpty() {
        assertThat(taskRepository.findById(999999L)).isEmpty();
    }

    @Test
    @DisplayName("findAllByOrderByCreatedAtDesc: 作成日時の降順で取得する")
    void findAllByOrderByCreatedAtDesc_returnsNewestFirst() throws InterruptedException {
        Task first = persist("1番目", TaskStatus.TODO);
        Thread.sleep(10);
        Task second = persist("2番目", TaskStatus.TODO);
        Thread.sleep(10);
        Task third = persist("3番目", TaskStatus.TODO);

        List<Task> result = taskRepository.findAllByOrderByCreatedAtDesc();

        assertThat(result)
                .extracting(Task::getId)
                .containsSubsequence(third.getId(), second.getId(), first.getId());
    }

    @Test
    @DisplayName("findByStatus: 指定したステータスのタスクのみ取得する")
    void findByStatus_returnsOnlyMatchingStatus() {
        Task todo = persist("未着手", TaskStatus.TODO);
        Task done = persist("完了", TaskStatus.DONE);

        List<Task> doneTasks = taskRepository.findByStatus(TaskStatus.DONE);

        assertThat(doneTasks).extracting(Task::getId).contains(done.getId()).doesNotContain(todo.getId());
        assertThat(doneTasks).allMatch(task -> task.getStatus() == TaskStatus.DONE);
    }

    @Test
    @DisplayName("delete: 削除したタスクは取得できなくなる")
    void delete_removesTask() {
        Task saved = persist("削除テスト", TaskStatus.TODO);

        taskRepository.deleteById(saved.getId());
        taskRepository.flush();

        assertThat(taskRepository.findById(saved.getId())).isEmpty();
    }
}
