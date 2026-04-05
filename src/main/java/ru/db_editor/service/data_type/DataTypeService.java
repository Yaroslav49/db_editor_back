package ru.db_editor.service.data_type;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.db_editor.model.dto.DataTypeDto;
import ru.db_editor.repository.DataTypeRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DataTypeService {

    private final DataTypeRepository dataTypeRepository;

    public List<DataTypeDto> getAllDataTypes() {
        return dataTypeRepository.findAll()
                .stream()
                .map(dataType -> new DataTypeDto(
                        dataType.getId(),
                        dataType.getName(),
                        dataType.getCategoryId(),
                        dataType.getSize()
                ))
                .toList();
    }
}
