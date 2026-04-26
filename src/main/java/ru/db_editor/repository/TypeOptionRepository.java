package ru.db_editor.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.db_editor.model.entity.TypeOption;

public interface TypeOptionRepository extends JpaRepository<TypeOption, Integer> {
}
