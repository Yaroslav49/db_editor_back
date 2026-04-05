package ru.db_editor.model.dto;

import lombok.Data;

@Data
public class SaveAttributeRequest {
    private String name;
    private Integer typeId;
    private Boolean isPk;
    private Boolean nullable;
    private Boolean unique;
}
