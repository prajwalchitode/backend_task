package com.taskapp.task.controller;

import com.taskapp.task.dto.request.CreateTaskRequest;
import com.taskapp.task.dto.request.UpdateTaskRequest;
import com.taskapp.task.dto.response.TaskResponse;
import com.taskapp.task.entity.TaskStatus;
import com.taskapp.task.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
@Slf4j
public class TaskController {

    private final TaskService taskService;

    @PostMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<TaskResponse> createTask(
            @Valid @RequestBody CreateTaskRequest request,
            Authentication authentication) {

        String username = authentication.getName();
        log.info("Create task request from user: {}", username);
        TaskResponse response = taskService.createTask(request, username);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<List<TaskResponse>> getTasks(
            @RequestParam(required = false) TaskStatus status,
            Authentication authentication) {

        String username = authentication.getName();
        boolean isAdmin = isAdmin(authentication);

        List<TaskResponse> tasks;

        if (isAdmin) {
            log.info("Admin fetching all tasks");
            tasks = (status != null)
                    ? taskService.getTasksByStatus(status)
                    : taskService.getAllTasks();
        } else {
            log.info("User {} fetching own tasks", username);
            tasks = (status != null)
                    ? taskService.getTasksByStatusForUser(username, status)
                    : taskService.getTasksForUser(username);
        }

        return ResponseEntity.ok(tasks);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<TaskResponse> getTaskById(
            @PathVariable Long id,
            Authentication authentication) {

        String username = authentication.getName();
        boolean isAdmin = isAdmin(authentication);

        TaskResponse task = isAdmin
                ? taskService.getTaskById(id)
                : taskService.getTaskByIdForUser(id, username);

        return ResponseEntity.ok(task);
    }


    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<TaskResponse> updateTask(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaskRequest request,
            Authentication authentication) {

        String username = authentication.getName();
        boolean isAdmin = isAdmin(authentication);

        TaskResponse updated = isAdmin
                ? taskService.updateTaskForAdmin(id, request)
                : taskService.updateTaskForUser(id, request, username);

        return ResponseEntity.ok(updated);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<TaskResponse> updateTaskStatus(
            @PathVariable Long id,
            @RequestParam TaskStatus status,
            Authentication authentication) {

        String username = authentication.getName();
        boolean isAdmin = isAdmin(authentication);

        UpdateTaskRequest request = new UpdateTaskRequest();
        request.setStatus(status);

        TaskResponse updated = isAdmin
                ? taskService.updateTaskForAdmin(id, request)
                : taskService.updateTaskForUser(id, request, username);

        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<Void> deleteTask(
            @PathVariable Long id,
            Authentication authentication) {

        String username = authentication.getName();
        boolean isAdmin = isAdmin(authentication);

        if (isAdmin) {
            taskService.deleteTaskForAdmin(id);
        } else {
            taskService.deleteTaskForUser(id, username);
        }

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/user/{username}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<TaskResponse>> getTasksByUsername(
            @PathVariable String username) {

        log.info("Admin fetching tasks for user: {}", username);
        List<TaskResponse> tasks = taskService.getTasksForUser(username);
        return ResponseEntity.ok(tasks);
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(a -> a.equals("ROLE_ADMIN"));
    }
}
