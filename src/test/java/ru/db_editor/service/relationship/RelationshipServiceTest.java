package ru.db_editor.service.relationship;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ru.db_editor.exception.AppException;
import ru.db_editor.model.dto.RelationshipDetailsDto;
import ru.db_editor.model.dto.RelationshipDto;
import ru.db_editor.model.dto.SaveRelationshipRequest;
import ru.db_editor.model.entity.Attribute;
import ru.db_editor.model.entity.Cardinality;
import ru.db_editor.model.entity.DataType;
import ru.db_editor.model.entity.DbTable;
import ru.db_editor.model.entity.Relationship;
import ru.db_editor.model.entity.RelationshipAttribute;
import ru.db_editor.model.entity.Scheme;
import ru.db_editor.model.entity.TypeOption;
import ru.db_editor.model.entity.User;
import ru.db_editor.repository.AttributeRepository;
import ru.db_editor.repository.CardinalityRepository;
import ru.db_editor.repository.RelationshipAttributeRepository;
import ru.db_editor.repository.RelationshipRepository;
import ru.db_editor.repository.SchemeRepository;
import ru.db_editor.repository.TableRepository;
import ru.db_editor.repository.TypeOptionRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RelationshipServiceTest {

    private final AttributeRepository attributeRepository = mock(AttributeRepository.class);
    private final CardinalityRepository cardinalityRepository = mock(CardinalityRepository.class);
    private final RelationshipAttributeRepository relationshipAttributeRepository =
            mock(RelationshipAttributeRepository.class);
    private final RelationshipRepository relationshipRepository = mock(RelationshipRepository.class);
    private final SchemeRepository schemeRepository = mock(SchemeRepository.class);
    private final TableRepository tableRepository = mock(TableRepository.class);
    private final TypeOptionRepository typeOptionRepository = mock(TypeOptionRepository.class);
    private final RelationshipService relationshipService = new RelationshipService(
            attributeRepository,
            cardinalityRepository,
            relationshipAttributeRepository,
            relationshipRepository,
            schemeRepository,
            tableRepository,
            typeOptionRepository
    );

    // Если пользователь создает связь с корректными таблицами и атрибутами, то связь сохраняется с обеими сторонами и возвращается подробное DTO.
    @Test
    void createRelationshipSavesRelationshipAttributesAndReturnsDetails() {
        Scheme scheme = scheme(10, "user");
        DbTable mainTable = table(1, "parent", scheme);
        DbTable slaveTable = table(2, "child", scheme);
        Attribute mainAttribute = attribute(11, "id", mainTable, true);
        Attribute slaveAttribute = attribute(21, "parent_id", slaveTable, false);
        Cardinality cardinality = cardinality(3, "1:N");
        TypeOption cascade = typeOption(4, "CASCADE");
        TypeOption restrict = typeOption(5, "RESTRICT");

        when(schemeRepository.findById(10)).thenReturn(Optional.of(scheme));
        when(tableRepository.findById(1)).thenReturn(Optional.of(mainTable));
        when(tableRepository.findById(2)).thenReturn(Optional.of(slaveTable));
        when(cardinalityRepository.findById(3)).thenReturn(Optional.of(cardinality));
        when(typeOptionRepository.findById(4)).thenReturn(Optional.of(cascade));
        when(typeOptionRepository.findById(5)).thenReturn(Optional.of(restrict));
        when(relationshipRepository.save(any(Relationship.class))).thenAnswer(invocation -> {
            Relationship relationship = invocation.getArgument(0);
            relationship.setId(100);
            return relationship;
        });
        when(attributeRepository.findById(11)).thenReturn(Optional.of(mainAttribute));
        when(attributeRepository.findById(21)).thenReturn(Optional.of(slaveAttribute));
        when(relationshipAttributeRepository.findAllByRelationship_IdOrderByAttribute_IdAsc(100))
                .thenReturn(List.of(
                        relationshipAttribute(100, mainAttribute, true),
                        relationshipAttribute(100, slaveAttribute, false)
                ));

        RelationshipDetailsDto result = relationshipService.createRelationship("user", 10, request());

        assertThat(result.getId()).isEqualTo(100);
        assertThat(result.getName()).isEqualTo("parent_child");
        assertThat(result.getCardinality().getValue()).isEqualTo("1:N");
        assertThat(result.getOnDeleteOption().getValue()).isEqualTo("CASCADE");
        assertThat(result.getOnUpdateOption().getValue()).isEqualTo("RESTRICT");
        assertThat(result.getMainTable().getName()).isEqualTo("parent");
        assertThat(result.getSubTable().getName()).isEqualTo("child");
        assertThat(result.getAttributes().getMain())
                .extracting(attribute -> attribute.getId())
                .containsExactly(11);
        assertThat(result.getAttributes().getSlaves())
                .extracting(attribute -> attribute.getId())
                .containsExactly(21);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<RelationshipAttribute>> savedAttributes = ArgumentCaptor.forClass(List.class);
        verify(relationshipAttributeRepository).saveAll(savedAttributes.capture());
        assertThat(savedAttributes.getValue())
                .extracting(RelationshipAttribute::getFirst)
                .containsExactly(true, false);
    }

    // Если основным атрибутом связи указан не первичный ключ, то создание связи завершается ошибкой валидации.
    @Test
    void createRelationshipRejectsNonPrimaryMainAttribute() {
        Scheme scheme = scheme(10, "user");
        DbTable mainTable = table(1, "parent", scheme);
        DbTable slaveTable = table(2, "child", scheme);

        when(schemeRepository.findById(10)).thenReturn(Optional.of(scheme));
        when(tableRepository.findById(1)).thenReturn(Optional.of(mainTable));
        when(tableRepository.findById(2)).thenReturn(Optional.of(slaveTable));
        when(cardinalityRepository.findById(3)).thenReturn(Optional.of(cardinality(3, "1:N")));
        when(typeOptionRepository.findById(4)).thenReturn(Optional.of(typeOption(4, "CASCADE")));
        when(typeOptionRepository.findById(5)).thenReturn(Optional.of(typeOption(5, "RESTRICT")));
        when(relationshipRepository.save(any(Relationship.class))).thenAnswer(invocation -> {
            Relationship relationship = invocation.getArgument(0);
            relationship.setId(100);
            return relationship;
        });
        when(attributeRepository.findById(11)).thenReturn(Optional.of(attribute(11, "code", mainTable, false)));

        assertThatThrownBy(() -> relationshipService.createRelationship("user", 10, request()))
                .isInstanceOf(AppException.class)
                .hasMessage("Атрибуты основной таблицы должны быть первичными ключами");

        verify(relationshipAttributeRepository, never()).saveAll(any());
    }

    @Test
    void createRelationshipRejectsMissingMainTable() {
        Scheme scheme = scheme(10, "user");
        SaveRelationshipRequest request = request();
        request.setMainTableId(null);

        when(schemeRepository.findById(10)).thenReturn(Optional.of(scheme));

        assertThatThrownBy(() -> relationshipService.createRelationship("user", 10, request))
                .isInstanceOf(AppException.class)
                .hasMessage("Таблица не выбрана");
    }

    @Test
    void createRelationshipRejectsSameMainAndSlaveTables() {
        Scheme scheme = scheme(10, "user");
        SaveRelationshipRequest request = request();
        request.setSubTableId(request.getMainTableId());

        when(schemeRepository.findById(10)).thenReturn(Optional.of(scheme));

        assertThatThrownBy(() -> relationshipService.createRelationship("user", 10, request))
                .isInstanceOf(AppException.class)
                .hasMessage("Нельзя соединить одну таблицу");
    }

    @Test
    void createRelationshipRejectsMissingAttributes() {
        Scheme scheme = scheme(10, "user");
        SaveRelationshipRequest request = request();
        request.getAttributes().setMain(List.of());

        when(schemeRepository.findById(10)).thenReturn(Optional.of(scheme));

        assertThatThrownBy(() -> relationshipService.createRelationship("user", 10, request))
                .isInstanceOf(AppException.class)
                .hasMessage("Атрибуты не выбраны");
    }

    @Test
    void createRelationshipRejectsDifferentAttributeCounts() {
        Scheme scheme = scheme(10, "user");
        SaveRelationshipRequest request = request();
        request.getAttributes().setSlaves(List.of(21, 22));

        when(schemeRepository.findById(10)).thenReturn(Optional.of(scheme));

        assertThatThrownBy(() -> relationshipService.createRelationship("user", 10, request))
                .isInstanceOf(AppException.class)
                .hasMessage("Атрибуты разного типа");
    }

    @Test
    void createRelationshipRejectsDifferentAttributeTypes() {
        Scheme scheme = scheme(10, "user");
        DbTable mainTable = table(1, "parent", scheme);
        DbTable slaveTable = table(2, "child", scheme);

        when(schemeRepository.findById(10)).thenReturn(Optional.of(scheme));
        when(tableRepository.findById(1)).thenReturn(Optional.of(mainTable));
        when(tableRepository.findById(2)).thenReturn(Optional.of(slaveTable));
        when(cardinalityRepository.findById(3)).thenReturn(Optional.of(cardinality(3, "1:N")));
        when(typeOptionRepository.findById(4)).thenReturn(Optional.of(typeOption(4, "CASCADE")));
        when(typeOptionRepository.findById(5)).thenReturn(Optional.of(typeOption(5, "RESTRICT")));
        when(relationshipRepository.save(any(Relationship.class))).thenAnswer(invocation -> {
            Relationship relationship = invocation.getArgument(0);
            relationship.setId(100);
            return relationship;
        });
        when(attributeRepository.findById(11)).thenReturn(Optional.of(attribute(11, "id", mainTable, true, 1)));
        when(attributeRepository.findById(21)).thenReturn(Optional.of(attribute(21, "parent_id", slaveTable, false, 2)));

        assertThatThrownBy(() -> relationshipService.createRelationship("user", 10, request()))
                .isInstanceOf(AppException.class)
                .hasMessage("Атрибуты разного типа");

        verify(relationshipAttributeRepository, never()).saveAll(any());
    }

    @Test
    void updateRelationshipRejectsDifferentAttributeTypes() {
        Scheme scheme = scheme(10, "user");
        DbTable mainTable = table(1, "parent", scheme);
        DbTable slaveTable = table(2, "child", scheme);
        Relationship relationship = relationship(100, "parent_child");

        when(schemeRepository.findById(10)).thenReturn(Optional.of(scheme));
        when(relationshipRepository.findById(100)).thenReturn(Optional.of(relationship));
        when(relationshipAttributeRepository.findAllByRelationship_IdOrderByAttribute_IdAsc(100))
                .thenReturn(List.of(
                        relationshipAttribute(100, attribute(11, "id", mainTable, true), true),
                        relationshipAttribute(100, attribute(21, "parent_id", slaveTable, false), false)
                ));
        when(tableRepository.findById(1)).thenReturn(Optional.of(mainTable));
        when(tableRepository.findById(2)).thenReturn(Optional.of(slaveTable));
        when(cardinalityRepository.findById(3)).thenReturn(Optional.of(cardinality(3, "1:N")));
        when(typeOptionRepository.findById(4)).thenReturn(Optional.of(typeOption(4, "CASCADE")));
        when(typeOptionRepository.findById(5)).thenReturn(Optional.of(typeOption(5, "RESTRICT")));
        when(attributeRepository.findById(11)).thenReturn(Optional.of(attribute(11, "id", mainTable, true, 1)));
        when(attributeRepository.findById(21)).thenReturn(Optional.of(attribute(21, "parent_id", slaveTable, false, 2)));

        assertThatThrownBy(() -> relationshipService.updateRelationship("user", 100, 10, request()))
                .isInstanceOf(AppException.class)
                .hasMessage("Атрибуты разного типа");

        verify(relationshipAttributeRepository, never()).saveAll(any());
    }

    // Если пользователь переименовывает доступную связь, то новое имя сохраняется и возвращается в кратком DTO.
    @Test
    void renameRelationshipSavesNewNameForAccessibleRelationship() {
        Scheme scheme = scheme(10, "user");
        DbTable mainTable = table(1, "parent", scheme);
        DbTable slaveTable = table(2, "child", scheme);
        Relationship relationship = relationship(100, "old_name");

        when(relationshipRepository.findById(100)).thenReturn(Optional.of(relationship));
        when(relationshipAttributeRepository.findAllByRelationship_IdOrderByAttribute_IdAsc(100))
                .thenReturn(List.of(
                        relationshipAttribute(100, attribute(11, "id", mainTable, true), true),
                        relationshipAttribute(100, attribute(21, "parent_id", slaveTable, false), false)
                ));

        RelationshipDto result = relationshipService.renameRelationship("user", 100, "new_name");

        assertThat(result.getId()).isEqualTo(100);
        assertThat(result.getName()).isEqualTo("new_name");
        assertThat(relationship.getName()).isEqualTo("new_name");
        verify(relationshipRepository).save(relationship);
    }

    // Если пользователь запрашивает связь из чужой схемы, то подробная информация не возвращается.
    @Test
    void getRelationshipRejectsRelationshipOutsideScheme() {
        Scheme scheme = scheme(10, "user");
        Scheme otherScheme = scheme(20, "user");
        Relationship relationship = relationship(100, "external");

        when(schemeRepository.findById(10)).thenReturn(Optional.of(scheme));
        when(relationshipRepository.findById(100)).thenReturn(Optional.of(relationship));
        when(relationshipAttributeRepository.findAllByRelationship_IdOrderByAttribute_IdAsc(100))
                .thenReturn(List.of(
                        relationshipAttribute(100, attribute(11, "id", table(1, "parent", otherScheme), true), true),
                        relationshipAttribute(100, attribute(21, "parent_id", table(2, "child", otherScheme), false), false)
                ));

        assertThatThrownBy(() -> relationshipService.getRelationship("user", 100, 10))
                .isInstanceOf(AppException.class)
                .hasMessage("Связь не найдена");
    }

    private SaveRelationshipRequest request() {
        SaveRelationshipRequest request = new SaveRelationshipRequest();
        request.setName("parent_child");
        request.setMainTableId(1);
        request.setSubTableId(2);
        request.setCardinalityId(3);
        request.setOnDeleteOptionId(4);
        request.setOnUpdateOptionId(5);

        ru.db_editor.model.dto.RelationshipAttributeIdsRequest attributes =
                new ru.db_editor.model.dto.RelationshipAttributeIdsRequest();
        attributes.setMain(List.of(11));
        attributes.setSlaves(List.of(21));
        request.setAttributes(attributes);
        return request;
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

    private Attribute attribute(Integer id, String name, DbTable table, Boolean isPk) {
        return attribute(id, name, table, isPk, 1);
    }

    private Attribute attribute(Integer id, String name, DbTable table, Boolean isPk, Integer typeId) {
        Attribute attribute = new Attribute();
        attribute.setId(id);
        attribute.setName(name);
        attribute.setTable(table);
        attribute.setIsPk(isPk);
        attribute.setType(dataType(typeId));
        return attribute;
    }

    private DataType dataType(Integer id) {
        DataType dataType = new DataType();
        dataType.setId(id);
        dataType.setName("type_" + id);
        return dataType;
    }

    private Cardinality cardinality(Integer id, String value) {
        Cardinality cardinality = new Cardinality();
        cardinality.setId(id);
        cardinality.setValue(value);
        return cardinality;
    }

    private TypeOption typeOption(Integer id, String value) {
        TypeOption typeOption = new TypeOption();
        typeOption.setId(id);
        typeOption.setValue(value);
        return typeOption;
    }

    private Relationship relationship(Integer id, String name) {
        Relationship relationship = new Relationship();
        relationship.setId(id);
        relationship.setName(name);
        return relationship;
    }

    private RelationshipAttribute relationshipAttribute(Integer relationshipId, Attribute attribute, Boolean first) {
        Relationship relationship = relationship(relationshipId, "parent_child");
        RelationshipAttribute relationshipAttribute = new RelationshipAttribute();
        relationshipAttribute.setRelationship(relationship);
        relationshipAttribute.setAttribute(attribute);
        relationshipAttribute.setFirst(first);
        return relationshipAttribute;
    }
}
