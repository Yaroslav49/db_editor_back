package ru.db_editor.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class TableDetailsDto {
    private Integer id;
    private String name;
    private List<AttributeDto> attributes;
}
