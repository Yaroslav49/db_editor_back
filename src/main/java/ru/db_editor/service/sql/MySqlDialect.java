package ru.db_editor.service.sql;

import org.springframework.stereotype.Component;

@Component
public class MySqlDialect extends AbstractSqlDialect {

    @Override
    public String code() {
        return "mysql";
    }

    @Override
    public String quote(String identifier) {
        return "`" + identifier.replace("`", "``") + "`";
    }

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
