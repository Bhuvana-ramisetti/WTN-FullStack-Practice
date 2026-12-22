package com.wtn.student.entity;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum Role {
    ADMIN,
    FACULTY,
    STUDENT;

    @JsonCreator
    public static Role fromValue(String value) {
        if (value == null || value.isBlank()) {
            return STUDENT;
        }
        return Role.valueOf(value.trim().toUpperCase());
    }
}
