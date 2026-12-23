package com.twiggy.genie.auth;

import com.twiggy.genie.security.JwtService;
import com.twiggy.genie.user.User;
import com.twiggy.genie.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserRepository users; private final PasswordEncoder encoder; private final JwtService jwt;
    public AuthController(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users=users; this.encoder=encoder; this.jwt=jwt;
    }
    public record SignupRequest(@NotBlank String fullName, @Email @NotBlank String email,
        @Size(min=8) String password, String address,
        @Pattern(regexp="(?i)veg|nonveg|jain|eggetarian") String diet,
        List<String> allergens, @NotBlank String city, BigDecimal defaultBudget) {}
    public record LoginRequest(@Email @NotBlank String email, @NotBlank String password) {}
    @PostMapping("/signup") @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> signup(@Valid @RequestBody SignupRequest r) {
        if(users.existsByEmailIgnoreCase(r.email())) throw new ResponseStatusException(HttpStatus.CONFLICT,"Email already registered");
        User u=new User(); u.setFullName(r.fullName()); u.setEmail(r.email().toLowerCase());
        u.setPasswordHash(encoder.encode(r.password())); u.setAddress(r.address());
        u.setDiet(r.diet()==null?"veg":r.diet().toLowerCase()); u.setAllergens(r.allergens());
        u.setCity(r.city()); u.setDefaultBudget(r.defaultBudget()==null?new BigDecimal("500"):r.defaultBudget());
        users.save(u); return tokenResponse(u);
    }
    @PostMapping("/login")
    public Map<String,Object> login(@Valid @RequestBody LoginRequest r) {
        User u=users.findByEmailIgnoreCase(r.email()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid credentials"));
        if(!encoder.matches(r.password(),u.getPasswordHash())) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid credentials");
        return tokenResponse(u);
    }
    private Map<String,Object> tokenResponse(User u) {
        return Map.of("token",jwt.generate(u.getEmail(),u.getId()),"user",Map.of(
            "id",u.getId(),"email",u.getEmail(),"fullName",u.getFullName(),"diet",u.getDiet(),
            "allergens",u.getAllergens(),"city",u.getCity(),"defaultBudget",u.getDefaultBudget()));
    }
}
