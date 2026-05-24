package ru.db_editor.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class SqlScriptResponse {
    private String sql;
}
