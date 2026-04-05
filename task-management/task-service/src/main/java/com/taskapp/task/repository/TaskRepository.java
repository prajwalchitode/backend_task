package com.taskapp.task.repository;

import com.taskapp.task.entity.Task;
import com.taskapp.task.entity.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByCreatedBy(String createdBy);

    Page<Task> findByCreatedBy(String createdBy, Pageable pageable);

    Optional<Task> findByIdAndCreatedBy(Long id, String createdBy);

    List<Task> findByStatus(TaskStatus status);

    List<Task> findByCreatedByAndStatus(String createdBy, TaskStatus status);

    @Query("SELECT t FROM Task t WHERE t.createdBy = :username AND LOWER(t.title) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<Task> searchByTitleForUser(@Param("username") String username, @Param("keyword") String keyword);

    @Query("SELECT t FROM Task t WHERE LOWER(t.title) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<Task> searchByTitle(@Param("keyword") String keyword);


    long countByCreatedBy(String createdBy);
}
