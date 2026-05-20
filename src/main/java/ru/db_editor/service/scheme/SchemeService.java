package ru.db_editor.service.scheme;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import ru.db_editor.exception.AppException;
import ru.db_editor.model.dto.AttributeDto;
import ru.db_editor.model.dto.DictionaryDto;
import ru.db_editor.model.dto.SchemeDetailsDto;
import ru.db_editor.model.dto.SchemeDto;
import ru.db_editor.model.dto.SchemeRelationshipDto;
import ru.db_editor.model.dto.TableDetailsDto;
import ru.db_editor.model.dto.TableDto;
import ru.db_editor.model.entity.Attribute;
import ru.db_editor.model.entity.DbTable;
import ru.db_editor.model.entity.Relationship;
import ru.db_editor.model.entity.RelationshipAttribute;
import ru.db_editor.model.entity.Scheme;
import ru.db_editor.model.entity.TypeOption;
import ru.db_editor.model.entity.User;
import ru.db_editor.repository.AttributeRepository;
import ru.db_editor.repository.RelationshipAttributeRepository;
import ru.db_editor.repository.RelationshipRepository;
import ru.db_editor.repository.SchemeRepository;
import ru.db_editor.repository.TableRepository;
import ru.db_editor.repository.UserRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SchemeService {

    private final AttributeRepository attributeRepository;
    private final RelationshipAttributeRepository relationshipAttributeRepository;
    private final RelationshipRepository relationshipRepository;
    private final SchemeRepository schemeRepository;
    private final TableRepository tableRepository;
    private final UserRepository userRepository;

    public List<SchemeDto> getUserSchemes(String login) {
        User user = userRepository.findByLogin(login)
                .orElseThrow(() -> new AppException(
                        "USER_NOT_FOUND",
                        "User not found",
                        HttpStatus.NOT_FOUND
                ));

        return schemeRepository.findAllByAuthor_IdOrderByIdAsc(user.getId())
                .stream()
                .map(s -> new SchemeDto(s.getId(), s.getName()))
                .toList();
    }

    public SchemeDetailsDto getSchemeDetails(String login, Integer schemeId) {
        Scheme scheme = getAccessibleScheme(schemeId, login);

        List<TableDetailsDto> tables = tableRepository.findAllByScheme_IdOrderByIdAsc(scheme.getId())
                .stream()
                .map(this::toTableDetailsDto)
                .toList();

        List<SchemeRelationshipDto> relationships = relationshipRepository.findAllBySchemeId(scheme.getId())
                .stream()
                .filter(relationship -> isRelationshipInScheme(relationship.getId(), scheme.getId()))
                .map(relationship -> toSchemeRelationshipDto(relationship, scheme.getId()))
                .toList();

        return new SchemeDetailsDto(
                new SchemeDto(scheme.getId(), scheme.getName()),
                tables,
                relationships
        );
    }

    public SchemeDto createScheme(String login) {
        User user = userRepository.findByLogin(login)
                .orElseThrow(() -> new AppException(
                        "USER_NOT_FOUND",
                        "User not found",
                        HttpStatus.NOT_FOUND
                ));

        Scheme scheme = new Scheme();
        scheme.setAuthor(user);

        scheme.setName("New scheme");

        scheme = schemeRepository.save(scheme);

        scheme.setName("Схема " + scheme.getId());
        schemeRepository.save(scheme);

        return new SchemeDto(scheme.getId(), scheme.getName());
    }

    public SchemeDto renameScheme(String login, Integer schemeId, String newName) {

        Scheme scheme = schemeRepository.findById(schemeId)
                .orElseThrow(() -> new AppException(
                        "SCHEME_NOT_FOUND",
                        "Scheme not found",
                        HttpStatus.NOT_FOUND
                ));

        // проверка владельца
        if (!scheme.getAuthor().getLogin().equals(login)) {
            throw new AppException(
                    "FORBIDDEN",
                    "You don't have access to this scheme",
                    HttpStatus.FORBIDDEN
            );
        }

        if (newName == null || newName.isBlank()) {
            throw new AppException(
                    "VALIDATION_ERROR",
                    "Scheme name cannot be empty",
                    HttpStatus.BAD_REQUEST
            );
        }

        scheme.setName(newName);
        schemeRepository.save(scheme);

        return new SchemeDto(scheme.getId(), scheme.getName());
    }

    public void deleteScheme(String login, Integer schemeId) {

        Scheme scheme = schemeRepository.findById(schemeId)
                .orElseThrow(() -> new AppException(
                        "SCHEME_NOT_FOUND",
                        "Scheme not found",
                        HttpStatus.NOT_FOUND
                ));

        // проверка владельца
        if (!scheme.getAuthor().getLogin().equals(login)) {
            throw new AppException(
                    "FORBIDDEN",
                    "You don't have access to this scheme",
                    HttpStatus.FORBIDDEN
            );
        }

        schemeRepository.delete(scheme);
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

    private TableDetailsDto toTableDetailsDto(DbTable table) {
        List<AttributeDto> attributes = attributeRepository.findAllByTable_IdOrderByIdAsc(table.getId())
                .stream()
                .map(this::toAttributeDto)
                .toList();

        return new TableDetailsDto(table.getId(), table.getName(), attributes);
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

    private SchemeRelationshipDto toSchemeRelationshipDto(Relationship relationship, Integer schemeId) {
        List<RelationshipAttribute> relationshipAttributes =
                relationshipAttributeRepository.findAllByRelationship_IdOrderByAttribute_IdAsc(relationship.getId());

        DbTable mainTable = resolveSingleTable(relationshipAttributes, true, schemeId);
        DbTable subTable = resolveSingleTable(relationshipAttributes, false, schemeId);

        return new SchemeRelationshipDto(
                relationship.getId(),
                relationship.getName(),
                new DictionaryDto(relationship.getCardinality().getId(), relationship.getCardinality().getValue()),
                toDictionaryDto(relationship.getOnDeleteOption()),
                toDictionaryDto(relationship.getOnUpdateOption()),
                new TableDto(mainTable.getId(), mainTable.getName()),
                new TableDto(subTable.getId(), subTable.getName())
        );
    }

    private DictionaryDto toDictionaryDto(TypeOption typeOption) {
        if (typeOption == null) {
            return null;
        }

        return new DictionaryDto(typeOption.getId(), typeOption.getValue());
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
