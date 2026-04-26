package ru.db_editor.model.dto;

import lombok.Data;

import java.util.List;

@Data
public class RelationshipAttributeIdsRequest {
    private List<Integer> main;
    private List<Integer> slaves;
}
