package ru.db_editor.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RelationshipAttributeId implements Serializable {

    @Column(name = "relation_id")
    private Integer relationId;

    @Column(name = "attribute_id")
    private Integer attributeId;
}
