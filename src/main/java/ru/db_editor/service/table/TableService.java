package ru.db_editor.service.table;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import ru.db_editor.exception.AppException;
import ru.db_editor.model.dto.AttributeDto;
import ru.db_editor.model.dto.SaveAttributeRequest;
import ru.db_editor.model.dto.TableDetailsDto;
import ru.db_editor.model.dto.TableDto;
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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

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
                        "Пользователь не найден",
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
                        "Пользователь не найден",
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
                    "Название таблицы не задано",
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
                    "Таблица не найдена",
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
        validateAttributeTypeRules(request, dataType);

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
                        "Атрибут не найден",
                        HttpStatus.NOT_FOUND
                ));

        validateAttributeAccess(attribute, login);

        DataType dataType = getExistingDataType(request.getTypeId());
        validateAttributeTypeRules(request, dataType);

        attribute.setName(request.getName());
        attribute.setType(dataType);
        attribute.setSize(resolveAttributeSize(dataType, request.getSize()));
        attribute.setIsPk(request.getIsPk());
        attribute.setNullable(request.getNullable());
        attribute.setUnique(request.getUnique());

        attributeRepository.save(attribute);

        return toAttributeDto(attribute);
    }

    public List<AttributeDto> updateAttributes(String login, List<UpdateAttributeRequest> requests) {
        validateAttributeUpdateRequests(requests);

        List<Integer> attributeIds = requests.stream()
                .map(UpdateAttributeRequest::getId)
                .toList();

        Map<Integer, Attribute> attributesById = attributeRepository.findAllById(attributeIds)
                .stream()
                .collect(Collectors.toMap(Attribute::getId, Function.identity()));

        List<Attribute> resultAttributes = new ArrayList<>();
        List<Attribute> changedAttributes = new ArrayList<>();

        for (UpdateAttributeRequest request : requests) {
            Attribute attribute = attributesById.get(request.getId());

            if (attribute == null) {
                continue;
            }

            validateAttributeRequest(request);
            validateAttributeAccess(attribute, login);

            DataType dataType = getExistingDataType(request.getTypeId());
            validateAttributeTypeRules(request, dataType);
            Integer size = resolveAttributeSize(dataType, request.getSize());

            if (isAttributeChanged(attribute, request, dataType, size)) {
                attribute.setName(request.getName());
                attribute.setType(dataType);
                attribute.setSize(size);
                attribute.setIsPk(request.getIsPk());
                attribute.setNullable(request.getNullable());
                attribute.setUnique(request.getUnique());
                changedAttributes.add(attribute);
            }

            resultAttributes.add(attribute);
        }

        if (!changedAttributes.isEmpty()) {
            attributeRepository.saveAll(changedAttributes);
        }

        return resultAttributes.stream()
                .map(this::toAttributeDto)
                .toList();
    }

    public void deleteAttribute(String login, Integer attributeId) {
        Attribute attribute = attributeRepository.findById(attributeId)
                .orElseThrow(() -> new AppException(
                        "ATTRIBUTE_NOT_FOUND",
                        "Атрибут не найден",
                        HttpStatus.NOT_FOUND
                ));

        validateAttributeAccess(attribute, login);

        attributeRepository.delete(attribute);
    }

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

    private DbTable getAccessibleTable(Integer tableId, String login) {
        if (tableId == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Таблица не выбрана",
                    HttpStatus.BAD_REQUEST
            );
        }

        DbTable table = tableRepository.findById(tableId)
                .orElseThrow(() -> new AppException(
                        "TABLE_NOT_FOUND",
                        "Таблица не найдена",
                        HttpStatus.NOT_FOUND
                ));

        if (!table.getScheme().getAuthor().getLogin().equals(login)) {
            throw new AppException(
                    "FORBIDDEN",
                    "Нет доступа к таблице",
                    HttpStatus.FORBIDDEN
            );
        }

        return table;
    }

    private DataType getExistingDataType(Integer typeId) {
        if (typeId == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Тип атрибута не выбран",
                    HttpStatus.BAD_REQUEST
            );
        }

        return dataTypeRepository.findById(typeId)
                .orElseThrow(() -> new AppException(
                        "DATA_TYPE_NOT_FOUND",
                        "Тип атрибута не найден",
                        HttpStatus.NOT_FOUND
                ));
    }

    private void validateAttributeRequest(SaveAttributeRequest request) {
        if (request == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Данные атрибута не переданы",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (request.getName() == null || request.getName().isBlank()) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Название атрибута не задано",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (request.getIsPk() == null || request.getNullable() == null || request.getUnique() == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Не заданы признаки первичного ключа, nullable или unique",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (Boolean.TRUE.equals(request.getIsPk()) && Boolean.TRUE.equals(request.getNullable())) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Атрибут первичного ключа не может быть nullable",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (Boolean.TRUE.equals(request.getIsPk()) && Boolean.FALSE.equals(request.getUnique())) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Атрибут первичного ключа должен быть unique",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private void validateAttributeTypeRules(SaveAttributeRequest request, DataType dataType) {
        if (dataType.getCategoryId() == DataTypeCategory.STRING.getId()
                && request.getSize() != null
                && request.getSize() <= 0) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Размер строкового атрибута должен быть больше 0",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private void validateAttributeUpdateRequests(List<UpdateAttributeRequest> requests) {
        if (requests == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Данные атрибутов не переданы",
                    HttpStatus.BAD_REQUEST
            );
        }

        Set<Integer> ids = new HashSet<>();

        for (UpdateAttributeRequest request : requests) {
            if (request == null || request.getId() == null) {
                throw new AppException(
                        "VALIDATION_ERROR",
                        "Атрибут не выбран",
                        HttpStatus.BAD_REQUEST
                );
            }

            if (!ids.add(request.getId())) {
                throw new AppException(
                        "VALIDATION_ERROR",
                        "Атрибуты не должны повторяться",
                        HttpStatus.BAD_REQUEST
                );
            }
        }
    }

    private void validateAttributeAccess(Attribute attribute, String login) {
        if (!attribute.getTable().getScheme().getAuthor().getLogin().equals(login)) {
            throw new AppException(
                    "FORBIDDEN",
                    "Нет доступа к атрибуту",
                    HttpStatus.FORBIDDEN
            );
        }
    }

    private boolean isAttributeChanged(Attribute attribute, SaveAttributeRequest request, DataType dataType, Integer size) {
        return !Objects.equals(attribute.getName(), request.getName())
                || !Objects.equals(attribute.getType().getId(), dataType.getId())
                || !Objects.equals(attribute.getSize(), size)
                || !Objects.equals(attribute.getIsPk(), request.getIsPk())
                || !Objects.equals(attribute.getNullable(), request.getNullable())
                || !Objects.equals(attribute.getUnique(), request.getUnique());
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
