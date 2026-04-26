package ru.db_editor.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.db_editor.model.entity.RelationshipAttribute;
import ru.db_editor.model.entity.RelationshipAttributeId;

import java.util.List;

public interface RelationshipAttributeRepository extends JpaRepository<RelationshipAttribute, RelationshipAttributeId> {
    List<RelationshipAttribute> findAllByRelationship_IdOrderByAttribute_IdAsc(Integer relationshipId);

    void deleteAllByRelationship_Id(Integer relationshipId);
}
