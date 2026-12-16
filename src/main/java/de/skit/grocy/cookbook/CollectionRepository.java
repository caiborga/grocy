package de.skit.grocy.cookbook;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

interface CollectionRepository extends JpaRepository<RecipeCollection, UUID> {
    List<RecipeCollection> findByOwnerIdOrOwnerIdIsNull(UUID ownerId);
    List<RecipeCollection> findByOwnerIdIsNull();
    boolean existsByImportKey(String importKey);
}
