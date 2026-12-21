package com.navat.task.domain;

public record TaskId(UUID value) {

    public TaskId {
        Objects.requireNonNull(value, "TaskId cannot be null");
    }

    public static TaskId newId() {
        return new TaskId(UUID.randomUUID());
    }

    public static TaskId from(String rawUuid) {
        Objects.requireNonNull(rawUuid, "TaskId string cannot be null");
        return new TaskId(UUID.fromString(rawUuid));
    }


}

public record TaskDesc(String value) {

    private static final int MAX_LENGTH = 500;

    public TaskDesc {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("TaskDesc cannot be null or blank");
        }
        value = value.trim();
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("TaskDesc cannot exceed " + MAX_LENGTH + " characters");
        }
    }
}


public enum TaskStatus {
    TODO,
    IN_PROGRESS,
    COMPLETED;

    public boolean isPending() {
        return this == TODO;
    }

    public boolean isInProgress() {
        return this == IN_PROGRESS;
    }

    public boolean isCompleted() {
        return this == COMPLETED;
    }


}

// 4. Task Type Id Value Object ( duplicate of TaskTypeId in TaskType domain, but kept here for Task domain isolation)
public record TaskTypeId(UUID value) {

    public TaskTypeId {
        Objects.requireNonNull(value, "TaskTypeId cannot be null");
    }

    public static TaskTypeId newId() {
        return new TaskTypeId(UUID.randomUUID());
    }

    public static TaskTypeId from(String rawUuid) {
        Objects.requireNonNull(rawUuid, "TaskTypeId string cannot be null");
        return new TaskTypeId(UUID.fromString(rawUuid));
    }
}