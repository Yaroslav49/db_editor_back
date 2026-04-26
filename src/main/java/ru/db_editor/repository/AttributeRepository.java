package ru.db_editor.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.db_editor.model.entity.Attribute;

import java.util.List;

public interface AttributeRepository extends JpaRepository<Attribute, Integer> {
    List<Attribute> findAllByTable_IdOrderByIdAsc(Integer tableId);
}
