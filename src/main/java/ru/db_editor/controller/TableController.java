package ru.db_editor.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.db_editor.model.dto.AttributeDto;
import ru.db_editor.model.dto.RenameTableRequest;
import ru.db_editor.model.dto.SaveAttributeRequest;
import ru.db_editor.model.dto.SchemeIdRequest;
import ru.db_editor.model.dto.TableDetailsDto;
import ru.db_editor.model.dto.TableDto;
import ru.db_editor.model.dto.UpdateAttributeRequest;
import ru.db_editor.service.table.TableService;

import java.util.List;

@RestController
@RequestMapping("/tables")
@RequiredArgsConstructor
public class TableController {

    private final TableService tableService;

    @GetMapping
    public List<TableDto> getTables(@RequestParam Integer schemeId, Authentication auth) {
        return tableService.getUserTables(auth.getName(), schemeId);
    }

    @PostMapping("/new")
    public TableDto createTable(@RequestBody SchemeIdRequest request, Authentication auth) {
        return tableService.createTable(auth.getName(), request.getSchemeId());
    }

    @PatchMapping("/{id}/rename")
    public TableDto renameTable(@PathVariable Integer id, @RequestBody RenameTableRequest request, Authentication auth) {
        return tableService.renameTable(auth.getName(), id, request.getName());
    }

    @GetMapping("/{id}")
    public TableDetailsDto getTable(@PathVariable Integer id, @RequestParam Integer schemeId, Authentication auth) {
        return tableService.getTable(auth.getName(), id, schemeId);
    }

    @PostMapping("/{id}/attributes/new")
    public AttributeDto createAttribute(
            @PathVariable Integer id,
            @RequestBody SaveAttributeRequest request,
            Authentication auth
    ) {
        return tableService.createAttribute(auth.getName(), id, request);
    }

    @PatchMapping("/attributes/{id}")
    public AttributeDto updateAttribute(
            @PathVariable Integer id,
            @RequestBody SaveAttributeRequest request,
            Authentication auth
    ) {
        return tableService.updateAttribute(auth.getName(), id, request);
    }

    @PatchMapping("/attributes")
    public List<AttributeDto> updateAttributes(
            @RequestBody List<UpdateAttributeRequest> requests,
            Authentication auth
    ) {
        return tableService.updateAttributes(auth.getName(), requests);
    }

    @DeleteMapping("/attributes/{attributeId}")
    public ResponseEntity<Void> deleteAttribute(@PathVariable Integer attributeId, Authentication auth) {
        tableService.deleteAttribute(auth.getName(), attributeId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTable(@PathVariable Integer id, Authentication auth) {
        tableService.deleteTable(auth.getName(), id);
        return ResponseEntity.noContent().build();
    }
}
