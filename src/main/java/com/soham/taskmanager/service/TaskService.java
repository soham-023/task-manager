package com.soham.taskmanager.service;

import com.soham.taskmanager.dto.TaskStats;
import com.soham.taskmanager.exception.ResourceNotFoundException;
import com.soham.taskmanager.model.Task;

import com.soham.taskmanager.repository.TaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;


/**
 * Service layer containing business logic for Task operations.
 * Acts as an intermediary between the controller and repository.
 *
 * <p>Methods are read-only transactional by default; methods that modify data
 * override this so a read-then-write (e.g. load, then update) runs in one transaction.</p>
 */
@Service
@Transactional(readOnly = true)
public class TaskService {

    private static final Logger log = LoggerFactory.getLogger(TaskService.class);

    private final TaskRepository taskRepository;

    public TaskService(TaskRepository taskRepository) {
        
        this.taskRepository = taskRepository;
    }

    /**
     * Retrieve a page of tasks, optionally filtered by status, priority, category and a
     * title keyword. Any criterion may be {@code null}; a blank keyword is ignored.
     */
    public Page<Task> getAllTasks(Task.Status status, Task.Priority priority, Task.Category category,
                                  String keyword, Pageable pageable) {
        return getAllTasks(status, priority, category, keyword, false, pageable);
    }

    /**
     * Same as {@link #getAllTasks(Task.Status, Task.Priority, Task.Category, String, Pageable)},
     * and when {@code overdueOnly} is true keeps only overdue tasks (not {@code DONE}, due
     * before today), matching the overdue count in {@link #getTaskStats()}.
     */
    public Page<Task> getAllTasks(Task.Status status, Task.Priority priority, Task.Category category,
                                  String keyword, boolean overdueOnly, Pageable pageable) {
        String normalizedKeyword = (keyword == null || keyword.isBlank()) ? null : escapeLikePattern(keyword.trim());
        LocalDate overdueAsOf = overdueOnly ? LocalDate.now() : null;
        return taskRepository.findWithFilters(status, priority, category, normalizedKeyword,
                overdueAsOf, Task.Status.DONE, pageable);
    }

    /**
     * Escape LIKE wildcards so a user's {@code %} or {@code _} is matched literally
     * instead of acting as a pattern. Uses {@code !} as the escape character, matching
     * the {@code ESCAPE '!'} clause in {@link TaskRepository#findWithFilters}.
     */
    static String escapeLikePattern(String keyword) {
        return keyword.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    /**
     * Find a single task by its ID.
     *
     * @throws ResourceNotFoundException if no task exists with the given ID
     */
    public Task getTaskById(Long id) {
        return taskRepository.findById(id)
            
            
                .orElseThrow(() -> new ResourceNotFoundException("Task", id));
    }

    /**
     * Create a new task.
     *
     * @throws IllegalArgumentException if the due date is already in the past
     */
    @Transactional
    public Task createTask(Task task) {
        // Only new tasks are checked: an existing task may legitimately become
        // overdue and still needs to be editable.
        
        if (task.getDueDate() != null && task.getDueDate().isBefore(LocalDate.now())) {
            
            throw new IllegalArgumentException("Due date cannot be in the past");
        }
        // Always insert a new row: save() with a non-null id would merge into
        // (and overwrite) an existing task instead of creating one.
        task.setId(null);
        Task saved = taskRepository.save(task);
        log.info("Created task id={} priority={} category={}", saved.getId(), saved.getPriority(), saved.getCategory());
        return saved;
    }

    /**
     * Update an existing task's fields.
     *
     * @throws ResourceNotFoundException if no task exists with the given ID
     */
    @Transactional
    public Task updateTask(Long id, Task updatedTask) {
        Task existing = getTaskById(id);
        existing.setTitle(updatedTask.getTitle());
        
        existing.setDescription(updatedTask.getDescription());
        
        existing.setPriority(updatedTask.getPriority());
        existing.setStatus(updatedTask.getStatus());
        
        existing.setDueDate(updatedTask.getDueDate());
        existing.setCategory(updatedTask.getCategory());
        log.info("Updated task id={}", id);
        return taskRepository.save(existing);
    }

    /**
     * Delete a task by its ID.
     *
     * @throws ResourceNotFoundException if no task exists with the given ID
     */
    @Transactional
    public void deleteTask(Long id) {
        
        Task existing = getTaskById(id);
        
        taskRepository.delete(existing);
        log.info("Deleted task id={}", id);
    }

    /**
     * Update only the status of a task.
     *
     * @throws ResourceNotFoundException if no task exists with the given ID
     */
    @Transactional
    public Task updateTaskStatus(Long id, Task.Status status) {
        Task existing = getTaskById(id);
        
        
        Task.Status previous = existing.getStatus();
        existing.setStatus(status);
        log.info("Changed status of task id={} from {} to {}", id, previous, existing.getStatus());
        return taskRepository.save(existing);
        
    }

    /**
     * Compute aggregate metrics across all tasks for dashboard statistics.
     */
    public TaskStats getTaskStats() {
        return new TaskStats(
                taskRepository.count(),
                taskRepository.countByStatus(Task.Status.TODO),
            
                taskRepository.countByStatus(Task.Status.IN_PROGRESS),
                taskRepository.countByStatus(Task.Status.DONE),
                taskRepository.countOverdueTasks(LocalDate.now()));
    }
}
