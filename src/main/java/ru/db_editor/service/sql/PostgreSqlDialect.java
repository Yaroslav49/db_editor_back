package ru.db_editor.service.sql;

import org.springframework.stereotype.Component;

/**
 * SQL-диалект для генерации DDL-скриптов PostgreSQL.
 */
@Component
public class PostgreSqlDialect extends AbstractSqlDialect {

    /**
     * Возвращает код PostgreSQL-диалекта.
     *
     * @return код диалекта
     */
    @Override
    public String code() {
        return "postgresql";
    }

    /**
     * Экранирует идентификатор двойными кавычками по правилам PostgreSQL.
     *
     * @param identifier имя таблицы, столбца или ограничения
     * @return экранированный идентификатор
     */
    @Override
    public String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }
}
