package ru.db_editor.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class DataTypeDto {
    private Integer id;
    private String name;
    private Integer categoryId;
    private Integer size;
}
