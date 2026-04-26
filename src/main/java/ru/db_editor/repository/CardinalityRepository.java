package ru.db_editor.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.db_editor.model.entity.Cardinality;

public interface CardinalityRepository extends JpaRepository<Cardinality, Integer> {
}
