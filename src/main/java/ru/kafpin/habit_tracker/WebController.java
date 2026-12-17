package ru.kafpin.habit_tracker;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import ru.kafpin.habit_tracker.repository.UserRepository;

@Controller
public class WebController {

    private final UserRepository userRepository;

    public WebController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/admin")
    public String adminPanel() {
        return "admin_dashboard";
    }

    @GetMapping("/admin/users")
    public String userList(Model model) {
        model.addAttribute("users", userRepository.findAll());
        return "admin_users";
    }
}