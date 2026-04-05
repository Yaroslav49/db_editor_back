package ru.db_editor.service.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.db_editor.model.entity.Status;
import ru.db_editor.model.enums.StatusType;
import ru.db_editor.repository.StatusRepository;

@Service
@RequiredArgsConstructor
public class UserStatusService {

    private final StatusRepository statusRepository;

    public Status get(StatusType type) {
        return statusRepository.findByName(type.name())
                .orElseThrow(() -> new RuntimeException("Status not found: " + type));
    }

}