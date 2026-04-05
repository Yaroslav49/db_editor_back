package ru.db_editor.service.table;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import ru.db_editor.exception.AppException;
import ru.db_editor.model.dto.TableDto;
import ru.db_editor.model.entity.DbTable;
import ru.db_editor.model.entity.Scheme;
import ru.db_editor.model.entity.User;
import ru.db_editor.repository.SchemeRepository;
import ru.db_editor.repository.TableRepository;
import ru.db_editor.repository.UserRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TableService {

    private final TableRepository tableRepository;
    private final SchemeRepository schemeRepository;
    private final UserRepository userRepository;

    public List<TableDto> getUserTables(String login, Integer schemeId) {
        User user = userRepository.findByLogin(login)
                .orElseThrow(() -> new AppException(
                        "USER_NOT_FOUND",
                        "User not found",
                        HttpStatus.NOT_FOUND
                ));

        Scheme scheme = getAccessibleScheme(schemeId, user.getLogin());

        return tableRepository.findAllByScheme_Id(scheme.getId())
                .stream()
                .map(table -> new TableDto(table.getId(), table.getName()))
                .toList();
    }

    public TableDto createTable(String login, Integer schemeId) {
        User user = userRepository.findByLogin(login)
                .orElseThrow(() -> new AppException(
                        "USER_NOT_FOUND",
                        "User not found",
                        HttpStatus.NOT_FOUND
                ));

        Scheme scheme = getAccessibleScheme(schemeId, user.getLogin());

        DbTable table = new DbTable();
        table.setScheme(scheme);
        table.setName("New table");

        table = tableRepository.save(table);

        table.setName("Таблица " + table.getId());
        tableRepository.save(table);

        return new TableDto(table.getId(), table.getName());
    }

    public TableDto renameTable(String login, Integer tableId, String newName) {
        DbTable table = tableRepository.findById(tableId)
                .orElseThrow(() -> new AppException(
                        "TABLE_NOT_FOUND",
                        "Table not found",
                        HttpStatus.NOT_FOUND
                ));

        if (!table.getScheme().getAuthor().getLogin().equals(login)) {
            throw new AppException(
                    "FORBIDDEN",
                    "You don't have access to this table",
                    HttpStatus.FORBIDDEN
            );
        }

        if (newName == null || newName.isBlank()) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Table name cannot be empty",
                    HttpStatus.BAD_REQUEST
            );
        }

        table.setName(newName);
        tableRepository.save(table);

        return new TableDto(table.getId(), table.getName());
    }

    public void deleteTable(String login, Integer tableId) {
        DbTable table = tableRepository.findById(tableId)
                .orElseThrow(() -> new AppException(
                        "TABLE_NOT_FOUND",
                        "Table not found",
                        HttpStatus.NOT_FOUND
                ));

        if (!table.getScheme().getAuthor().getLogin().equals(login)) {
            throw new AppException(
                    "FORBIDDEN",
                    "You don't have access to this table",
                    HttpStatus.FORBIDDEN
            );
        }

        tableRepository.delete(table);
    }

    private Scheme getAccessibleScheme(Integer schemeId, String login) {
        if (schemeId == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Scheme id is required",
                    HttpStatus.BAD_REQUEST
            );
        }

        Scheme scheme = schemeRepository.findById(schemeId)
                .orElseThrow(() -> new AppException(
                        "SCHEME_NOT_FOUND",
                        "Scheme not found",
                        HttpStatus.NOT_FOUND
                ));

        if (!scheme.getAuthor().getLogin().equals(login)) {
            throw new AppException(
                    "FORBIDDEN",
                    "You don't have access to this scheme",
                    HttpStatus.FORBIDDEN
            );
        }

        return scheme;
    }
}
