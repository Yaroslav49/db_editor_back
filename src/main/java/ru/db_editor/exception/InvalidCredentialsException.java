package ru.db_editor.exception;

import org.springframework.http.HttpStatus;

public class InvalidCredentialsException extends AppException {
    public InvalidCredentialsException() {
        super(
                "INVALID_CREDENTIALS",
                "Invalid login or password",
                HttpStatus.UNAUTHORIZED
        );
    }
}
