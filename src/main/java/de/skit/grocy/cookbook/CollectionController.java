package de.skit.grocy.cookbook;

import de.skit.grocy.recipe.*;
import de.skit.grocy.recipe.dto.*;
import de.skit.grocy.recipe.ingredient.dto.RecipeIngredientCreate;
import de.skit.grocy.recipe.step.dto.RecipeStepCreate;
import de.skit.grocy.security.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@RestController
@RequestMapping("/api/collections")
@RequiredArgsConstructor
@Transactional
class CollectionController {
    private final CollectionAccess access;
    private final CollectionRepository books;
    private final RecipeRepository recipes;
    private final RecipeService service;
    private final PlatformAdminService admins;

    record Info(UUID id, String name, boolean writable, boolean personal, Set<String> folders) {}
    record AdminInfo(UUID id, String name, long count, boolean local, Set<String> emails) {}
    record Name(@NotBlank @Size(max=120) String name, boolean central) {}
    record Grant(@NotBlank @Email @Size(max=254) String email, boolean allow) {}
    record Destination(UUID collectionId, String folder) {}

    @GetMapping
    List<Info> list(@AuthenticationPrincipal UserPrincipal user) {
        return access.visible(user).stream().map(b -> new Info(b.getId(), b.getName(),
                access.manages(b, user), b.getOwnerId() != null, new TreeSet<>(b.getFolders()))).toList();
    }

    @GetMapping("/admin")
    List<AdminInfo> admin(@AuthenticationPrincipal UserPrincipal user) {
        admins.requireAdmin(user.getUser());
        return books.findByOwnerIdIsNull().stream().map(b -> new AdminInfo(b.getId(), b.getName(),
                recipes.countByCollectionId(b.getId()), access.local(), new TreeSet<>(b.getEmails()))).toList();
    }

    @PostMapping
    UUID create(@AuthenticationPrincipal UserPrincipal user, @Valid @RequestBody Name input) {
        RecipeCollection book = new RecipeCollection();
        if (input.central()) admins.requireAdmin(user.getUser());
        else book.setOwnerId(user.getUser().getId());
        book.setName(input.name().strip());
        return books.save(book).getId();
    }

    @PutMapping("/{id}/access")
    void share(@AuthenticationPrincipal UserPrincipal user, @PathVariable UUID id, @Valid @RequestBody Grant input) {
        admins.requireAdmin(user.getUser());
        RecipeCollection book = access.writable(id, user);
        if (book.getOwnerId() != null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        String email = input.email().strip().toLowerCase(Locale.ROOT);
        if (input.allow()) book.getEmails().add(email);
        else book.getEmails().remove(email);
    }

    @PostMapping("/{id}/folders")
    void folder(@AuthenticationPrincipal UserPrincipal user, @PathVariable UUID id, @Valid @RequestBody Name input) {
        RecipeCollection book = access.writable(id, user);
        String path = "";
        for (String part : input.name().split("/", -1)) {
            if (part.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            path = path.isEmpty() ? part.strip() : path + "/" + part.strip();
            book.getFolders().add(path);
        }
    }

    @PostMapping("/{id}/recipes")
    UUID createRecipe(@AuthenticationPrincipal UserPrincipal user, @PathVariable UUID id,
                      @RequestParam(required = false) String folder, @Valid @RequestBody RecipeCreate data) {
        RecipeCollection book = access.writable(id, user);
        checkFolder(book, folder);
        RecipeEntity recipe = RecipeService.build(data);
        recipe.setCreatedBy(user.getUser());
        recipe.setCollection(book);
        recipe.setFolder(folder);
        return recipes.save(recipe).getId();
    }

    @PostMapping("/copy/{household}/{recipeId}")
    UUID copy(@AuthenticationPrincipal UserPrincipal user, @PathVariable UUID household,
              @PathVariable UUID recipeId, @RequestBody Destination target) {
        Recipe source = service.getRecipe(household, recipeId, user);
        RecipeCreate data = new RecipeCreate(source.title(), source.description(), source.baseServings(),
                source.prepTimeMinutes(), source.ingredients().stream().map(i ->
                    new RecipeIngredientCreate(i.name(), i.quantity(), i.unitText(), i.sortIndex())).toList(),
                source.steps().stream().map(s -> new RecipeStepCreate(s.instruction(), s.sortIndex())).toList());
        if (target.collectionId() == null) return service.createRecipe(household, data, user).id();
        return createRecipe(user, target.collectionId(), target.folder(), data);
    }

    private void checkFolder(RecipeCollection book, String folder) {
        if (folder != null && !book.getFolders().contains(folder))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }

    @PutMapping("/{id}/recipes/{recipeId}")
    void move(@AuthenticationPrincipal UserPrincipal user, @PathVariable UUID id, @PathVariable UUID recipeId,
              @RequestBody Destination target) {
        RecipeCollection book = access.writable(id, user);
        checkFolder(book, target.folder());
        recipes.findByIdAndCollectionIdIn(recipeId, List.of(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)).setFolder(target.folder());
    }
}
