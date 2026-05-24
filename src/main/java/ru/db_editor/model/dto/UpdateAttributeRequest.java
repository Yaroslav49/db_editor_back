package ru.db_editor.model.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class UpdateAttributeRequest extends SaveAttributeRequest {
    private Integer id;
}
