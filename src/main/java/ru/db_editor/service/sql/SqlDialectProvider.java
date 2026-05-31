package ru.db_editor.service.sql;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import ru.db_editor.exception.AppException;

import java.util.List;
import java.util.Locale;

/**
 * Компонент для поиска зарегистрированного SQL-диалекта по его коду.
 */
@Component
@RequiredArgsConstructor
public class SqlDialectProvider {

    private final List<SqlDialect> dialects;

    /**
     * Возвращает SQL-диалект по переданному коду.
     *
     * @param dialectCode код SQL-диалекта
     * @return найденный SQL-диалект
     */
    public SqlDialect get(String dialectCode) {
        if (dialectCode == null || dialectCode.isBlank()) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "SQL-диалект не выбран",
                    HttpStatus.BAD_REQUEST
            );
        }

        String normalizedDialectCode = dialectCode.toLowerCase(Locale.ROOT);
        return dialects.stream()
                .filter(dialect -> dialect.code().equals(normalizedDialectCode))
                .findFirst()
                .orElseThrow(() -> new AppException(
                        "UNSUPPORTED_SQL_DIALECT",
                        "Поддерживаемые SQL-диалекты: postgresql, tsql, mysql",
                        HttpStatus.BAD_REQUEST
                ));
    }
}
