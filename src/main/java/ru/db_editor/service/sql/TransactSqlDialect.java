package ru.db_editor.service.sql;

import org.springframework.stereotype.Component;

/**
 * SQL-диалект для генерации DDL-скриптов Transact-SQL.
 */
@Component
public class TransactSqlDialect extends AbstractSqlDialect {

    /**
     * Возвращает код Transact-SQL-диалекта.
     *
     * @return код диалекта
     */
    @Override
    public String code() {
        return "tsql";
    }

    /**
     * Экранирует идентификатор квадратными скобками по правилам Transact-SQL.
     *
     * @param identifier имя таблицы, столбца или ограничения
     * @return экранированный идентификатор
     */
    @Override
    public String quote(String identifier) {
        return "[" + identifier.replace("]", "]]") + "]";
    }

    /**
     * Преобразует тип данных в ближайший поддерживаемый тип Transact-SQL.
     *
     * @param typeName исходное имя типа данных
     * @return имя типа данных для Transact-SQL
     */
    @Override
    protected String mapType(String typeName) {
        return switch (typeName.toUpperCase()) {
            case "DOUBLE PRECISION" -> "REAL";
            case "TEXT", "INTERVAL" -> "NVARCHAR(MAX)";
            case "TIMESTAMP" -> "DATETIME2";
            case "BOOLEAN" -> "BIT";
            default -> typeName;
        };
    }

    /**
     * Преобразует действие ссылочной целостности с учетом ограничений Transact-SQL.
     *
     * @param action исходное значение действия
     * @return SQL-представление действия ссылочной целостности
     */
    @Override
    public String referentialAction(String action) {
        if ("RESTRICT".equalsIgnoreCase(action)) {
            return "NO ACTION";
        }

        return super.referentialAction(action);
    }
}
