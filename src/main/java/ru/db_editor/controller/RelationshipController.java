package ru.db_editor.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.db_editor.model.dto.RelationshipDetailsDto;
import ru.db_editor.model.dto.RelationshipDto;
import ru.db_editor.model.dto.RenameRelationshipRequest;
import ru.db_editor.model.dto.SaveRelationshipRequest;
import ru.db_editor.service.relationship.RelationshipService;

import java.util.List;

@RestController
@RequestMapping("/relationships")
@RequiredArgsConstructor
public class RelationshipController {

    private final RelationshipService relationshipService;

    @GetMapping
    public List<RelationshipDto> getRelationships(@RequestParam Integer schemeId, Authentication auth) {
        return relationshipService.getRelationships(auth.getName(), schemeId);
    }

    @GetMapping("/{relationshipId}")
    public RelationshipDetailsDto getRelationship(
            @PathVariable Integer relationshipId,
            @RequestParam Integer schemeId,
            Authentication auth
    ) {
        return relationshipService.getRelationship(auth.getName(), relationshipId, schemeId);
    }

    @PostMapping("/new")
    public RelationshipDetailsDto createRelationship(
            @RequestParam Integer schemeId,
            @RequestBody SaveRelationshipRequest request,
            Authentication auth
    ) {
        return relationshipService.createRelationship(auth.getName(), schemeId, request);
    }

    @PatchMapping("/{relationshipId}/rename")
    public RelationshipDto renameRelationship(
            @PathVariable Integer relationshipId,
            @RequestBody RenameRelationshipRequest request,
            Authentication auth
    ) {
        return relationshipService.renameRelationship(auth.getName(), relationshipId, request.getName());
    }

    @PutMapping("/{relationshipId}/update")
    public RelationshipDetailsDto updateRelationship(
            @PathVariable Integer relationshipId,
            @RequestParam Integer schemeId,
            @RequestBody SaveRelationshipRequest request,
            Authentication auth
    ) {
        return relationshipService.updateRelationship(auth.getName(), relationshipId, schemeId, request);
    }

    @DeleteMapping("/{relationshipId}")
    public ResponseEntity<Void> deleteRelationship(@PathVariable Integer relationshipId, Authentication auth) {
        relationshipService.deleteRelationship(auth.getName(), relationshipId);
        return ResponseEntity.noContent().build();
    }
}
