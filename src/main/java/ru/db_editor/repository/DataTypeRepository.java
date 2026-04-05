package ru.db_editor.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.db_editor.model.entity.DataType;

public interface DataTypeRepository extends JpaRepository<DataType, Integer> {
}
