package org.akusher.staybook.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.akusher.staybook.dto.UserRequestDto;
import org.akusher.staybook.dto.UserResponseDto;
import org.akusher.staybook.user.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    public record Registration(@NotBlank @Size(max = 100) String firstName,
                               @NotBlank @Size(max = 100) String lastName,
                               @Email @NotBlank @Size(max = 150) String email,
                               @Size(max = 50) String phone, @NotBlank String password) {}

    public record Login(@NotBlank @Email String email, @NotBlank String password) {}

    private final AuthService auth;
    private final UserService users;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponseDto register(@Valid @RequestBody Registration request) {
        var user = UserRequestDto.builder().firstName(request.firstName()).lastName(request.lastName())
                .email(request.email()).phone(request.phone()).password(request.password()).role("USER").build();
        return users.createUser(user);
    }

    @PostMapping("/login")
    public AuthService.LoginResponse login(@Valid @RequestBody Login login) {
        return auth.login(login.email(), login.password());
    }

    @GetMapping("/me")
    public UserResponseDto me(@AuthenticationPrincipal AuthService.Account account) {
        return users.getUserById(account.id());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestHeader("Authorization") String authorization) {
        auth.logout(authorization.substring(7));
    }
}
