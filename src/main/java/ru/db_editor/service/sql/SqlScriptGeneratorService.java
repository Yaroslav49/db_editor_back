package ru.db_editor.service.sql;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import ru.db_editor.exception.AppException;
import ru.db_editor.model.entity.Attribute;
import ru.db_editor.model.entity.DbTable;
import ru.db_editor.model.entity.Relationship;
import ru.db_editor.model.entity.RelationshipAttribute;
import ru.db_editor.model.entity.Scheme;
import ru.db_editor.model.entity.TypeOption;
import ru.db_editor.repository.AttributeRepository;
import ru.db_editor.repository.RelationshipAttributeRepository;
import ru.db_editor.repository.RelationshipRepository;
import ru.db_editor.repository.SchemeRepository;
import ru.db_editor.repository.TableRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Сервис генерации SQL-скриптов создания таблиц и связей для схемы пользователя.
 */
@Service
@RequiredArgsConstructor
public class SqlScriptGeneratorService {

    private final AttributeRepository attributeRepository;
    private final RelationshipAttributeRepository relationshipAttributeRepository;
    private final RelationshipRepository relationshipRepository;
    private final SchemeRepository schemeRepository;
    private final SqlDialectProvider sqlDialectProvider;
    private final TableRepository tableRepository;

    /**
     * Генерирует SQL-скрипт для указанной схемы в выбранном SQL-диалекте.
     *
     * @param login логин пользователя, запрашивающего генерацию
     * @param schemeId идентификатор схемы
     * @param dialectCode код SQL-диалекта
     * @return DDL-скрипт для создания таблиц и внешних ключей
     */
    public String generate(String login, Integer schemeId, String dialectCode) {
        Scheme scheme = getAccessibleScheme(schemeId, login);
        SqlDialect dialect = sqlDialectProvider.get(dialectCode);

        List<DbTable> tables = tableRepository.findAllByScheme_IdOrderByIdAsc(scheme.getId());
        List<Relationship> relationships = relationshipRepository.findAllBySchemeId(scheme.getId())
                .stream()
                .filter(relationship -> isRelationshipInScheme(relationship.getId(), scheme.getId()))
                .toList();

        StringBuilder sql = new StringBuilder();
        appendCreateTables(sql, dialect, tables);
        appendRelationships(sql, dialect, relationships, scheme.getId());

        return sql.toString();
    }

    /**
     * Добавляет в SQL-скрипт инструкции создания таблиц.
     *
     * @param sql формируемый SQL-скрипт
     * @param dialect выбранный SQL-диалект
     * @param tables список таблиц схемы
     */
    private void appendCreateTables(StringBuilder sql, SqlDialect dialect, List<DbTable> tables) {
        for (DbTable table : tables) {
            List<Attribute> attributes = attributeRepository.findAllByTable_IdOrderByIdAsc(table.getId());

            sql.append("CREATE TABLE ")
                    .append(dialect.quote(table.getName()))
                    .append(" (\n");

            List<String> tableParts = new ArrayList<>();
            attributes.forEach(attribute -> tableParts.add("    " + buildColumnDefinition(dialect, attribute)));

            List<Attribute> primaryKeyAttributes = attributes.stream()
                    .filter(attribute -> Boolean.TRUE.equals(attribute.getIsPk()))
                    .toList();

            if (!primaryKeyAttributes.isEmpty()) {
                tableParts.add("    PRIMARY KEY (" + joinAttributeNames(dialect, primaryKeyAttributes) + ")");
            }

            sql.append(String.join(",\n", tableParts));
            sql.append("\n);\n\n");
        }
    }

    /**
     * Формирует SQL-описание отдельного столбца таблицы.
     *
     * @param dialect выбранный SQL-диалект
     * @param attribute атрибут таблицы
     * @return SQL-описание столбца
     */
    private String buildColumnDefinition(SqlDialect dialect, Attribute attribute) {
        StringBuilder column = new StringBuilder();
        column.append(dialect.quote(attribute.getName()))
                .append(" ")
                .append(dialect.type(attribute.getType(), attribute.getSize()));

        if (Boolean.FALSE.equals(attribute.getNullable())) {
            column.append(" NOT NULL");
        }

        if (Boolean.TRUE.equals(attribute.getUnique())) {
            column.append(" UNIQUE");
        }

        return column.toString();
    }

    /**
     * Добавляет в SQL-скрипт инструкции создания внешних ключей для связей таблиц.
     *
     * @param sql формируемый SQL-скрипт
     * @param dialect выбранный SQL-диалект
     * @param relationships список связей
     * @param schemeId идентификатор схемы
     */
    private void appendRelationships(
            StringBuilder sql,
            SqlDialect dialect,
            List<Relationship> relationships,
            Integer schemeId
    ) {
        for (Relationship relationship : relationships) {
            List<RelationshipAttribute> relationshipAttributes =
                    relationshipAttributeRepository.findAllByRelationship_IdOrderByAttribute_IdAsc(relationship.getId());

            List<Attribute> mainAttributes = resolveAttributes(relationshipAttributes, true, schemeId);
            List<Attribute> slaveAttributes = resolveAttributes(relationshipAttributes, false, schemeId);

            if (mainAttributes.size() != slaveAttributes.size()) {
                throw new AppException(
                        "RELATIONSHIP_DATA_ERROR",
                        "Количество атрибутов основной и зависимой таблицы должно совпадать",
                        HttpStatus.CONFLICT
                );
            }

            DbTable mainTable = resolveSingleTable(mainAttributes);
            DbTable slaveTable = resolveSingleTable(slaveAttributes);

            sql.append("ALTER TABLE ")
                    .append(dialect.quote(slaveTable.getName()))
                    .append("\nADD CONSTRAINT ")
                    .append(dialect.quote(buildConstraintName(relationship)))
                    .append("\nFOREIGN KEY (")
                    .append(joinAttributeNames(dialect, slaveAttributes))
                    .append(")\nREFERENCES ")
                    .append(dialect.quote(mainTable.getName()))
                    .append(" (")
                    .append(joinAttributeNames(dialect, mainAttributes))
                    .append(")");

            appendTypeOption(sql, dialect, "DELETE", relationship.getOnDeleteOption());
            appendTypeOption(sql, dialect, "UPDATE", relationship.getOnUpdateOption());

            sql.append(";\n\n");
        }
    }

    /**
     * Добавляет действие ссылочной целостности для операции удаления или обновления.
     *
     * @param sql формируемый SQL-скрипт
     * @param dialect выбранный SQL-диалект
     * @param operation SQL-операция, для которой добавляется действие
     * @param typeOption выбранная опция действия
     */
    private void appendTypeOption(StringBuilder sql, SqlDialect dialect, String operation, TypeOption typeOption) {
        if (typeOption == null) {
            return;
        }

        sql.append("\nON ")
                .append(operation)
                .append(" ")
                .append(dialect.referentialAction(typeOption.getValue()));
    }

    /**
     * Получает атрибуты одной стороны связи, относящиеся к указанной схеме.
     *
     * @param relationshipAttributes атрибуты связи
     * @param first признак основной стороны связи
     * @param schemeId идентификатор схемы
     * @return список атрибутов выбранной стороны связи
     */
    private List<Attribute> resolveAttributes(
            List<RelationshipAttribute> relationshipAttributes,
            boolean first,
            Integer schemeId
    ) {
        return relationshipAttributes.stream()
                .filter(attribute -> Boolean.valueOf(first).equals(attribute.getFirst()))
                .map(RelationshipAttribute::getAttribute)
                .filter(attribute -> attribute.getTable().getScheme().getId().equals(schemeId))
                .toList();
    }

    /**
     * Определяет единственную таблицу, которой принадлежат переданные атрибуты.
     *
     * @param attributes список атрибутов одной стороны связи
     * @return таблица, которой принадлежат атрибуты
     */
    private DbTable resolveSingleTable(List<Attribute> attributes) {
        List<DbTable> tables = attributes.stream()
                .map(Attribute::getTable)
                .distinct()
                .toList();

        if (tables.size() != 1) {
            throw new AppException(
                    "RELATIONSHIP_DATA_ERROR",
                    "Атрибуты связи должны принадлежать одной таблице на каждой стороне",
                    HttpStatus.CONFLICT
            );
        }

        return tables.get(0);
    }

    /**
     * Объединяет имена атрибутов в SQL-список с учетом экранирования диалекта.
     *
     * @param dialect выбранный SQL-диалект
     * @param attributes список атрибутов
     * @return строка с перечислением имен атрибутов
     */
    private String joinAttributeNames(SqlDialect dialect, List<Attribute> attributes) {
        return attributes.stream()
                .map(attribute -> dialect.quote(attribute.getName()))
                .collect(Collectors.joining(", "));
    }

    /**
     * Формирует имя ограничения внешнего ключа на основе названия и идентификатора связи.
     *
     * @param relationship связь, для которой создается ограничение
     * @return имя ограничения внешнего ключа
     */
    private String buildConstraintName(Relationship relationship) {
        String relationshipName = relationship.getName();
        if (relationshipName == null || relationshipName.isBlank()) {
            relationshipName = "relationship_" + relationship.getId();
        }

        String normalizedName = relationshipName.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9_]+", "_")
                .replaceAll("^_+|_+$", "");

        if (normalizedName.isBlank()) {
            normalizedName = "relationship";
        }

        return "fk_" + normalizedName + "_" + relationship.getId();
    }

    /**
     * Загружает схему и проверяет, что она доступна указанному пользователю.
     *
     * @param schemeId идентификатор схемы
     * @param login логин пользователя
     * @return доступная пользователю схема
     */
    private Scheme getAccessibleScheme(Integer schemeId, String login) {
        if (schemeId == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Схема не выбрана",
                    HttpStatus.BAD_REQUEST
            );
        }

        Scheme scheme = schemeRepository.findById(schemeId)
                .orElseThrow(() -> new AppException(
                        "SCHEME_NOT_FOUND",
                        "Схема не найдена",
                        HttpStatus.NOT_FOUND
                ));

        if (!scheme.getAuthor().getLogin().equals(login)) {
            throw new AppException(
                    "FORBIDDEN",
                    "Нет доступа к схеме",
                    HttpStatus.FORBIDDEN
            );
        }

        return scheme;
    }

    /**
     * Проверяет, что обе стороны связи полностью принадлежат указанной схеме.
     *
     * @param relationshipId идентификатор связи
     * @param schemeId идентификатор схемы
     * @return true, если связь относится к указанной схеме
     */
    private boolean isRelationshipInScheme(Integer relationshipId, Integer schemeId) {
        List<RelationshipAttribute> attributes =
                relationshipAttributeRepository.findAllByRelationship_IdOrderByAttribute_IdAsc(relationshipId);

        boolean hasMain = attributes.stream()
                .anyMatch(attribute -> Boolean.TRUE.equals(attribute.getFirst())
                        && attribute.getAttribute().getTable().getScheme().getId().equals(schemeId));

        boolean hasSlave = attributes.stream()
                .anyMatch(attribute -> Boolean.FALSE.equals(attribute.getFirst())
                        && attribute.getAttribute().getTable().getScheme().getId().equals(schemeId));

        boolean allInScheme = attributes.stream()
                .allMatch(attribute -> attribute.getAttribute().getTable().getScheme().getId().equals(schemeId));

        return hasMain && hasSlave && allInScheme;
    }
}
