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
import org.springframework.web.bind.annotation.RestController;
import ru.db_editor.model.dto.RenameTableRequest;
import ru.db_editor.model.dto.SchemeIdRequest;
import ru.db_editor.model.dto.TableDto;
import ru.db_editor.service.table.TableService;

import java.util.List;

@RestController
@RequestMapping("/tables")
@RequiredArgsConstructor
public class TableController {

    private final TableService tableService;

    @GetMapping
    public List<TableDto> getTables(@RequestBody SchemeIdRequest request, Authentication auth) {
        return tableService.getUserTables(auth.getName(), request.getSchemeId());
    }

    @PostMapping("/new")
    public TableDto createTable(@RequestBody SchemeIdRequest request, Authentication auth) {
        return tableService.createTable(auth.getName(), request.getSchemeId());
    }

    @PatchMapping("/{id}/rename")
    public TableDto renameTable(@PathVariable Integer id, @RequestBody RenameTableRequest request, Authentication auth) {
        return tableService.renameTable(auth.getName(), id, request.getName());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTable(@PathVariable Integer id, Authentication auth) {
        tableService.deleteTable(auth.getName(), id);
        return ResponseEntity.noContent().build();
    }
}
