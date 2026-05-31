package ru.db_editor.service.sql;

import ru.db_editor.model.entity.DataType;

/**
 * Описывает контракт SQL-диалекта, используемого при генерации DDL-скриптов.
 */
public interface SqlDialect {
    /**
     * Возвращает строковый код диалекта для выбора пользователем или API.
     *
     * @return код SQL-диалекта
     */
    String code();

    /**
     * Экранирует идентификатор базы данных в формате текущего диалекта.
     *
     * @param identifier имя таблицы, столбца или ограничения
     * @return экранированный идентификатор
     */
    String quote(String identifier);

    /**
     * Формирует имя типа данных с учетом особенностей диалекта и размера.
     *
     * @param dataType исходный тип данных из модели приложения
     * @param size размер типа данных, если он задан
     * @return SQL-представление типа данных
     */
    String type(DataType dataType, Integer size);

    /**
     * Преобразует действие ссылочной целостности в синтаксис текущего диалекта.
     *
     * @param action исходное значение действия
     * @return SQL-представление действия ссылочной целостности
     */
    String referentialAction(String action);
}
