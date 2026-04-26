package ru.db_editor.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.db_editor.model.entity.DbTable;

import java.util.List;

public interface TableRepository extends JpaRepository<DbTable, Integer> {
    List<DbTable> findAllByScheme_IdOrderByIdAsc(Integer schemeId);
}
