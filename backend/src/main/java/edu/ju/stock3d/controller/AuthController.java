package edu.ju.stock3d.controller;

import edu.ju.stock3d.dao.AppUserDao;
import edu.ju.stock3d.dto.LoginDto;
import edu.ju.stock3d.dto.TokenDto;
import edu.ju.stock3d.exception.ApiException;
import edu.ju.stock3d.model.AppUser;
import edu.ju.stock3d.security.JwtService;
import edu.ju.stock3d.service.LoginAttemptService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.Optional;

@RestController
@RequiredArgsConstructor
@RequestMapping("auth")
public class AuthController {

    protected final AppUserDao appUserDao;
    protected final PasswordEncoder passwordEncoder;
    protected final JwtService jwtService;
    protected final LoginAttemptService loginAttemptService;

    @PostMapping("/login")
    public TokenDto login(@Valid @RequestBody LoginDto dto) {
        String email = dto.email().trim().toLowerCase(Locale.ROOT);

        if (loginAttemptService.estBloque(email)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Trop de tentatives échouées, réessayez dans quelques minutes");
        }

        Optional<AppUser> user = appUserDao.findByEmail(email);

        // Même message que l'email existe ou non : on ne révèle pas quels comptes existent
        if (user.isEmpty() || !passwordEncoder.matches(dto.password(), user.get().getPassword())) {
            loginAttemptService.echec(email);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Email ou mot de passe incorrect");
        }

        loginAttemptService.succes(email);
        return new TokenDto(jwtService.generer(user.get()), email, user.get().getRole().name());
    }
}
