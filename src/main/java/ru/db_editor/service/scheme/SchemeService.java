package ru.db_editor.service.scheme;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import ru.db_editor.exception.AppException;
import ru.db_editor.model.dto.SchemeDto;
import ru.db_editor.model.entity.Scheme;
import ru.db_editor.model.entity.User;
import ru.db_editor.repository.SchemeRepository;
import ru.db_editor.repository.UserRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SchemeService {

    private final SchemeRepository schemeRepository;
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
}
