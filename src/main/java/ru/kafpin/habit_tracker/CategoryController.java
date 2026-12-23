package ru.kafpin.habit_tracker;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import ru.kafpin.habit_tracker.dto.CategoryDto;
import ru.kafpin.habit_tracker.dto.CreateCategoryRequest;
import ru.kafpin.habit_tracker.repository.CategoryRepository;
import ru.kafpin.habit_tracker.repository.UserRepository;

import java.util.List;
import java.util.stream.Collectors;

@Tag(name = "Категории", description = "Список и создание категорий")
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public CategoryController(CategoryRepository categoryRepository, UserRepository userRepository) {
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    @Operation(summary = "Доступные категории")
    @GetMapping
    public ResponseEntity<List<CategoryDto>> getAvailableCategories() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElseThrow();

        List<CategoryDto> categories = categoryRepository.findAvailableForUser(currentUser).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());

        return ResponseEntity.ok(categories);
    }

    @Operation(summary = "Создать категорию (администратор - системную, пользователь - личную)")
    @PostMapping
    public ResponseEntity<?> createCategory(@RequestBody CreateCategoryRequest request) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElseThrow();

        boolean isAdmin = currentUser.getRole().name().equals("ROLE_ADMIN");

        if (isAdmin) {
            if (categoryRepository.existsByNameAndIsSystemTrue(request.getName())) {
                return ResponseEntity.badRequest().body("Системная категория с таким названием уже существует");
            }
            Category category = new Category();
            category.setName(request.getName());
            category.setIsSystem(true);
            category.setCreatedBy(null);
            categoryRepository.save(category);
            return ResponseEntity.status(HttpStatus.CREATED).body(mapToDto(category));
        } else {
            if (categoryRepository.existsByNameAndCreatedBy(request.getName(), currentUser)) {
                return ResponseEntity.badRequest().body("У вас уже есть категория с таким названием");
            }
            Category category = new Category();
            category.setName(request.getName());
            category.setIsSystem(false);
            category.setCreatedBy(currentUser);
            categoryRepository.save(category);
            return ResponseEntity.status(HttpStatus.CREATED).body(mapToDto(category));
        }
    }

    private CategoryDto mapToDto(Category category) {
        CategoryDto dto = new CategoryDto();
        dto.setId(category.getId());
        dto.setName(category.getName());
        dto.setIsSystem(category.getIsSystem());
        return dto;
    }
}