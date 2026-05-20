package ru.db_editor.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class SchemeRelationshipDto {
    private Integer id;
    private String name;
    private DictionaryDto cardinality;
    private DictionaryDto onDeleteOption;
    private DictionaryDto onUpdateOption;
    private TableDto mainTable;
    private TableDto subTable;
}
