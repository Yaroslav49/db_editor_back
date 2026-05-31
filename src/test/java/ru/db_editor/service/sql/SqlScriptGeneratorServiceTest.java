package ru.db_editor.service.sql;

import org.junit.jupiter.api.Test;
import ru.db_editor.exception.AppException;
import ru.db_editor.model.entity.Attribute;
import ru.db_editor.model.entity.DataType;
import ru.db_editor.model.entity.DbTable;
import ru.db_editor.model.entity.Relationship;
import ru.db_editor.model.entity.RelationshipAttribute;
import ru.db_editor.model.entity.Scheme;
import ru.db_editor.model.entity.TypeOption;
import ru.db_editor.model.entity.User;
import ru.db_editor.model.enums.DataTypeCategory;
import ru.db_editor.repository.AttributeRepository;
import ru.db_editor.repository.RelationshipAttributeRepository;
import ru.db_editor.repository.RelationshipRepository;
import ru.db_editor.repository.SchemeRepository;
import ru.db_editor.repository.TableRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SqlScriptGeneratorServiceTest {

    private final AttributeRepository attributeRepository = mock(AttributeRepository.class);
    private final RelationshipAttributeRepository relationshipAttributeRepository =
            mock(RelationshipAttributeRepository.class);
    private final RelationshipRepository relationshipRepository = mock(RelationshipRepository.class);
    private final SchemeRepository schemeRepository = mock(SchemeRepository.class);
    private final SqlDialectProvider sqlDialectProvider = mock(SqlDialectProvider.class);
    private final TableRepository tableRepository = mock(TableRepository.class);
    private final SqlScriptGeneratorService sqlScriptGeneratorService = new SqlScriptGeneratorService(
            attributeRepository,
            relationshipAttributeRepository,
            relationshipRepository,
            schemeRepository,
            sqlDialectProvider,
            tableRepository
    );

    // Если схема содержит таблицы и корректную связь, то генератор возвращает CREATE TABLE и ALTER TABLE с внешним ключом.
    @Test
    void generateReturnsCreateTablesAndForeignKeys() {
        Scheme scheme = scheme(10, "user");
        DbTable parent = table(1, "parent", scheme);
        DbTable child = table(2, "child", scheme);
        DataType integer = dataType("INTEGER", DataTypeCategory.NUMERIC.getId());
        DataType varchar = dataType("VARCHAR", DataTypeCategory.STRING.getId());
        Attribute parentId = attribute(11, "id", parent, integer, null, true, false, false);
        Attribute parentName = attribute(12, "name", parent, varchar, 50, false, false, true);
        Attribute childId = attribute(21, "id", child, integer, null, true, false, false);
        Attribute childParentId = attribute(22, "parent_id", child, integer, null, false, false, false);
        Relationship relationship = relationship(100, "Parent Child", typeOption("CASCADE"), typeOption("SET_NULL"));

        when(schemeRepository.findById(10)).thenReturn(Optional.of(scheme));
        when(sqlDialectProvider.get("postgresql")).thenReturn(new PostgreSqlDialect());
        when(tableRepository.findAllByScheme_IdOrderByIdAsc(10)).thenReturn(List.of(parent, child));
        when(attributeRepository.findAllByTable_IdOrderByIdAsc(1)).thenReturn(List.of(parentId, parentName));
        when(attributeRepository.findAllByTable_IdOrderByIdAsc(2)).thenReturn(List.of(childId, childParentId));
        when(relationshipRepository.findAllBySchemeId(10)).thenReturn(List.of(relationship));
        when(relationshipAttributeRepository.findAllByRelationship_IdOrderByAttribute_IdAsc(100))
                .thenReturn(List.of(
                        relationshipAttribute(relationship, parentId, true),
                        relationshipAttribute(relationship, childParentId, false)
                ));

        String sql = sqlScriptGeneratorService.generate("user", 10, "postgresql");

        assertThat(sql).isEqualTo("""
                CREATE TABLE "parent" (
                    "id" INTEGER NOT NULL,
                    "name" VARCHAR(50) NOT NULL UNIQUE,
                    PRIMARY KEY ("id")
                );

                CREATE TABLE "child" (
                    "id" INTEGER NOT NULL,
                    "parent_id" INTEGER NOT NULL,
                    PRIMARY KEY ("id")
                );

                ALTER TABLE "child"
                ADD CONSTRAINT "fk_parent_child_100"
                FOREIGN KEY ("parent_id")
                REFERENCES "parent" ("id")
                ON DELETE CASCADE
                ON UPDATE SET NULL;

                """);
    }

    // Если пользователь запрашивает SQL для чужой схемы, то генерация завершается ошибкой доступа.
    @Test
    void generateRejectsSchemeOwnedByAnotherUser() {
        when(schemeRepository.findById(10)).thenReturn(Optional.of(scheme(10, "owner")));

        assertThatThrownBy(() -> sqlScriptGeneratorService.generate("user", 10, "postgresql"))
                .isInstanceOf(AppException.class)
                .hasMessage("Нет доступа к схеме");

        verifyNoInteractions(sqlDialectProvider, tableRepository, relationshipRepository);
    }

    // Если у связи разное количество основных и подчиненных атрибутов, то генерация SQL завершается ошибкой данных связи.
    @Test
    void generateRejectsRelationshipWithDifferentAttributeCounts() {
        Scheme scheme = scheme(10, "user");
        DbTable parent = table(1, "parent", scheme);
        DbTable child = table(2, "child", scheme);
        DataType integer = dataType("INTEGER", DataTypeCategory.NUMERIC.getId());
        Attribute parentId = attribute(11, "id", parent, integer, null, true, false, false);
        Attribute childParentId = attribute(21, "parent_id", child, integer, null, false, false, false);
        Attribute childParentCode = attribute(22, "parent_code", child, integer, null, false, true, false);
        Relationship relationship = relationship(100, "broken", null, null);

        when(schemeRepository.findById(10)).thenReturn(Optional.of(scheme));
        when(sqlDialectProvider.get("postgresql")).thenReturn(new PostgreSqlDialect());
        when(tableRepository.findAllByScheme_IdOrderByIdAsc(10)).thenReturn(List.of(parent, child));
        when(attributeRepository.findAllByTable_IdOrderByIdAsc(1)).thenReturn(List.of(parentId));
        when(attributeRepository.findAllByTable_IdOrderByIdAsc(2)).thenReturn(List.of(childParentId, childParentCode));
        when(relationshipRepository.findAllBySchemeId(10)).thenReturn(List.of(relationship));
        when(relationshipAttributeRepository.findAllByRelationship_IdOrderByAttribute_IdAsc(100))
                .thenReturn(List.of(
                        relationshipAttribute(relationship, parentId, true),
                        relationshipAttribute(relationship, childParentId, false),
                        relationshipAttribute(relationship, childParentCode, false)
                ));

        assertThatThrownBy(() -> sqlScriptGeneratorService.generate("user", 10, "postgresql"))
                .isInstanceOf(AppException.class)
                .hasMessage("Количество атрибутов основной и зависимой таблицы должно совпадать");
    }

    private User user(String login) {
        User user = new User();
        user.setLogin(login);
        return user;
    }

    private Scheme scheme(Integer id, String login) {
        Scheme scheme = new Scheme();
        scheme.setId(id);
        scheme.setAuthor(user(login));
        return scheme;
    }

    private DbTable table(Integer id, String name, Scheme scheme) {
        DbTable table = new DbTable();
        table.setId(id);
        table.setName(name);
        table.setScheme(scheme);
        return table;
    }

    private DataType dataType(String name, Integer categoryId) {
        DataType dataType = new DataType();
        dataType.setName(name);
        dataType.setCategoryId(categoryId);
        return dataType;
    }

    private Attribute attribute(
            Integer id,
            String name,
            DbTable table,
            DataType type,
            Integer size,
            Boolean isPk,
            Boolean nullable,
            Boolean unique
    ) {
        Attribute attribute = new Attribute();
        attribute.setId(id);
        attribute.setName(name);
        attribute.setTable(table);
        attribute.setType(type);
        attribute.setSize(size);
        attribute.setIsPk(isPk);
        attribute.setNullable(nullable);
        attribute.setUnique(unique);
        return attribute;
    }

    private TypeOption typeOption(String value) {
        TypeOption typeOption = new TypeOption();
        typeOption.setValue(value);
        return typeOption;
    }

    private Relationship relationship(Integer id, String name, TypeOption onDeleteOption, TypeOption onUpdateOption) {
        Relationship relationship = new Relationship();
        relationship.setId(id);
        relationship.setName(name);
        relationship.setOnDeleteOption(onDeleteOption);
        relationship.setOnUpdateOption(onUpdateOption);
        return relationship;
    }

    private RelationshipAttribute relationshipAttribute(
            Relationship relationship,
            Attribute attribute,
            Boolean first
    ) {
        RelationshipAttribute relationshipAttribute = new RelationshipAttribute();
        relationshipAttribute.setRelationship(relationship);
        relationshipAttribute.setAttribute(attribute);
        relationshipAttribute.setFirst(first);
        return relationshipAttribute;
    }
}
