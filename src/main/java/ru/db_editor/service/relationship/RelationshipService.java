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
import java.util.Set;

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

    public List<RelationshipDto> getRelationships(String login, Integer schemeId) {
        getAccessibleScheme(schemeId, login);

        return relationshipRepository.findAllBySchemeId(schemeId)
                .stream()
                .filter(relationship -> isRelationshipInScheme(relationship.getId(), schemeId))
                .map(relationship -> new RelationshipDto(relationship.getId(), relationship.getName()))
                .toList();
    }

    public RelationshipDetailsDto getRelationship(String login, Integer relationshipId, Integer schemeId) {
        getAccessibleScheme(schemeId, login);
        Relationship relationship = getExistingRelationship(relationshipId);
        ensureRelationshipBelongsToScheme(relationship.getId(), schemeId);

        return toDetailsDto(relationship, schemeId);
    }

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

    public RelationshipDto renameRelationship(String login, Integer relationshipId, String newName) {
        Relationship relationship = getAccessibleRelationship(relationshipId, login);

        if (newName == null || newName.isBlank()) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Relationship name cannot be empty",
                    HttpStatus.BAD_REQUEST
            );
        }

        relationship.setName(newName);
        relationshipRepository.save(relationship);

        return new RelationshipDto(relationship.getId(), relationship.getName());
    }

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

    @Transactional
    public void deleteRelationship(String login, Integer relationshipId) {
        Relationship relationship = getAccessibleRelationship(relationshipId, login);
        relationshipAttributeRepository.deleteAllByRelationship_Id(relationship.getId());
        relationshipRepository.delete(relationship);
    }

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

    private void saveRelationshipAttributes(
            Relationship relationship,
            DbTable mainTable,
            DbTable subTable,
            RelationshipAttributeIdsRequest attributesRequest
    ) {
        List<Attribute> mainAttributes = getAttributesForTable(attributesRequest.getMain(), mainTable, true);
        List<Attribute> slaveAttributes = getAttributesForTable(attributesRequest.getSlaves(), subTable, false);

        List<RelationshipAttribute> relationshipAttributes = new ArrayList<>();
        mainAttributes.forEach(attribute -> relationshipAttributes.add(toRelationshipAttribute(relationship, attribute, true)));
        slaveAttributes.forEach(attribute -> relationshipAttributes.add(toRelationshipAttribute(relationship, attribute, false)));

        relationshipAttributeRepository.saveAll(relationshipAttributes);
    }

    private RelationshipAttribute toRelationshipAttribute(Relationship relationship, Attribute attribute, Boolean first) {
        RelationshipAttribute relationshipAttribute = new RelationshipAttribute();
        relationshipAttribute.setRelationship(relationship);
        relationshipAttribute.setAttribute(attribute);
        relationshipAttribute.setFirst(first);
        relationshipAttribute.setId(new RelationshipAttributeId(relationship.getId(), attribute.getId()));
        return relationshipAttribute;
    }

    private List<Attribute> getAttributesForTable(List<Integer> attributeIds, DbTable table, boolean main) {
        return attributeIds.stream()
                .map(attributeId -> getAttributeForTable(attributeId, table, main))
                .toList();
    }

    private Attribute getAttributeForTable(Integer attributeId, DbTable table, boolean main) {
        if (attributeId == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Attribute id is required",
                    HttpStatus.BAD_REQUEST
            );
        }

        Attribute attribute = attributeRepository.findById(attributeId)
                .orElseThrow(() -> new AppException(
                        "ATTRIBUTE_NOT_FOUND",
                        "Attribute not found",
                        HttpStatus.NOT_FOUND
                ));

        if (!attribute.getTable().getId().equals(table.getId())) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Attribute does not belong to the specified table",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (main && !Boolean.TRUE.equals(attribute.getIsPk())) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Main relationship attributes must be primary keys",
                    HttpStatus.BAD_REQUEST
            );
        }

        return attribute;
    }

    private Relationship getAccessibleRelationship(Integer relationshipId, String login) {
        Relationship relationship = getExistingRelationship(relationshipId);
        List<RelationshipAttribute> attributes =
                relationshipAttributeRepository.findAllByRelationship_IdOrderByAttribute_IdAsc(relationship.getId());

        boolean accessible = attributes.stream()
                .allMatch(attribute -> attribute.getAttribute().getTable().getScheme().getAuthor().getLogin().equals(login));

        if (attributes.isEmpty() || !accessible) {
            throw new AppException(
                    "FORBIDDEN",
                    "You don't have access to this relationship",
                    HttpStatus.FORBIDDEN
            );
        }

        return relationship;
    }

    private Relationship getExistingRelationship(Integer relationshipId) {
        if (relationshipId == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Relationship id is required",
                    HttpStatus.BAD_REQUEST
            );
        }

        return relationshipRepository.findById(relationshipId)
                .orElseThrow(() -> new AppException(
                        "RELATIONSHIP_NOT_FOUND",
                        "Relationship not found",
                        HttpStatus.NOT_FOUND
                ));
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

    private DbTable getTableInScheme(Integer tableId, Integer schemeId) {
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

        if (!table.getScheme().getId().equals(schemeId)) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Table does not belong to the specified scheme",
                    HttpStatus.BAD_REQUEST
            );
        }

        return table;
    }

    private Cardinality getExistingCardinality(Integer cardinalityId) {
        if (cardinalityId == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Cardinality id is required",
                    HttpStatus.BAD_REQUEST
            );
        }

        return cardinalityRepository.findById(cardinalityId)
                .orElseThrow(() -> new AppException(
                        "CARDINALITY_NOT_FOUND",
                        "Cardinality not found",
                        HttpStatus.NOT_FOUND
                ));
    }

    private TypeOption getOptionalTypeOption(Integer typeOptionId) {
        if (typeOptionId == null) {
            return null;
        }

        return typeOptionRepository.findById(typeOptionId)
                .orElseThrow(() -> new AppException(
                        "TYPE_OPTION_NOT_FOUND",
                        "Type option not found",
                        HttpStatus.NOT_FOUND
                ));
    }

    private void validateSaveRequest(SaveRelationshipRequest request) {
        if (request == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Relationship payload is required",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (request.getName() == null || request.getName().isBlank()) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Relationship name cannot be empty",
                    HttpStatus.BAD_REQUEST
            );
        }

        RelationshipAttributeIdsRequest attributes = request.getAttributes();
        if (attributes == null || attributes.getMain() == null || attributes.getSlaves() == null) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Relationship attributes are required",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (attributes.getMain().isEmpty() || attributes.getSlaves().isEmpty()) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Relationship attributes cannot be empty",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (attributes.getMain().size() != attributes.getSlaves().size()) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Main and slave attributes count must match",
                    HttpStatus.BAD_REQUEST
            );
        }

        ensureNoDuplicates(attributes.getMain(), "Main relationship attributes must be unique");
        ensureNoDuplicates(attributes.getSlaves(), "Slave relationship attributes must be unique");
    }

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

    private void ensureRelationshipBelongsToScheme(Integer relationshipId, Integer schemeId) {
        if (!isRelationshipInScheme(relationshipId, schemeId)) {
            throw new AppException(
                    "RELATIONSHIP_NOT_FOUND",
                    "Relationship not found",
                    HttpStatus.NOT_FOUND
            );
        }
    }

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
                    "Relationship attributes must belong to one table on each side",
                    HttpStatus.CONFLICT
            );
        }

        return tables.get(0);
    }

    private RelationshipAttributeDto toRelationshipAttributeDto(Attribute attribute) {
        return new RelationshipAttributeDto(attribute.getId(), attribute.getName());
    }

    private DictionaryDto toDictionaryDto(TypeOption typeOption) {
        if (typeOption == null) {
            return null;
        }

        return new DictionaryDto(typeOption.getId(), typeOption.getValue());
    }
}
