package ru.db_editor.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import lombok.Getter;
import lombok.Setter;

@Entity
@jakarta.persistence.Table(name = "relationship_attributes")
@Getter
@Setter
public class RelationshipAttribute {

    @EmbeddedId
    private RelationshipAttributeId id;

    @ManyToOne
    @MapsId("relationId")
    @JoinColumn(name = "relation_id")
    private Relationship relationship;

    @ManyToOne
    @MapsId("attributeId")
    @JoinColumn(name = "attribute_id")
    private Attribute attribute;

    @Column(name = "is_first")
    private Boolean first;
}
