package de.skit.grocy.cookbook;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.skit.grocy.recipe.*;
import de.skit.grocy.recipe.dto.RecipeCreate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ApplicationArguments;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import java.nio.file.*;
import java.util.List;

@Component
@RequiredArgsConstructor
class CollectionImport implements ApplicationRunner {
    private final CollectionRepository books;
    private final RecipeRepository recipes;
    private final ObjectMapper mapper;
    private final JdbcTemplate jdbc;

    @Value("${app.cookbook.path:private-cookbook/recipes.json}")
    private Path file;

    record Seed(String key, String name, List<RecipeCreate> recipes) {}

    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        // Hibernate update does not relax constraints on existing PostgreSQL columns.
        if (Boolean.TRUE.equals(jdbc.queryForObject("""
                select count(*) > 0 from information_schema.columns
                where table_schema = current_schema and table_name = 'recipes'
                and column_name in ('household_id','created_by_id') and is_nullable = 'NO'
                """, Boolean.class))) {
            jdbc.execute("alter table recipes alter column household_id drop not null, alter column created_by_id drop not null");
        }
        if (Files.notExists(file)) return;
        var root = mapper.readTree(file.toFile());
        String key = root.required("key").asText();
        if (books.existsByImportKey(key)) return;
        Seed seed = mapper.treeToValue(root, Seed.class);
        RecipeCollection book = new RecipeCollection();
        book.setName(seed.name());
        book.setImportKey(key);
        books.save(book);
        for (RecipeCreate data : seed.recipes()) {
            RecipeEntity recipe = RecipeService.build(data);
            recipe.setCollection(book);
            recipes.save(recipe);
        }
    }
}
