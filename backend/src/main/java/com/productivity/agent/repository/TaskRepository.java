package com.productivity.agent.repository;

import com.productivity.agent.model.Task;
import com.productivity.agent.model.TaskStatus;
import com.productivity.agent.model.TaskType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByDueDateBetweenAndStatus(LocalDate from, LocalDate to, TaskStatus status);

    java.util.Optional<Task> findByIdAndUserId(Long id, Long userId);

    List<Task> findByUserIdAndStatusAndDueDateBefore(Long userId, TaskStatus status, LocalDate before);

    @Query("SELECT t FROM Task t WHERE t.status = :status AND t.dueDate < :today")
    List<Task> findOverdueTasks(TaskStatus status, LocalDate today);

    List<Task> findByUserIdAndStatus(Long userId, TaskStatus status);

    List<Task> findByRecurringTrue();

    List<Task> findByUserIdOrderByDueDateAsc(Long userId);

    List<Task> findByUserIdAndDueDateBetweenOrderByDueDateAsc(Long userId, LocalDate from, LocalDate to);
}
