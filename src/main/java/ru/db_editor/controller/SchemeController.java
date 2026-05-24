package ru.db_editor.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import ru.db_editor.model.dto.RenameSchemeRequest;
import ru.db_editor.model.dto.SchemeDetailsDto;
import ru.db_editor.model.dto.SchemeDto;
import ru.db_editor.model.dto.SqlScriptResponse;
import ru.db_editor.service.scheme.SchemeService;
import ru.db_editor.service.sql.SqlScriptGeneratorService;

import java.util.List;

@RestController
@RequestMapping("/schemes")
@RequiredArgsConstructor
public class SchemeController {

    private final SchemeService schemeService;
    private final SqlScriptGeneratorService sqlScriptGeneratorService;

    @GetMapping
    public List<SchemeDto> getSchemes(Authentication auth) {
        return schemeService.getUserSchemes(auth.getName());
    }

    @GetMapping("/{schemeId}")
    public SchemeDetailsDto getScheme(@PathVariable Integer schemeId, Authentication auth) {
        return schemeService.getSchemeDetails(auth.getName(), schemeId);
    }

    @GetMapping("/{schemeId}/generate_sql")
    public SqlScriptResponse generateSql(
            @PathVariable Integer schemeId,
            @RequestParam String dialect,
            Authentication auth
    ) {
        return new SqlScriptResponse(sqlScriptGeneratorService.generate(auth.getName(), schemeId, dialect));
    }

    @PostMapping("/new")
    public SchemeDto createScheme(Authentication auth) {
        return schemeService.createScheme(auth.getName());
    }

    @PatchMapping("/{id}/rename")
    public SchemeDto renameScheme(@PathVariable Integer id, @RequestBody RenameSchemeRequest request, Authentication auth) {
        return schemeService.renameScheme(auth.getName(), id, request.getName());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteScheme(
            @PathVariable Integer id,
            Authentication auth
    ) {
        schemeService.deleteScheme(auth.getName(), id);
        return ResponseEntity.noContent().build();
    }
}
