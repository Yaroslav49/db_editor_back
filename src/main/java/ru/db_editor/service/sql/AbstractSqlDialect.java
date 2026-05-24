package ru.db_editor.service.sql;

import ru.db_editor.model.enums.DataTypeCategory;
import ru.db_editor.model.entity.DataType;

public abstract class AbstractSqlDialect implements SqlDialect {

    @Override
    public String type(DataType dataType, Integer size) {
        String typeName = mapType(dataType.getName());

        if (supportsSize(dataType, typeName) && size != null) {
            return typeName + "(" + size + ")";
        }

        return typeName;
    }

    protected String mapType(String typeName) {
        return typeName;
    }

    @Override
    public String referentialAction(String action) {
        return action.replace("_", " ");
    }

    protected boolean supportsSize(DataType dataType, String mappedTypeName) {
        if (dataType.getCategoryId() == null
                || DataTypeCategory.fromId(dataType.getCategoryId()) != DataTypeCategory.STRING) {
            return false;
        }

        String normalizedType = mappedTypeName.toUpperCase();
        return normalizedType.equals("CHAR")
                || normalizedType.equals("VARCHAR")
                || normalizedType.equals("NCHAR")
                || normalizedType.equals("NVARCHAR");
    }
}
