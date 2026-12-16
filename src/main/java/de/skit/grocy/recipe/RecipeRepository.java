package de.skit.grocy.recipe;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecipeRepository extends JpaRepository<RecipeEntity, UUID> {
    List<RecipeEntity> findByHouseholdId(UUID householdId);

    Optional<RecipeEntity> findByIdAndHouseholdId(UUID id, UUID householdId);

    List<RecipeEntity> findByCollectionIdIn(List<UUID> ids);
    Optional<RecipeEntity> findByIdAndCollectionIdIn(UUID id, List<UUID> ids);
    long countByCollectionId(UUID collectionId);
    long countByHouseholdId(UUID householdId);

    void deleteByHouseholdId(UUID householdId);
}
