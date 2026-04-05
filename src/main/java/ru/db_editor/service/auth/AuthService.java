package ru.db_editor.service.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import ru.db_editor.exception.InvalidCredentialsException;
import ru.db_editor.exception.UserAlreadyExistsException;
import ru.db_editor.model.dto.AuthRequest;
import ru.db_editor.model.dto.AuthResponse;
import ru.db_editor.model.entity.User;
import ru.db_editor.model.enums.StatusType;
import ru.db_editor.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final UserStatusService userStatusService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthResponse register(AuthRequest request) {

        if (userRepository.findByLogin(request.getLogin()).isPresent()) {
            throw new UserAlreadyExistsException(request.getLogin());
        }

        User user = new User();
        user.setLogin(request.getLogin());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setStatus(userStatusService.get(StatusType.ACTIVE));

        userRepository.save(user);

        String token = jwtService.generateToken(user.getLogin());

        return new AuthResponse(token);
    }

    public AuthResponse login(AuthRequest request) {

        User user = userRepository.findByLogin(request.getLogin())
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new InvalidCredentialsException();
        }

        String token = jwtService.generateToken(user.getLogin());

        return new AuthResponse(token);
    }
}
