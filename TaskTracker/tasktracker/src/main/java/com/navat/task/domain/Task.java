package com.navat.task.domain;

import java.time.Instant;

public class Task {

    private final TaskId id;
    private TaskDesc description;
    private TaskStatus status;
    private final TaskTypeId typeId;
    private final Instant createdAt;
    private Instant modifiedAt;

    public Task(TaskId id, TaskDesc description, TaskStatus status, TaskTypeId typeId) {
        this.id = Objects.requireNonNull(id, "TaskId is required");
        this.description = Objects.requireNonNull(description, "TaskDesc is required");
        this.status = Objects.requireNonNull(status, "TaskStatus is required");
        this.typeId = Objects.requireNonNull(typeId, "TaskTypeId is required");
        this.createdAt = Instant.now();
        this.modifiedAt = Instant.now();
    }


    public static Task create(TaskDesc description, TaskTypeId typeId) {
        return new Task(TaskId.newId(), description, TaskStatus.TODO, typeId);
    }



    public TaskId getId() {
        return id;
    }

    public TaskDesc getDescription() {
        return description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public void updateDescription(TaskDesc newDescription) {
        this.description = Objects.requireNonNull(newDescription, "TaskDesc is required");
        this.modifiedAt = Instant.now();
    }    

    public void start() {
        if (this.status != TaskStatus.TODO) {
            throw new IllegalStateException("Task can only be moved to IN_PROGRESS from TODO");
        }
        this.status = TaskStatus.IN_PROGRESS;
        this.modifiedAt = Instant.now();
    }
    
    public void complete() {
        if (this.status != TaskStatus.IN_PROGRESS) {
            throw new IllegalStateException("Task can only be moved to COMPLETED from IN_PROGRESS");
        }
        this.status = TaskStatus.COMPLETED;
        this.modifiedAt = Instant.now();
    }


}
