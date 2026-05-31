package ru.db_editor.service.table;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ru.db_editor.exception.AppException;
import ru.db_editor.model.dto.AttributeDto;
import ru.db_editor.model.dto.UpdateAttributeRequest;
import ru.db_editor.model.entity.Attribute;
import ru.db_editor.model.entity.DataType;
import ru.db_editor.model.entity.DbTable;
import ru.db_editor.model.entity.Scheme;
import ru.db_editor.model.entity.User;
import ru.db_editor.model.enums.DataTypeCategory;
import ru.db_editor.repository.AttributeRepository;
import ru.db_editor.repository.DataTypeRepository;
import ru.db_editor.repository.SchemeRepository;
import ru.db_editor.repository.TableRepository;
import ru.db_editor.repository.UserRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TableServiceTest {

    private final AttributeRepository attributeRepository = mock(AttributeRepository.class);
    private final DataTypeRepository dataTypeRepository = mock(DataTypeRepository.class);
    private final TableRepository tableRepository = mock(TableRepository.class);
    private final SchemeRepository schemeRepository = mock(SchemeRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final TableService tableService = new TableService(
            attributeRepository,
            dataTypeRepository,
            tableRepository,
            schemeRepository,
            userRepository
    );

    @Test
    void updateAttributesSkipsMissingAndSavesOnlyChangedAttributes() {
        DataType stringType = dataType(1, DataTypeCategory.STRING.getId());
        Attribute unchangedAttribute = attribute(1, "first", stringType, 255, false, true, false);
        Attribute changedAttribute = attribute(2, "second", stringType, 128, false, true, false);

        when(attributeRepository.findAllById(List.of(1, 999, 2)))
                .thenReturn(List.of(unchangedAttribute, changedAttribute));
        when(dataTypeRepository.findById(1)).thenReturn(Optional.of(stringType));

        List<AttributeDto> result = tableService.updateAttributes("user", List.of(
                updateRequest(1, "first", 1, 255, false, true, false),
                updateRequest(999, "missing", 1, 255, false, true, false),
                updateRequest(2, "changed", 1, 128, false, true, false)
        ));

        assertThat(result)
                .extracting(AttributeDto::getId)
                .containsExactly(1, 2);
        assertThat(changedAttribute.getName()).isEqualTo("changed");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Attribute>> savedAttributes = ArgumentCaptor.forClass(List.class);
        verify(attributeRepository).saveAll(savedAttributes.capture());
        assertThat(savedAttributes.getValue())
                .extracting(Attribute::getId)
                .containsExactly(2);
    }

    @Test
    void updateAttributesRejectsDuplicateIds() {
        assertThatThrownBy(() -> tableService.updateAttributes("user", List.of(
                updateRequest(1, "first", 1, null, false, true, false),
                updateRequest(1, "second", 1, null, false, true, false)
        )))
                .isInstanceOf(AppException.class)
                .hasMessage("Атрибуты не должны повторяться");

        verify(attributeRepository, never()).findAllById(any());
        verify(attributeRepository, never()).saveAll(any());
    }

    @Test
    void updateAttributesRejectsNullablePrimaryKey() {
        DataType stringType = dataType(1, DataTypeCategory.STRING.getId());
        Attribute attribute = attribute(1, "id", stringType, 255, false, true, false);

        when(attributeRepository.findAllById(List.of(1))).thenReturn(List.of(attribute));

        assertThatThrownBy(() -> tableService.updateAttributes("user", List.of(
                updateRequest(1, "id", 1, 255, true, true, true)
        )))
                .isInstanceOf(AppException.class)
                .hasMessage("Атрибут первичного ключа не может быть nullable");

        verify(attributeRepository, never()).saveAll(any());
    }

    @Test
    void updateAttributesRejectsNonUniquePrimaryKey() {
        DataType stringType = dataType(1, DataTypeCategory.STRING.getId());
        Attribute attribute = attribute(1, "id", stringType, 255, false, true, false);

        when(attributeRepository.findAllById(List.of(1))).thenReturn(List.of(attribute));

        assertThatThrownBy(() -> tableService.updateAttributes("user", List.of(
                updateRequest(1, "id", 1, 255, true, false, false)
        )))
                .isInstanceOf(AppException.class)
                .hasMessage("Атрибут первичного ключа должен быть unique");

        verify(attributeRepository, never()).saveAll(any());
    }

    @Test
    void updateAttributesRejectsNonPositiveStringSize() {
        DataType stringType = dataType(1, DataTypeCategory.STRING.getId());
        Attribute attribute = attribute(1, "name", stringType, 255, false, true, false);

        when(attributeRepository.findAllById(List.of(1))).thenReturn(List.of(attribute));
        when(dataTypeRepository.findById(1)).thenReturn(Optional.of(stringType));

        assertThatThrownBy(() -> tableService.updateAttributes("user", List.of(
                updateRequest(1, "name", 1, 0, false, true, false)
        )))
                .isInstanceOf(AppException.class)
                .hasMessage("Размер строкового атрибута должен быть больше 0");

        verify(attributeRepository, never()).saveAll(any());
    }

    @Test
    void updateAttributesIgnoresNonStringSizeValidation() {
        DataType numberType = dataType(1, DataTypeCategory.NUMERIC.getId());
        Attribute attribute = attribute(1, "amount", numberType, null, false, true, false);

        when(attributeRepository.findAllById(List.of(1))).thenReturn(List.of(attribute));
        when(dataTypeRepository.findById(1)).thenReturn(Optional.of(numberType));

        List<AttributeDto> result = tableService.updateAttributes("user", List.of(
                updateRequest(1, "amount", 1, 0, false, true, false)
        ));

        assertThat(result)
                .extracting(AttributeDto::getSize)
                .containsExactly((Integer) null);
        verify(attributeRepository, never()).saveAll(any());
    }

    private UpdateAttributeRequest updateRequest(
            Integer id,
            String name,
            Integer typeId,
            Integer size,
            Boolean isPk,
            Boolean nullable,
            Boolean unique
    ) {
        UpdateAttributeRequest request = new UpdateAttributeRequest();
        request.setId(id);
        request.setName(name);
        request.setTypeId(typeId);
        request.setSize(size);
        request.setIsPk(isPk);
        request.setNullable(nullable);
        request.setUnique(unique);
        return request;
    }

    private Attribute attribute(
            Integer id,
            String name,
            DataType type,
            Integer size,
            Boolean isPk,
            Boolean nullable,
            Boolean unique
    ) {
        Attribute attribute = new Attribute();
        attribute.setId(id);
        attribute.setName(name);
        attribute.setTable(table());
        attribute.setType(type);
        attribute.setSize(size);
        attribute.setIsPk(isPk);
        attribute.setNullable(nullable);
        attribute.setUnique(unique);
        return attribute;
    }

    private DbTable table() {
        User user = new User();
        user.setLogin("user");

        Scheme scheme = new Scheme();
        scheme.setAuthor(user);

        DbTable table = new DbTable();
        table.setScheme(scheme);
        return table;
    }

    private DataType dataType(Integer id, Integer categoryId) {
        DataType dataType = new DataType();
        dataType.setId(id);
        dataType.setCategoryId(categoryId);
        return dataType;
    }
}
