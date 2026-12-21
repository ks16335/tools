package com.example.taskconfig.domain;

import java.util.Objects;

public class TaskType {

    private final TaskTypeId id;
    private TaskTypeDesc description;
    private TaskTypeStatus status;
    private final TaskTypeShortName shortName;

    // Private constructor: forces all creation through controlled entry points
    private TaskType(TaskTypeId id, TaskTypeDesc description, TaskTypeStatus status, TaskTypeShortName shortName) {
        this.id = Objects.requireNonNull(id, "TaskTypeId is required");
        this.description = Objects.requireNonNull(description, "TaskTypeDesc is required");
        this.status = Objects.requireNonNull(status, "TaskTypeStatus is required");
        this.shortName = Objects.requireNonNull(shortName, "TaskTypeShortName is required");
    }

    // 1. Factory Method for brand-new TaskTypes (Enforces initial ACTIVE invariant)
    public static TaskType define(TaskTypeDesc description, TaskTypeShortName shortName) {
        return new TaskType(TaskTypeId.newId(), description, TaskTypeStatus.ACTIVE, shortName);
    }

    // 2. Reconstitution Method (Used by Repository when loading existing rows from DB)
    public static TaskType reconstitute(TaskTypeId id, TaskTypeDesc description, TaskTypeStatus status, TaskTypeShortName shortName) {
        return new TaskType(id, description, status, shortName);
    }

    // --- Domain Behaviors (Controlled State Mutations) ---

    public void updateDescription(TaskTypeDesc newDescription) {
        if (!this.status.isActive()) {
            throw new IllegalStateException("Cannot update description of an INACTIVE TaskType");
        }
        this.description = Objects.requireNonNull(newDescription, "New description is required");
    }

    public void deactivate() {
        if (!this.status.isActive()) {
            throw new IllegalStateException("TaskType is already INACTIVE");
        }
        this.status = TaskTypeStatus.INACTIVE;
    }

    // --- Read-Only Accessors (No public setters!) ---

    public TaskTypeId id() {
        return id;
    }

    public TaskTypeDesc description() {
        return description;
    }

    public TaskTypeStatus status() {
        return status;
    }

    // --- Entity Identity Equality (Two TaskTypes are the same iff their IDs match) ---

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TaskType other)) return false;
        return this.id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
