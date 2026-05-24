package ru.db_editor.service.sql;

import org.springframework.stereotype.Component;

@Component
public class TransactSqlDialect extends AbstractSqlDialect {

    @Override
    public String code() {
        return "tsql";
    }

    @Override
    public String quote(String identifier) {
        return "[" + identifier.replace("]", "]]") + "]";
    }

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

    @Override
    public String referentialAction(String action) {
        if ("RESTRICT".equalsIgnoreCase(action)) {
            return "NO ACTION";
        }

        return super.referentialAction(action);
    }
}
