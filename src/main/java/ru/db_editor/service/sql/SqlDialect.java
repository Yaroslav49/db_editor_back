package ru.db_editor.service.sql;

import ru.db_editor.model.entity.DataType;

public interface SqlDialect {
    String code();

    String quote(String identifier);

    String type(DataType dataType, Integer size);

    String referentialAction(String action);
}
