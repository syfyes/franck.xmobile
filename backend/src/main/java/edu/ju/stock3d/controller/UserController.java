package edu.ju.stock3d.controller;

import com.fasterxml.jackson.annotation.JsonView;
import edu.ju.stock3d.dao.AppUserDao;
import edu.ju.stock3d.dto.NouvelUtilisateurDto;
import edu.ju.stock3d.exception.ApiException;
import edu.ju.stock3d.model.AppUser;
import edu.ju.stock3d.security.AppUserDetails;
import edu.ju.stock3d.security.IsAdmin;
import edu.ju.stock3d.security.IsUser;
import edu.ju.stock3d.view.AppUserView;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Locale;

@RestController
@RequiredArgsConstructor
@RequestMapping("user")
public class UserController {

    protected final AppUserDao appUserDao;
    protected final PasswordEncoder passwordEncoder;

    @GetMapping("/me")
    @IsUser
    @JsonView(AppUserView.class)
    public AppUser me(@AuthenticationPrincipal AppUserDetails principal) {
        return principal.getUser();
    }

    @GetMapping
    @IsAdmin
    @JsonView(AppUserView.class)
    public List<AppUser> all() {
        return appUserDao.findAll();
    }

    @PostMapping
    @IsAdmin
    @JsonView(AppUserView.class)
    public ResponseEntity<AppUser> create(@Valid @RequestBody NouvelUtilisateurDto dto) {
        String email = dto.email().trim().toLowerCase(Locale.ROOT);
        if (appUserDao.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Un compte existe déjà avec cet email");
        }
        AppUser user = new AppUser();
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(dto.password()));
        user.setRole(dto.role());
        appUserDao.save(user);
        return new ResponseEntity<>(user, HttpStatus.CREATED);
    }
}
