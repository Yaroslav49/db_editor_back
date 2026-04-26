package ru.db_editor.model.dto;

import lombok.Data;

@Data
public class SaveRelationshipRequest {
    private String name;
    private Integer mainTableId;
    private Integer subTableId;
    private Integer cardinalityId;
    private Integer onDeleteOptionId;
    private Integer onUpdateOptionId;
    private RelationshipAttributeIdsRequest attributes;
}
