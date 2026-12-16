package de.skit.grocy.cookbook;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.util.*;

@Entity
@Getter
@Setter
public class RecipeCollection {
    @Id @GeneratedValue
    private UUID id;
    @Column(nullable = false)
    private String name;
    private UUID ownerId;
    @Column(unique = true)
    private String importKey;
    @ElementCollection
    private Set<String> folders = new HashSet<>();
    @ElementCollection
    private Set<String> emails = new HashSet<>();
    @Version
    private int version;
}
