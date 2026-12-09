package com.soham.taskmanager.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plain unit tests for the defaults and null handling in {@link Task}.
 */
class TaskTest {

    @Test
    void newTask_hasDefaultPriorityStatusAndCategory() {
        Task task = new Task();

        assertEquals(Task.Priority.MEDIUM, task.getPriority());
        assertEquals(Task.Status.TODO, task.getStatus());
        assertEquals(Task.Category.OTHER, task.getCategory());
        assertNull(task.getDueDate());
    }

    @Test
    void constructor_replacesNullEnumsWithDefaults() {
        Task task = new Task("Title", null, null, null, null, null);

        assertEquals(Task.Priority.MEDIUM, task.getPriority());
        assertEquals(Task.Status.TODO, task.getStatus());
        assertEquals(Task.Category.OTHER, task.getCategory());
    }

    @Test
    void setters_replaceNullEnumsWithDefaults() {
        Task task = new Task("Title", null, Task.Priority.HIGH, Task.Status.DONE, null, Task.Category.WORK);

        task.setPriority(null);
        task.setStatus(null);
        task.setCategory(null);

        assertEquals(Task.Priority.MEDIUM, task.getPriority());
        assertEquals(Task.Status.TODO, task.getStatus());
        assertEquals(Task.Category.OTHER, task.getCategory());
    }

    @Test
    void lifecycleCallbacks_setAndRefreshTimestamps() {
        Task task = new Task("Title", null, Task.Priority.LOW, Task.Status.TODO);

        task.onCreate();
        assertNotNull(task.getCreatedAt());
        assertNotNull(task.getUpdatedAt());

        task.setUpdatedAt(task.getCreatedAt().minusDays(1));
        task.onUpdate();
        assertFalse(task.getUpdatedAt().isBefore(task.getCreatedAt()));
    }

    @Test
    void toString_includesKeyFieldsButNotDescription() {
        Task task = new Task("Pay rent", "secret note", Task.Priority.HIGH, Task.Status.TODO,
                LocalDate.of(2030, 1, 1), Task.Category.FINANCE);

        String text = task.toString();
        assertTrue(text.contains("title='Pay rent'"));
        assertTrue(text.contains("category=FINANCE"));
        assertFalse(text.contains("secret note"));
    }
}
