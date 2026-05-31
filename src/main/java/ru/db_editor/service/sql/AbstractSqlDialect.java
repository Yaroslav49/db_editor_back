package ru.db_editor.service.sql;

import ru.db_editor.model.enums.DataTypeCategory;
import ru.db_editor.model.entity.DataType;

/**
 * Базовая реализация SQL-диалекта с общей логикой преобразования типов и действий ссылочной целостности.
 */
public abstract class AbstractSqlDialect implements SqlDialect {

    /**
     * Возвращает SQL-представление типа данных с размером, если диалект и категория типа это поддерживают.
     *
     * @param dataType исходный тип данных
     * @param size размер типа данных
     * @return имя типа данных для SQL-скрипта
     */
    @Override
    public String type(DataType dataType, Integer size) {
        String typeName = mapType(dataType.getName());

        if (supportsSize(dataType, typeName) && size != null) {
            return typeName + "(" + size + ")";
        }

        return typeName;
    }

    /**
     * Преобразует имя типа данных в имя, поддерживаемое конкретным диалектом.
     *
     * @param typeName исходное имя типа данных
     * @return имя типа данных для конкретного диалекта
     */
    protected String mapType(String typeName) {
        return typeName;
    }

    /**
     * Преобразует действие ссылочной целостности в стандартную SQL-форму.
     *
     * @param action исходное значение действия
     * @return SQL-представление действия ссылочной целостности
     */
    @Override
    public String referentialAction(String action) {
        return action.replace("_", " ");
    }

    /**
     * Проверяет, можно ли добавить размер к указанному типу данных.
     *
     * @param dataType исходный тип данных
     * @param mappedTypeName имя типа данных после преобразования под диалект
     * @return true, если тип поддерживает указание размера
     */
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
