package de.skit.grocy.recipe;

import de.skit.grocy.cookbook.CollectionAccess;
import de.skit.grocy.cookbook.RecipeCollection;
import java.util.stream.Stream;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import de.skit.grocy.activity.ListActivityService;
import de.skit.grocy.activity.ListActivityType;
import de.skit.grocy.common.exceptions.EntityNotFoundException;
import de.skit.grocy.common.exceptions.NotFoundException;
import de.skit.grocy.households.HouseholdEntity;
import de.skit.grocy.households.HouseholdRepository;
import de.skit.grocy.items.ItemEntity;
import de.skit.grocy.items.ItemRepository;
import de.skit.grocy.lists.ListEntity;
import de.skit.grocy.lists.ListRepository;
import de.skit.grocy.recipe.dto.RecipeAddToList;
import de.skit.grocy.recipe.dto.Recipe;
import de.skit.grocy.recipe.dto.RecipeCreate;
import de.skit.grocy.recipe.ingredient.IngredientEntity;
import de.skit.grocy.recipe.ingredient.dto.RecipeIngredient;
import de.skit.grocy.recipe.step.StepEntity;
import de.skit.grocy.recipe.step.dto.RecipeStep;
import de.skit.grocy.security.HouseholdAuthorizationService;
import de.skit.grocy.security.UserPrincipal;
import de.skit.grocy.common.enums.Permission;
import de.skit.grocy.user.UserEntity;
import jakarta.transaction.Transactional;

@Service
public class RecipeService {

    private final CollectionAccess collectionAccess;
    private final HouseholdRepository householdRepository;
    private final RecipeRepository recipeRepository;
    private final ListRepository listRepository;
    private final ItemRepository itemRepository;
    private final ListActivityService listActivityService;
    private final HouseholdAuthorizationService householdAuth;

    public RecipeService(HouseholdRepository householdRepository,
            RecipeRepository recipeRepository,
            ListRepository listRepository,
            ItemRepository itemRepository,
            ListActivityService listActivityService,
            HouseholdAuthorizationService householdAuth, CollectionAccess collectionAccess) {
        this.collectionAccess = collectionAccess;
        this.householdRepository = householdRepository;
        this.recipeRepository = recipeRepository;
        this.listRepository = listRepository;
        this.itemRepository = itemRepository;
        this.listActivityService = listActivityService;
        this.householdAuth = householdAuth;
    }

    @Transactional
    public Recipe createRecipe(UUID householdId, RecipeCreate dto, UserPrincipal principal) {

        UserEntity user = principal.getUser();
        householdAuth.require(householdId, user, Permission.RECIPE_EDIT);
        HouseholdEntity household = householdRepository.findById(householdId)
                .orElseThrow(() -> new NotFoundException("Nicht gefunden"));

        RecipeEntity recipe = build(dto);
        recipe.setHousehold(household);
        recipe.setCreatedBy(user);
        return toDto(recipeRepository.save(recipe));
    }

    public static RecipeEntity build(RecipeCreate dto) {
        RecipeEntity recipe = new RecipeEntity();

        applyRecipe(recipe, dto);
        return recipe;
    }

    private static void applyRecipe(RecipeEntity recipe, RecipeCreate dto) {
        recipe.setTitle(dto.title());
        recipe.setDescription(dto.description());
        recipe.setBaseServings(dto.baseServings());
        recipe.setPrepTimeMinutes(dto.prepTimeMinutes());

        recipe.getIngredients().clear();
        dto.ingredients().forEach(i -> {
            IngredientEntity ingredient = new IngredientEntity();
            ingredient.setRecipe(recipe);
            ingredient.setName(i.name());
            ingredient.setQuantity(i.quantity());
            ingredient.setUnitText(i.unitText());
            ingredient.setSortIndex(i.sortIndex());
            recipe.getIngredients().add(ingredient);
        });

        recipe.getSteps().clear();
        dto.steps().forEach(s -> {
            StepEntity step = new StepEntity();
            step.setRecipe(recipe);
            step.setInstruction(s.instruction());
            step.setSortIndex(s.sortIndex());
            recipe.getSteps().add(step);
        });
    }

    private List<UUID> visibleIds(UserPrincipal principal) {
        return collectionAccess.visible(principal).stream().map(RecipeCollection::getId).toList();
    }

    @Transactional
    public List<Recipe> getRecipes(UUID householdId, String sort, UserPrincipal principal) {
        householdAuth.require(householdId, principal.getUser(), Permission.RECIPE_READ);

        householdRepository.findById(householdId)
                .orElseThrow(() -> new EntityNotFoundException("Household not found"));

        List<RecipeEntity> recipes = recipeRepository.findByHouseholdId(householdId);
        return Stream.concat(recipes.stream(), recipeRepository.findByCollectionIdIn(visibleIds(principal)).stream())
                .map(this::toDto).toList();

    }

    @Transactional
    public Recipe getRecipe(UUID householdId, UUID recipeId, UserPrincipal principal) {
        householdAuth.require(householdId, principal.getUser(), Permission.RECIPE_READ);
        householdRepository.findById(householdId)
                .orElseThrow(() -> new EntityNotFoundException("Household not found"));

        return recipeRepository.findByIdAndHouseholdId(recipeId, householdId)
                .or(() -> recipeRepository.findByIdAndCollectionIdIn(recipeId, visibleIds(principal)))
                .map(this::toDto)
                .orElseThrow(() -> new EntityNotFoundException("Recipe not found"));
    }

    @Transactional
    public Recipe updateRecipe(UUID householdId, UUID recipeId, RecipeCreate dto,
            UserPrincipal principal) {

        RecipeEntity recipe = editable(householdId, recipeId, principal);

        applyRecipe(recipe, dto);
        return toDto(recipe);
    }

    @Transactional
    public void deleteRecipe(UUID householdId, UUID recipeId, UserPrincipal principal) {
        recipeRepository.delete(editable(householdId, recipeId, principal));
    }

    private RecipeEntity editable(UUID householdId, UUID recipeId, UserPrincipal principal) {
        householdAuth.require(householdId, principal.getUser(), Permission.RECIPE_READ);
        var householdRecipe = recipeRepository.findByIdAndHouseholdId(recipeId, householdId);
        if (householdRecipe.isPresent()) {
            householdAuth.require(householdId, principal.getUser(), Permission.RECIPE_EDIT);
            return householdRecipe.get();
        }
        RecipeEntity recipe = recipeRepository.findByIdAndCollectionIdIn(recipeId, visibleIds(principal))
                .orElseThrow(() -> new EntityNotFoundException("Recipe not found"));
        collectionAccess.writable(recipe.getCollection().getId(), principal);
        return recipe;
    }

    @Transactional
    public int addToList(UUID householdId, UUID recipeId, RecipeAddToList dto,
            UserPrincipal principal) {

        householdAuth.require(householdId, principal.getUser(), Permission.RECIPE_EDIT);
        Recipe recipe = getRecipe(householdId, recipeId, principal);

        ListEntity list = listRepository.findById(dto.listId())
                .orElseThrow(() -> new EntityNotFoundException("List not found"));

        if (list.isTodo() || !list.getHousehold().getId().equals(householdId)) {
            throw new EntityNotFoundException("List not found");
        }

        double factor = (double) dto.servings() / recipe.baseServings();

        List<ItemEntity> items = recipe.ingredients().stream()
                .map(ingredient -> {
                    ItemEntity item = new ItemEntity();
                    item.setList(list);
                    item.setHousehold(list.getHousehold());
                    item.setCreatedBy(principal.getUser());
                    item.setTitle(ingredient.name());
                    item.setQuantity(scaleQuantity(ingredient.quantity(), factor));
                    item.setUnitText(ingredient.unitText());
                    item.setSourceRecipeId(recipe.id());
                    item.setSourceRecipeTitle(recipe.title());
                    item.setSortIndex(ingredient.sortIndex());
                    return item;
                })
                .toList();

        itemRepository.saveAll(items);

        if (!items.isEmpty()) {
            listActivityService.record(
                    list,
                    principal.getUser(),
                    ListActivityType.RECIPE_ADDED_TO_LIST,
                    null,
                    null,
                    items.size(),
                    recipe.title());
        }

        return items.size();
    }

    private Double scaleQuantity(Double quantity, double factor) {
        if (quantity == null) {
            return null;
        }

        return Math.round(quantity * factor * 100.0) / 100.0;
    }

    private Recipe toDto(RecipeEntity entity) {
        RecipeCollection book = entity.getCollection();
        return new Recipe(entity.getId(), book == null ? entity.getHousehold().getId() : null,
                entity.getCreatedBy() == null ? null : entity.getCreatedBy().getId(), entity.getTitle(), entity.getDescription(),
                entity.getBaseServings(), entity.getVersion(), entity.getPrepTimeMinutes(),
                entity.getIngredients().stream()
                        .map(i -> new RecipeIngredient(i.getId(), i.getName(), i.getQuantity(),
                                i.getUnitText(), i.getSortIndex()))
                        .toList(),
                entity.getSteps().stream()
                        .map(s -> new RecipeStep(s.getId(), s.getInstruction(), s.getSortIndex()))
                        .toList(),
                entity.getCreatedAt(), entity.getUpdatedAt(), book == null ? null : book.getId(),
                entity.getFolder());
    }

}
