package com.example.taskconfig.domain;

import java.util.Objects;
import java.util.UUID;

// 1. Identity Value Object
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

// 2. Description Value Object
public record TaskTypeDesc(String value) {

    private static final int MAX_LENGTH = 500;

    public TaskTypeDesc {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("TaskTypeDesc cannot be null or blank");
        }
        value = value.trim();
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("TaskTypeDesc cannot exceed " + MAX_LENGTH + " characters");
        }
    }
}

// 3. Lifecycle State Value Object
public enum TaskTypeStatus {
    ACTIVE,
    INACTIVE;

    public boolean isActive() {
        return this == ACTIVE;
    }
}

// 3. Short Name Value Object

public record TaskTypeShortName(String value) {

    private static final int MAX_LENGTH = 15;

    public TaskTypeShortName {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("TaskTypeShortName cannot be null or blank");
        }
        value = value.trim();
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("TaskTypeShortName cannot exceed " + MAX_LENGTH + " characters");
        }
    }
}