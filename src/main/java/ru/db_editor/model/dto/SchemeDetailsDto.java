package ru.db_editor.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class SchemeDetailsDto {
    private SchemeDto scheme;
    private List<TableDetailsDto> tables;
    private List<SchemeRelationshipDto> relationships;
}
