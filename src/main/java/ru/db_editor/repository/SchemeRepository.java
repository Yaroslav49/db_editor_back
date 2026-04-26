package ru.db_editor.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.db_editor.model.entity.Scheme;

import java.util.List;

public interface SchemeRepository extends JpaRepository<Scheme, Integer> {
    List<Scheme> findAllByAuthor_IdOrderByIdAsc(Integer userId);
}
