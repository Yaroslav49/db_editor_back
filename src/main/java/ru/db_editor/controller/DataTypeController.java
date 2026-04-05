package ru.db_editor.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.db_editor.model.dto.DataTypeDto;
import ru.db_editor.service.data_type.DataTypeService;

import java.util.List;

@RestController
@RequestMapping("/data-types")
@RequiredArgsConstructor
public class DataTypeController {

    private final DataTypeService dataTypeService;

    @GetMapping
    public List<DataTypeDto> getDataTypes() {
        return dataTypeService.getAllDataTypes();
    }
}
