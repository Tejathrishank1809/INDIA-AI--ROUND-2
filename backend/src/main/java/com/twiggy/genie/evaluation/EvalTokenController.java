package com.twiggy.genie.evaluation;

import com.twiggy.genie.security.JwtService;
import com.twiggy.genie.user.User;
import com.twiggy.genie.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/eval")
public class EvalTokenController {
    private final UserRepository users; private final JwtService jwt;
    public EvalTokenController(UserRepository users, JwtService jwt){this.users=users;this.jwt=jwt;}
    public record Profile(@NotBlank @Pattern(regexp="veg|jain|eggetarian|nonveg") String diet,
        List<String> allergens, @NotBlank String city, @NotNull @DecimalMin("0.01") BigDecimal budget) {}
    @PostMapping("/token") @ResponseStatus(HttpStatus.CREATED)
    public Map<String,String> token(@Valid @RequestBody Profile p) {
        User u=new User(); String unique="eval-"+java.util.UUID.randomUUID()+"@twiggy.local";
        u.setEmail(unique); u.setPasswordHash("EVAL_ACCOUNT_NO_PASSWORD_LOGIN");
        u.setFullName("Evaluation User"); u.setDiet(p.diet()); u.setAllergens(p.allergens());
        u.setCity(p.city()); u.setDefaultBudget(p.budget());
        users.save(u);
        return Map.of("token",jwt.generate(u.getEmail(),u.getId()));
    }
}
