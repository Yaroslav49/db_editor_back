package ru.db_editor.model.dto;

import lombok.Data;

@Data
public class AuthRequest {
    private String login;
    private String password;
}