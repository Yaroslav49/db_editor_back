package ru.db_editor.exception;

import org.springframework.http.HttpStatus;

public class UserAlreadyExistsException extends AppException {
    public UserAlreadyExistsException(String login) {
        super(
                "USER_ALREADY_EXISTS",
                "User with login '" + login + "' already exists",
                HttpStatus.CONFLICT
        );
    }
}