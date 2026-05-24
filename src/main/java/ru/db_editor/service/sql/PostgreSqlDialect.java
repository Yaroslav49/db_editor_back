package ru.db_editor.service.sql;

import org.springframework.stereotype.Component;

@Component
public class PostgreSqlDialect extends AbstractSqlDialect {

    @Override
    public String code() {
        return "postgresql";
    }

    @Override
    public String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }
}
