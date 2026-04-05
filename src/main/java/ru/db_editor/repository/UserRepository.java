package ru.db_editor.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.db_editor.model.entity.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Integer> {
    Optional<User> findByLogin(String login);
}
