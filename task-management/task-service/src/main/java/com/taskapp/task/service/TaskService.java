package com.taskapp.task.service;

import com.taskapp.task.dto.request.CreateTaskRequest;
import com.taskapp.task.dto.request.UpdateTaskRequest;
import com.taskapp.task.dto.response.TaskResponse;
import com.taskapp.task.entity.Task;
import com.taskapp.task.entity.TaskStatus;
import com.taskapp.task.exception.ConcurrentUpdateException;
import com.taskapp.task.exception.TaskNotFoundException;
import com.taskapp.task.exception.UnauthorizedAccessException;
import com.taskapp.task.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TaskService {

    private final TaskRepository taskRepository;

    // ========================
    // CREATE
    // ========================

    @Transactional
    public TaskResponse createTask(CreateTaskRequest request, String username) {
        Task task = Task.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .status(request.getStatus() != null ? request.getStatus() : TaskStatus.PENDING)
                .createdBy(username)
                .build();

        Task savedTask = taskRepository.save(task);
        log.info("Task created: id={}, title={}, createdBy={}", savedTask.getId(), savedTask.getTitle(), username);
        return mapToResponse(savedTask);
    }

    // ========================
    // READ — USER (own tasks only)
    // ========================

    @Transactional(readOnly = true)
    public List<TaskResponse> getTasksForUser(String username) {
        log.debug("Fetching tasks for user: {}", username);
        return taskRepository.findByCreatedBy(username)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public TaskResponse getTaskByIdForUser(Long taskId, String username) {
        Task task = taskRepository.findByIdAndCreatedBy(taskId, username)
                .orElseThrow(() -> new TaskNotFoundException(
                        "Task not found with id: " + taskId + " for user: " + username));
        return mapToResponse(task);
    }

    // ========================
    // READ — ADMIN (all tasks)
    // ========================

    @Transactional(readOnly = true)
    public List<TaskResponse> getAllTasks() {
        log.debug("Admin fetching all tasks");
        return taskRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException(taskId));
        return mapToResponse(task);
    }

    // ========================
    // UPDATE
    // ========================

    @Transactional
    public TaskResponse updateTaskForUser(Long taskId, UpdateTaskRequest request, String username) {
        // Verify the task belongs to the user
        Task task = taskRepository.findByIdAndCreatedBy(taskId, username)
                .orElseThrow(() -> {
                    // Check if task exists at all to give meaningful error
                    boolean exists = taskRepository.existsById(taskId);
                    if (!exists) return new TaskNotFoundException(taskId);
                    return new UnauthorizedAccessException(
                            "You are not allowed to modify task with id: " + taskId);
                });

        return performUpdate(task, request);
    }

    @Transactional
    public TaskResponse updateTaskForAdmin(Long taskId, UpdateTaskRequest request) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException(taskId));

        return performUpdate(task, request);
    }

    private TaskResponse performUpdate(Task task, UpdateTaskRequest request) {
        try {
            if (request.getTitle() != null && !request.getTitle().isBlank()) {
                task.setTitle(request.getTitle());
            }
            if (request.getDescription() != null) {
                task.setDescription(request.getDescription());
            }
            if (request.getStatus() != null) {
                task.setStatus(request.getStatus());
            }

            Task updatedTask = taskRepository.save(task);
            log.info("Task updated: id={}", updatedTask.getId());
            return mapToResponse(updatedTask);

        } catch (OptimisticLockingFailureException ex) {
            log.warn("Concurrent update detected for task id={}", task.getId());
            throw new ConcurrentUpdateException(
                    "Task was modified by another request. Please fetch the latest version and retry.");
        }
    }

    // ========================
    // DELETE
    // ========================

    @Transactional
    public void deleteTaskForUser(Long taskId, String username) {
        Task task = taskRepository.findByIdAndCreatedBy(taskId, username)
                .orElseThrow(() -> {
                    boolean exists = taskRepository.existsById(taskId);
                    if (!exists) return new TaskNotFoundException(taskId);
                    return new UnauthorizedAccessException(
                            "You are not allowed to delete task with id: " + taskId);
                });

        taskRepository.delete(task);
        log.info("Task deleted: id={} by user={}", taskId, username);
    }

    @Transactional
    public void deleteTaskForAdmin(Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException(taskId));

        taskRepository.delete(task);
        log.info("Task deleted by admin: id={}", taskId);
    }

    // ========================
    // SEARCH (optional extras)
    // ========================

    @Transactional(readOnly = true)
    public List<TaskResponse> getTasksByStatusForUser(String username, TaskStatus status) {
        return taskRepository.findByCreatedByAndStatus(username, status)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getTasksByStatus(TaskStatus status) {
        return taskRepository.findByStatus(status)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    // ========================
    // MAPPER
    // ========================

    private TaskResponse mapToResponse(Task task) {
        return TaskResponse.builder()
                .id(task.getId())
                .title(task.getTitle())
                .description(task.getDescription())
                .status(task.getStatus())
                .createdBy(task.getCreatedBy())
                .createdAt(task.getCreatedAt())
                .updatedAt(task.getUpdatedAt())
                .version(task.getVersion())
                .build();
    }
}
