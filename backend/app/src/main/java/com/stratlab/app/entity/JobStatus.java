package com.stratlab.app.entity;

/** Състояние на задача в опашката (тип {@code job_status} в базата). */
public enum JobStatus {
    QUEUED,
    RUNNING,
    DONE,
    FAILED
}
