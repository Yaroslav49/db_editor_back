package ru.db_editor.service.table;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import ru.db_editor.exception.AppException;
import ru.db_editor.model.dto.AttributeDto;
import ru.db_editor.model.dto.SaveAttributeRequest;
import ru.db_editor.model.dto.TableDetailsDto;
import ru.db_editor.model.dto.TableDto;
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

@Service
@RequiredArgsConstructor
public class TableService {

    private final AttributeRepository attributeRepository;
    private final DataTypeRepository dataTypeRepository;
    private final TableRepository tableRepository;
    private final SchemeRepository schemeRepository;
    private final UserRepository userRepository;

    public List<TableDto> getUserTables(String login, Integer schemeId) {
        User user = userRepository.findByLogin(login)
                .orElseThrow(() -> new AppException(
                        "USER_NOT_FOUND",
                        "User not found",
                        HttpStatus.NOT_FOUND
                ));

        Scheme scheme = getAccessibleScheme(schemeId, user.getLogin());

        return tableRepository.findAllByScheme_IdOrderByIdAsc(scheme.getId())
                .stream()
                .map(table -> new TableDto(table.getId(), table.getName()))
                .toList();
    }

    public TableDto createTable(String login, Integer schemeId) {
        User user = userRepository.findByLogin(login)
                .orElseThrow(() -> new AppException(
                        "USER_NOT_FOUND",
                        "User not found",
                        HttpStatus.NOT_FOUND
                ));

        Scheme scheme = getAccessibleScheme(schemeId, user.getLogin());

        DbTable table = new DbTable();
        table.setScheme(scheme);
        table.setName("New table");

        table = tableRepository.save(table);

        table.setName("\u0422\u0430\u0431\u043b\u0438\u0446\u0430 " + table.getId());
        tableRepository.save(table);

        return new TableDto(table.getId(), table.getName());
    }

    public TableDto renameTable(String login, Integer tableId, String newName) {
        DbTable table = getAccessibleTable(tableId, login);

        if (newName == null || newName.isBlank()) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Table name cannot be empty",
                    HttpStatus.BAD_REQUEST
            );
        }

        table.setName(newName);
        tableRepository.save(table);

        return new TableDto(table.getId(), table.getName());
    }

    public void deleteTable(String login, Integer tableId) {
        DbTable table = getAccessibleTable(tableId, login);
        tableRepository.delete(table);
    }

    public TableDetailsDto getTable(String login, Integer tableId, Integer schemeId) {
        Scheme scheme = getAccessibleScheme(schemeId, login);
        DbTable table = getAccessibleTable(tableId, login);

        if (!table.getScheme().getId().equals(scheme.getId())) {
            throw new AppException(
                    "TABLE_NOT_FOUND",
                    "Table not found",
                    HttpStatus.NOT_FOUND
            );
        }

        List<AttributeDto> attributes = attributeRepository.findAllByTable_IdOrderByIdAsc(table.getId())
                .stream()
                .map(this::toAttributeDto)
                .toList();

        return new TableDetailsDto(table.getId(), table.getName(), attributes);
    }

    public AttributeDto createAttribute(String login, Integer tableId, SaveAttributeRequest request) {
        DbTable table = getAccessibleTable(tableId, login);
        validateAttributeRequest(request);

        DataType dataType = getExistingDataType(request.getTypeId());

        Attribute attribute = new Attribute();
        attribute.setTable(table);
        attribute.setType(dataType);
        attribute.setName(request.getName());
        attribute.setSize(resolveAttributeSize(dataType, request.getSize()));
        attribute.setIsPk(request.getIsPk());
        attribute.setNullable(request.getNullable());
        attribute.setUnique(request.getUnique());

        attribute = attributeRepository.save(attribute);

        return toAttributeDto(attribute);
    }

    public AttributeDto updateAttribute(String login, Integer attributeId, SaveAttributeRequest request) {
        validateAttributeRequest(request);

        Attribute attribute = attributeRepository.findById(attributeId)
                .orElseThrow(() -> new AppException(
                        "ATTRIBUTE_NOT_FOUND",
                        "Attribute not found",
                        HttpStatus.NOT_FOUND
                ));

        if (!attribute.getTable().getScheme().getAuthor().getLogin().equals(login)) {
            throw new AppException(
                    "FORBIDDEN",
                    "You don't have access to this attribute",
                    HttpStatus.FORBIDDEN
            );
        }

        DataType dataType = getExistingDataType(request.getTypeId());

        attribute.setName(request.getName());
        attribute.setType(dataType);
        attribute.setSize(resolveAttributeSize(dataType, request.getSize()));
        attribute.setIsPk(request.getIsPk());
        attribute.setNullable(request.getNullable());
        attribute.setUnique(request.getUnique());

        attributeRepository.save(attribute);

        return toAttributeDto(attribute);
    }

    public void deleteAttribute(String login, Integer attributeId) {
        Attribute attribute = attributeRepository.findById(attributeId)
                .orElseThrow(() -> new AppException(
                        "ATTRIBUTE_NOT_FOUND",
                        "Attribute not found",
                        HttpStatus.NOT_FOUND
                ));

        if (!attribute.getTable().getScheme().getAuthor().getLogin().equals(login)) {
            throw new AppException(
                    "FORBIDDEN",
                    "You don't have access to this attribute",
                    HttpStatus.FORBIDDEN
            );
        }

        attributeRepository.delete(attribute);
    }

    private Scheme getAccessibleScheme(Integer schemeId, String login) {
        if (schemeId == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Scheme id is required",
                    HttpStatus.BAD_REQUEST
            );
        }

        Scheme scheme = schemeRepository.findById(schemeId)
                .orElseThrow(() -> new AppException(
                        "SCHEME_NOT_FOUND",
                        "Scheme not found",
                        HttpStatus.NOT_FOUND
                ));

        if (!scheme.getAuthor().getLogin().equals(login)) {
            throw new AppException(
                    "FORBIDDEN",
                    "You don't have access to this scheme",
                    HttpStatus.FORBIDDEN
            );
        }

        return scheme;
    }

    private DbTable getAccessibleTable(Integer tableId, String login) {
        if (tableId == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Table id is required",
                    HttpStatus.BAD_REQUEST
            );
        }

        DbTable table = tableRepository.findById(tableId)
                .orElseThrow(() -> new AppException(
                        "TABLE_NOT_FOUND",
                        "Table not found",
                        HttpStatus.NOT_FOUND
                ));

        if (!table.getScheme().getAuthor().getLogin().equals(login)) {
            throw new AppException(
                    "FORBIDDEN",
                    "You don't have access to this table",
                    HttpStatus.FORBIDDEN
            );
        }

        return table;
    }

    private DataType getExistingDataType(Integer typeId) {
        if (typeId == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Type id is required",
                    HttpStatus.BAD_REQUEST
            );
        }

        return dataTypeRepository.findById(typeId)
                .orElseThrow(() -> new AppException(
                        "DATA_TYPE_NOT_FOUND",
                        "Data type not found",
                        HttpStatus.NOT_FOUND
                ));
    }

    private void validateAttributeRequest(SaveAttributeRequest request) {
        if (request == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Attribute payload is required",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (request.getName() == null || request.getName().isBlank()) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Attribute name cannot be empty",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (request.getIsPk() == null || request.getNullable() == null || request.getUnique() == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Attribute flags are required",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private AttributeDto toAttributeDto(Attribute attribute) {
        return new AttributeDto(
                attribute.getId(),
                attribute.getName(),
                attribute.getType().getId(),
                attribute.getSize(),
                attribute.getIsPk(),
                attribute.getNullable(),
                attribute.getUnique()
        );
    }

    private Integer resolveAttributeSize(DataType dataType, Integer requestedSize) {
        if (dataType.getCategoryId() != DataTypeCategory.STRING.getId()) {
            return null;
        }

        return requestedSize;
    }
}
