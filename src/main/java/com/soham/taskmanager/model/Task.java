package com.soham.taskmanager.model;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;


/**
 * JPA Entity representing a Task.
 * Each task has a title, optional description, priority level, completion status, and optional due date.
 */

@Entity
@Table(name = "tasks")
public class Task {

    /**
     * Priority levels for a task.
     */
    public enum Priority {
        
        LOW, MEDIUM, HIGH
    }

    /**
     * Status of a task in the workflow.
     */
    public enum Status {
        TODO, IN_PROGRESS, DONE
        
    }

    
    /**
     * Categories / Tags for organizing tasks.
     */
    public enum Category {
        WORK, PERSONAL, STUDY, FINANCE, OTHER
    }

    // Server-assigned fields are READ_ONLY for JSON: they appear in responses but are
    // ignored in request bodies, so a client cannot pick (or overwrite) an id or timestamps.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;
    

    @NotBlank(message = "Title is required")
    @Size(max = 100, message = "Title must be at most 100 characters")
    @Column(nullable = false, length = 100)
    
    private String title;

    @Size(max = 500, message = "Description must be at most 500 characters")
    @Column(length = 500)
    private String description;
    

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority = Priority.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.TODO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Category category = Category.OTHER;
    

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private LocalDateTime updatedAt;
    

    /**
     * Automatically set timestamps before persisting.
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        
        this.updatedAt = LocalDateTime.now();
        
    }

    /**
     * Automatically update the timestamp before updating.
     */
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
        
    }

    // --- Constructors ---

    public Task() {
    }

    public Task(String title, String description, Priority priority, Status status) {
        
        this(title, description, priority, status, null, Category.OTHER);
        
    }

    public Task(String title, String description, Priority priority, Status status, LocalDate dueDate) {
        this(title, description, priority, status, dueDate, Category.OTHER);
    }

    public Task(String title, String description, Priority priority, Status status, LocalDate dueDate, Category category) {
        this.title = title;
        this.description = description;
        this.priority = (priority != null) ? priority : Priority.MEDIUM;
        this.status = (status != null) ? status : Status.TODO;
        this.dueDate = dueDate;
        this.category = (category != null) ? category : Category.OTHER;
    }

    // --- Getters and Setters ---

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Priority getPriority() {
        return priority;
    }

    /**
     * Sets the priority; {@code null} falls back to {@link Priority#MEDIUM} so an explicit
     * JSON {@code null} cannot violate the NOT NULL column.
     */
    public void setPriority(Priority priority) {
        this.priority = (priority != null) ? priority : Priority.MEDIUM;
    }

    public Status getStatus() {
        return status;
    }

    /**
     * Sets the status; {@code null} falls back to {@link Status#TODO}.
     */
    public void setStatus(Status status) {
        this.status = (status != null) ? status : Status.TODO;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = (category != null) ? category : Category.OTHER;
    }

    @Override
    public String toString() {
        return "Task{" +
                "id=" + id +
                ", title='" + title + '\'' +
            
                ", priority=" + priority +
                ", status=" + status +
                ", category=" + category +
                ", dueDate=" + dueDate +
                '}';
    }
}
