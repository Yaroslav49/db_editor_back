package ru.db_editor.service.sql;

import org.springframework.stereotype.Component;

/**
 * SQL-диалект для генерации DDL-скриптов MySQL.
 */
@Component
public class MySqlDialect extends AbstractSqlDialect {

    /**
     * Возвращает код MySQL-диалекта.
     *
     * @return код диалекта
     */
    @Override
    public String code() {
        return "mysql";
    }

    /**
     * Экранирует идентификатор обратными кавычками по правилам MySQL.
     *
     * @param identifier имя таблицы, столбца или ограничения
     * @return экранированный идентификатор
     */
    @Override
    public String quote(String identifier) {
        return "`" + identifier.replace("`", "``") + "`";
    }

    /**
     * Преобразует тип данных в ближайший поддерживаемый тип MySQL.
     *
     * @param typeName исходное имя типа данных
     * @return имя типа данных для MySQL
     */
    @Override
    protected String mapType(String typeName) {
        return switch (typeName.toUpperCase()) {
            case "DOUBLE PRECISION" -> "REAL";
            case "TIMESTAMP" -> "DATETIME";
            case "BOOLEAN" -> "BOOL";
            case "INTERVAL" -> "TEXT";
            default -> typeName;
        };
    }
}
