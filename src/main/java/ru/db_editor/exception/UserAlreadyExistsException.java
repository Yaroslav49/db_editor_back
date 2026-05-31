package ru.db_editor.exception;

import org.springframework.http.HttpStatus;

public class UserAlreadyExistsException extends AppException {
    public UserAlreadyExistsException(String login) {
        super(
                "USER_ALREADY_EXISTS",
                "Пользователь с логином '" + login + "' уже существует",
                HttpStatus.CONFLICT
        );
    }
}
