package de.skit.grocy.cookbook;

import de.skit.grocy.security.*;
import de.skit.grocy.common.exceptions.EntityNotFoundException;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;
import lombok.RequiredArgsConstructor;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CollectionAccess {
    private final CollectionRepository books;
    private final Environment environment;
    private final PlatformAdminService admins;

    boolean local() {
        return environment.matchesProfiles("local & !prod");
    }

    boolean manages(RecipeCollection book, UserPrincipal principal) {
        return book.getOwnerId() == null ? admins.isAdmin(principal.getUser())
                : book.getOwnerId().equals(principal.getUser().getId());
    }

    public RecipeCollection writable(UUID id, UserPrincipal principal) {
        RecipeCollection book = books.findById(id).orElseThrow(() -> new EntityNotFoundException("Sammlung"));
        if (!manages(book, principal)) throw new AccessDeniedException("Keine Berechtigung");
        return book;
    }

    public List<RecipeCollection> visible(UserPrincipal principal) {
        UUID userId = principal.getUser().getId();
        String email = principal.getUsername().strip().toLowerCase(Locale.ROOT);
        return books.findByOwnerIdOrOwnerIdIsNull(userId).stream()
                .filter(b -> userId.equals(b.getOwnerId()) || local()
                        || principal.isEnabled() && b.getEmails().contains(email))
                .toList();
    }
}
