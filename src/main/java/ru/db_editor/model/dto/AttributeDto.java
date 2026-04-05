package ru.db_editor.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AttributeDto {
    private Integer id;
    private String name;
    private Integer typeId;
    private Boolean isPk;
    private Boolean nullable;
    private Boolean unique;
}
