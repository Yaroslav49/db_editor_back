package ru.db_editor.service.relationship;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.db_editor.exception.AppException;
import ru.db_editor.model.dto.DictionaryDto;
import ru.db_editor.model.dto.RelationshipAttributeDto;
import ru.db_editor.model.dto.RelationshipAttributeIdsRequest;
import ru.db_editor.model.dto.RelationshipAttributesDto;
import ru.db_editor.model.dto.RelationshipDetailsDto;
import ru.db_editor.model.dto.RelationshipDto;
import ru.db_editor.model.dto.SaveRelationshipRequest;
import ru.db_editor.model.dto.TableDto;
import ru.db_editor.model.entity.Attribute;
import ru.db_editor.model.entity.Cardinality;
import ru.db_editor.model.entity.DbTable;
import ru.db_editor.model.entity.Relationship;
import ru.db_editor.model.entity.RelationshipAttribute;
import ru.db_editor.model.entity.RelationshipAttributeId;
import ru.db_editor.model.entity.Scheme;
import ru.db_editor.model.entity.TypeOption;
import ru.db_editor.repository.AttributeRepository;
import ru.db_editor.repository.CardinalityRepository;
import ru.db_editor.repository.RelationshipAttributeRepository;
import ru.db_editor.repository.RelationshipRepository;
import ru.db_editor.repository.SchemeRepository;
import ru.db_editor.repository.TableRepository;
import ru.db_editor.repository.TypeOptionRepository;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Сервис управления связями между таблицами схемы.
 */
@Service
@RequiredArgsConstructor
public class RelationshipService {

    private final AttributeRepository attributeRepository;
    private final CardinalityRepository cardinalityRepository;
    private final RelationshipAttributeRepository relationshipAttributeRepository;
    private final RelationshipRepository relationshipRepository;
    private final SchemeRepository schemeRepository;
    private final TableRepository tableRepository;
    private final TypeOptionRepository typeOptionRepository;

    /**
     * Возвращает список связей, доступных пользователю в указанной схеме.
     *
     * @param login логин пользователя
     * @param schemeId идентификатор схемы
     * @return список кратких описаний связей
     */
    public List<RelationshipDto> getRelationships(String login, Integer schemeId) {
        getAccessibleScheme(schemeId, login);

        return relationshipRepository.findAllBySchemeId(schemeId)
                .stream()
                .filter(relationship -> isRelationshipInScheme(relationship.getId(), schemeId))
                .map(relationship -> new RelationshipDto(relationship.getId(), relationship.getName()))
                .toList();
    }

    /**
     * Возвращает подробную информацию о связи в указанной схеме.
     *
     * @param login логин пользователя
     * @param relationshipId идентификатор связи
     * @param schemeId идентификатор схемы
     * @return подробное описание связи
     */
    public RelationshipDetailsDto getRelationship(String login, Integer relationshipId, Integer schemeId) {
        getAccessibleScheme(schemeId, login);
        Relationship relationship = getExistingRelationship(relationshipId);
        ensureRelationshipBelongsToScheme(relationship.getId(), schemeId);

        return toDetailsDto(relationship, schemeId);
    }

    /**
     * Создает новую связь между таблицами указанной схемы.
     *
     * @param login логин пользователя
     * @param schemeId идентификатор схемы
     * @param request данные создаваемой связи
     * @return подробное описание созданной связи
     */
    @Transactional
    public RelationshipDetailsDto createRelationship(String login, Integer schemeId, SaveRelationshipRequest request) {
        getAccessibleScheme(schemeId, login);
        validateSaveRequest(request);

        DbTable mainTable = getTableInScheme(request.getMainTableId(), schemeId);
        DbTable subTable = getTableInScheme(request.getSubTableId(), schemeId);
        Cardinality cardinality = getExistingCardinality(request.getCardinalityId());

        Relationship relationship = new Relationship();
        relationship.setName(request.getName());
        relationship.setCardinality(cardinality);
        relationship.setOnDeleteOption(getOptionalTypeOption(request.getOnDeleteOptionId()));
        relationship.setOnUpdateOption(getOptionalTypeOption(request.getOnUpdateOptionId()));
        relationship = relationshipRepository.save(relationship);

        saveRelationshipAttributes(relationship, mainTable, subTable, request.getAttributes());

        return toDetailsDto(relationship, schemeId);
    }

    /**
     * Переименовывает доступную пользователю связь.
     *
     * @param login логин пользователя
     * @param relationshipId идентификатор связи
     * @param newName новое имя связи
     * @return краткое описание переименованной связи
     */
    public RelationshipDto renameRelationship(String login, Integer relationshipId, String newName) {
        Relationship relationship = getAccessibleRelationship(relationshipId, login);

        if (newName == null || newName.isBlank()) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Название связи не задано",
                    HttpStatus.BAD_REQUEST
            );
        }

        relationship.setName(newName);
        relationshipRepository.save(relationship);

        return new RelationshipDto(relationship.getId(), relationship.getName());
    }

    /**
     * Обновляет параметры и набор атрибутов существующей связи.
     *
     * @param login логин пользователя
     * @param relationshipId идентификатор связи
     * @param schemeId идентификатор схемы
     * @param request новые данные связи
     * @return подробное описание обновленной связи
     */
    @Transactional
    public RelationshipDetailsDto updateRelationship(
            String login,
            Integer relationshipId,
            Integer schemeId,
            SaveRelationshipRequest request
    ) {
        getAccessibleScheme(schemeId, login);
        validateSaveRequest(request);

        Relationship relationship = getExistingRelationship(relationshipId);
        ensureRelationshipBelongsToScheme(relationship.getId(), schemeId);

        DbTable mainTable = getTableInScheme(request.getMainTableId(), schemeId);
        DbTable subTable = getTableInScheme(request.getSubTableId(), schemeId);

        relationship.setName(request.getName());
        relationship.setCardinality(getExistingCardinality(request.getCardinalityId()));
        relationship.setOnDeleteOption(getOptionalTypeOption(request.getOnDeleteOptionId()));
        relationship.setOnUpdateOption(getOptionalTypeOption(request.getOnUpdateOptionId()));
        relationshipRepository.save(relationship);

        relationshipAttributeRepository.deleteAllByRelationship_Id(relationship.getId());
        saveRelationshipAttributes(relationship, mainTable, subTable, request.getAttributes());

        return toDetailsDto(relationship, schemeId);
    }

    /**
     * Удаляет доступную пользователю связь вместе с привязанными атрибутами связи.
     *
     * @param login логин пользователя
     * @param relationshipId идентификатор связи
     */
    @Transactional
    public void deleteRelationship(String login, Integer relationshipId) {
        Relationship relationship = getAccessibleRelationship(relationshipId, login);
        relationshipAttributeRepository.deleteAllByRelationship_Id(relationship.getId());
        relationshipRepository.delete(relationship);
    }

    /**
     * Преобразует сущность связи в DTO с полной информацией о таблицах, атрибутах и опциях.
     *
     * @param relationship сущность связи
     * @param schemeId идентификатор схемы
     * @return DTO с подробной информацией о связи
     */
    private RelationshipDetailsDto toDetailsDto(Relationship relationship, Integer schemeId) {
        List<RelationshipAttribute> relationshipAttributes =
                relationshipAttributeRepository.findAllByRelationship_IdOrderByAttribute_IdAsc(relationship.getId());

        List<RelationshipAttributeDto> mainAttributes = relationshipAttributes.stream()
                .filter(attribute -> Boolean.TRUE.equals(attribute.getFirst()))
                .map(attribute -> toRelationshipAttributeDto(attribute.getAttribute()))
                .toList();

        List<RelationshipAttributeDto> slaveAttributes = relationshipAttributes.stream()
                .filter(attribute -> Boolean.FALSE.equals(attribute.getFirst()))
                .map(attribute -> toRelationshipAttributeDto(attribute.getAttribute()))
                .toList();

        DbTable mainTable = resolveSingleTable(relationshipAttributes, true, schemeId);
        DbTable subTable = resolveSingleTable(relationshipAttributes, false, schemeId);

        return new RelationshipDetailsDto(
                relationship.getId(),
                relationship.getName(),
                new DictionaryDto(relationship.getCardinality().getId(), relationship.getCardinality().getValue()),
                toDictionaryDto(relationship.getOnDeleteOption()),
                toDictionaryDto(relationship.getOnUpdateOption()),
                new TableDto(mainTable.getId(), mainTable.getName()),
                new TableDto(subTable.getId(), subTable.getName()),
                new RelationshipAttributesDto(mainAttributes, slaveAttributes)
        );
    }

    /**
     * Сохраняет атрибуты основной и подчиненной сторон связи.
     *
     * @param relationship связь, для которой сохраняются атрибуты
     * @param mainTable таблица основной стороны связи
     * @param subTable таблица подчиненной стороны связи
     * @param attributesRequest идентификаторы атрибутов обеих сторон связи
     */
    private void saveRelationshipAttributes(
            Relationship relationship,
            DbTable mainTable,
            DbTable subTable,
            RelationshipAttributeIdsRequest attributesRequest
    ) {
        List<Attribute> mainAttributes = getAttributesForTable(attributesRequest.getMain(), mainTable, true);
        List<Attribute> slaveAttributes = getAttributesForTable(attributesRequest.getSlaves(), subTable, false);
        ensureAttributeTypesMatch(mainAttributes, slaveAttributes);

        List<RelationshipAttribute> relationshipAttributes = new ArrayList<>();
        mainAttributes.forEach(attribute -> relationshipAttributes.add(toRelationshipAttribute(relationship, attribute, true)));
        slaveAttributes.forEach(attribute -> relationshipAttributes.add(toRelationshipAttribute(relationship, attribute, false)));

        relationshipAttributeRepository.saveAll(relationshipAttributes);
    }

    /**
     * Создает сущность привязки атрибута к связи.
     *
     * @param relationship связь
     * @param attribute атрибут таблицы
     * @param first признак основной стороны связи
     * @return сущность атрибута связи
     */
    private RelationshipAttribute toRelationshipAttribute(Relationship relationship, Attribute attribute, Boolean first) {
        RelationshipAttribute relationshipAttribute = new RelationshipAttribute();
        relationshipAttribute.setRelationship(relationship);
        relationshipAttribute.setAttribute(attribute);
        relationshipAttribute.setFirst(first);
        relationshipAttribute.setId(new RelationshipAttributeId(relationship.getId(), attribute.getId()));
        return relationshipAttribute;
    }

    /**
     * Загружает список атрибутов и проверяет, что они принадлежат указанной таблице.
     *
     * @param attributeIds идентификаторы атрибутов
     * @param table таблица, которой должны принадлежать атрибуты
     * @param main признак основной стороны связи
     * @return список найденных атрибутов
     */
    private List<Attribute> getAttributesForTable(List<Integer> attributeIds, DbTable table, boolean main) {
        return attributeIds.stream()
                .map(attributeId -> getAttributeForTable(attributeId, table, main))
                .toList();
    }

    /**
     * Загружает атрибут и проверяет его принадлежность таблице и допустимость для стороны связи.
     *
     * @param attributeId идентификатор атрибута
     * @param table таблица, которой должен принадлежать атрибут
     * @param main признак основной стороны связи
     * @return найденный атрибут
     */
    private Attribute getAttributeForTable(Integer attributeId, DbTable table, boolean main) {
        if (attributeId == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Атрибуты не выбраны",
                    HttpStatus.BAD_REQUEST
            );
        }

        Attribute attribute = attributeRepository.findById(attributeId)
                .orElseThrow(() -> new AppException(
                        "ATTRIBUTE_NOT_FOUND",
                        "Атрибут не найден",
                        HttpStatus.NOT_FOUND
                ));

        if (!attribute.getTable().getId().equals(table.getId())) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Атрибут не принадлежит выбранной таблице",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (main && !Boolean.TRUE.equals(attribute.getIsPk())) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Атрибуты основной таблицы должны быть первичными ключами",
                    HttpStatus.BAD_REQUEST
            );
        }

        return attribute;
    }

    private void ensureAttributeTypesMatch(List<Attribute> mainAttributes, List<Attribute> slaveAttributes) {
        if (mainAttributes.size() != slaveAttributes.size()) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Атрибуты разного типа",
                    HttpStatus.BAD_REQUEST
            );
        }

        for (int i = 0; i < mainAttributes.size(); i++) {
            Integer mainTypeId = mainAttributes.get(i).getType() == null ? null : mainAttributes.get(i).getType().getId();
            Integer slaveTypeId = slaveAttributes.get(i).getType() == null ? null : slaveAttributes.get(i).getType().getId();
            if (!Objects.equals(mainTypeId, slaveTypeId)) {
                throw new AppException(
                        "VALIDATION_ERROR",
                        "Атрибуты разного типа",
                        HttpStatus.BAD_REQUEST
                );
            }
        }
    }

    /**
     * Загружает связь и проверяет, что пользователь имеет к ней доступ.
     *
     * @param relationshipId идентификатор связи
     * @param login логин пользователя
     * @return доступная пользователю связь
     */
    private Relationship getAccessibleRelationship(Integer relationshipId, String login) {
        Relationship relationship = getExistingRelationship(relationshipId);
        List<RelationshipAttribute> attributes =
                relationshipAttributeRepository.findAllByRelationship_IdOrderByAttribute_IdAsc(relationship.getId());

        boolean accessible = attributes.stream()
                .allMatch(attribute -> attribute.getAttribute().getTable().getScheme().getAuthor().getLogin().equals(login));

        if (attributes.isEmpty() || !accessible) {
            throw new AppException(
                    "FORBIDDEN",
                    "Нет доступа к связи",
                    HttpStatus.FORBIDDEN
            );
        }

        return relationship;
    }

    /**
     * Загружает существующую связь по идентификатору.
     *
     * @param relationshipId идентификатор связи
     * @return найденная связь
     */
    private Relationship getExistingRelationship(Integer relationshipId) {
        if (relationshipId == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Связь не выбрана",
                    HttpStatus.BAD_REQUEST
            );
        }

        return relationshipRepository.findById(relationshipId)
                .orElseThrow(() -> new AppException(
                        "RELATIONSHIP_NOT_FOUND",
                        "Связь не найдена",
                        HttpStatus.NOT_FOUND
                ));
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
     * Загружает таблицу и проверяет, что она принадлежит указанной схеме.
     *
     * @param tableId идентификатор таблицы
     * @param schemeId идентификатор схемы
     * @return таблица из указанной схемы
     */
    private DbTable getTableInScheme(Integer tableId, Integer schemeId) {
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

        if (!table.getScheme().getId().equals(schemeId)) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Таблица не принадлежит выбранной схеме",
                    HttpStatus.BAD_REQUEST
            );
        }

        return table;
    }

    /**
     * Загружает существующую кардинальность связи.
     *
     * @param cardinalityId идентификатор кардинальности
     * @return найденная кардинальность
     */
    private Cardinality getExistingCardinality(Integer cardinalityId) {
        if (cardinalityId == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Кардинальность не выбрана",
                    HttpStatus.BAD_REQUEST
            );
        }

        return cardinalityRepository.findById(cardinalityId)
                .orElseThrow(() -> new AppException(
                        "CARDINALITY_NOT_FOUND",
                        "Кардинальность не найдена",
                        HttpStatus.NOT_FOUND
                ));
    }

    /**
     * Загружает опцию ссылочного действия, если ее идентификатор передан.
     *
     * @param typeOptionId идентификатор опции ссылочного действия
     * @return найденная опция или null
     */
    private TypeOption getOptionalTypeOption(Integer typeOptionId) {
        if (typeOptionId == null) {
            return null;
        }

        return typeOptionRepository.findById(typeOptionId)
                .orElseThrow(() -> new AppException(
                        "TYPE_OPTION_NOT_FOUND",
                        "Опция ссылочного действия не найдена",
                        HttpStatus.NOT_FOUND
                ));
    }

    /**
     * Проверяет корректность запроса на создание или обновление связи.
     *
     * @param request данные связи
     */
    private void validateSaveRequest(SaveRelationshipRequest request) {
        if (request == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Данные связи не переданы",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (request.getName() == null || request.getName().isBlank()) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Название связи не задано",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (request.getMainTableId() == null || request.getSubTableId() == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Таблица не выбрана",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (request.getMainTableId().equals(request.getSubTableId())) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Нельзя соединить одну таблицу",
                    HttpStatus.BAD_REQUEST
            );
        }

        RelationshipAttributeIdsRequest attributes = request.getAttributes();
        if (attributes == null || attributes.getMain() == null || attributes.getSlaves() == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Атрибуты не выбраны",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (attributes.getMain().isEmpty() || attributes.getSlaves().isEmpty()) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Атрибуты не выбраны",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (attributes.getMain().size() != attributes.getSlaves().size()) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Атрибуты разного типа",
                    HttpStatus.BAD_REQUEST
            );
        }

        ensureNoDuplicates(attributes.getMain(), "Атрибуты основной таблицы не должны повторяться");
        ensureNoDuplicates(attributes.getSlaves(), "Атрибуты зависимой таблицы не должны повторяться");
    }

    /**
     * Проверяет, что в списке идентификаторов нет повторяющихся значений.
     *
     * @param values проверяемые значения
     * @param message сообщение ошибки при наличии дублей
     */
    private void ensureNoDuplicates(List<Integer> values, String message) {
        Set<Integer> uniqueValues = new LinkedHashSet<>(values);
        if (uniqueValues.size() != values.size()) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    message,
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    /**
     * Проверяет, что связь принадлежит указанной схеме.
     *
     * @param relationshipId идентификатор связи
     * @param schemeId идентификатор схемы
     */
    private void ensureRelationshipBelongsToScheme(Integer relationshipId, Integer schemeId) {
        if (!isRelationshipInScheme(relationshipId, schemeId)) {
            throw new AppException(
                    "RELATIONSHIP_NOT_FOUND",
                    "Связь не найдена",
                    HttpStatus.NOT_FOUND
            );
        }
    }

    /**
     * Проверяет, что обе стороны связи полностью находятся в указанной схеме.
     *
     * @param relationshipId идентификатор связи
     * @param schemeId идентификатор схемы
     * @return true, если связь принадлежит указанной схеме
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

    /**
     * Определяет единственную таблицу выбранной стороны связи.
     *
     * @param relationshipAttributes атрибуты связи
     * @param first признак основной стороны связи
     * @param schemeId идентификатор схемы
     * @return таблица выбранной стороны связи
     */
    private DbTable resolveSingleTable(List<RelationshipAttribute> relationshipAttributes, boolean first, Integer schemeId) {
        List<DbTable> tables = relationshipAttributes.stream()
                .filter(attribute -> Boolean.valueOf(first).equals(attribute.getFirst()))
                .map(attribute -> attribute.getAttribute().getTable())
                .filter(table -> table.getScheme().getId().equals(schemeId))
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
     * Преобразует атрибут таблицы в DTO атрибута связи.
     *
     * @param attribute атрибут таблицы
     * @return DTO атрибута связи
     */
    private RelationshipAttributeDto toRelationshipAttributeDto(Attribute attribute) {
        return new RelationshipAttributeDto(attribute.getId(), attribute.getName());
    }

    /**
     * Преобразует опцию ссылочного действия в словарный DTO.
     *
     * @param typeOption опция ссылочного действия
     * @return словарный DTO или null
     */
    private DictionaryDto toDictionaryDto(TypeOption typeOption) {
        if (typeOption == null) {
            return null;
        }

        return new DictionaryDto(typeOption.getId(), typeOption.getValue());
    }
}
