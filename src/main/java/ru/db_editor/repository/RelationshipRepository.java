package ru.db_editor.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.db_editor.model.entity.Relationship;

import java.util.List;

public interface RelationshipRepository extends JpaRepository<Relationship, Integer> {

    @Query("""
            select distinct r from Relationship r
            where exists (
                select 1 from RelationshipAttribute mainAttr
                where mainAttr.relationship = r
                  and mainAttr.first = true
                  and mainAttr.attribute.table.scheme.id = :schemeId
            )
            and exists (
                select 1 from RelationshipAttribute slaveAttr
                where slaveAttr.relationship = r
                  and slaveAttr.first = false
                  and slaveAttr.attribute.table.scheme.id = :schemeId
            )
            order by r.id asc
            """)
    List<Relationship> findAllBySchemeId(@Param("schemeId") Integer schemeId);
}
