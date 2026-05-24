package ru.db_editor.service.sql;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import ru.db_editor.exception.AppException;

import java.util.List;
import java.util.Locale;

@Component
@RequiredArgsConstructor
public class SqlDialectProvider {

    private final List<SqlDialect> dialects;

    public SqlDialect get(String dialectCode) {
        if (dialectCode == null || dialectCode.isBlank()) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "SQL dialect is required",
                    HttpStatus.BAD_REQUEST
            );
        }

        String normalizedDialectCode = dialectCode.toLowerCase(Locale.ROOT);
        return dialects.stream()
                .filter(dialect -> dialect.code().equals(normalizedDialectCode))
                .findFirst()
                .orElseThrow(() -> new AppException(
                        "UNSUPPORTED_SQL_DIALECT",
                        "Supported SQL dialects: postgresql, tsql, mysql",
                        HttpStatus.BAD_REQUEST
                ));
    }
}
