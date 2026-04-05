package ru.db_editor.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.db_editor.model.entity.Status;

import java.util.Optional;

public interface StatusRepository extends JpaRepository<Status, Integer> {
    Optional<Status> findByName(String name);
}
