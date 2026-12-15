package de.skit.grocy.items;

import de.skit.grocy.activity.ListActivityService;
import de.skit.grocy.activity.ListActivityType;
import de.skit.grocy.common.exceptions.EntityNotFoundException;
import de.skit.grocy.common.exceptions.NotFoundException;
import de.skit.grocy.households.HouseholdEntity;
import de.skit.grocy.households.member.HouseholdMemberRepository;
import de.skit.grocy.items.dto.ItemCreate;
import de.skit.grocy.items.dto.ItemPatch;
import de.skit.grocy.items.dto.ListItem;
import de.skit.grocy.lists.ItemSort;
import de.skit.grocy.lists.ListEntity;
import de.skit.grocy.lists.ListRepository;
import de.skit.grocy.common.enums.Permission;
import de.skit.grocy.security.HouseholdAuthorizationService;
import de.skit.grocy.security.UserPrincipal;
import de.skit.grocy.user.UserEntity;
import jakarta.transaction.Transactional;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ItemService {

    private final ItemRepository repository;
    private final ListRepository listRepository;
    private final HouseholdMemberRepository householdMemberRepository;
    private final ListActivityService listActivityService;
    private final HouseholdAuthorizationService householdAuth;

    public ItemService(ItemRepository repository, ListRepository listRepository,
            HouseholdMemberRepository householdMemberRepository,
            ListActivityService listActivityService,
            HouseholdAuthorizationService householdAuth) {
        this.repository = repository;
        this.listRepository = listRepository;
        this.householdMemberRepository = householdMemberRepository;
        this.listActivityService = listActivityService;
        this.householdAuth = householdAuth;
    }

    @Transactional
    public ListItem createItem(UUID listId, ItemCreate dto, UserPrincipal principal) {

        UserEntity user = principal.getUser();

        ListEntity list = listRepository.findById(listId)
                .orElseThrow(() -> new NotFoundException("List not found"));

        householdAuth.require(list.getHousehold().getId(), user, Permission.ITEM_RENAME);

        ItemEntity item = new ItemEntity();
        item.setTitle(dto.title());
        item.setList(list);
        item.setHousehold(list.getHousehold());
        item.setCreatedBy(user);
        item.setQuantity(dto.quantity());
        item.setUnitText(normalizeText(dto.unitText()));
        item.setBrand(normalizeText(dto.brand()));
        item.setNotes(dto.notes());
        if (list.isTodo() && dto.todo() != null) item.setTodo(dto.todo());

        repository.save(item);

        listActivityService.record(
                list,
                user,
                ListActivityType.ITEM_ADDED,
                item.getId(),
                item.getTitle(),
                null,
                null);

        return toDto(item);
    }

    public List<ListItem> getItems(UUID listId, String filter, String sort,
            UserPrincipal principal) {

        ListEntity list = listRepository.findById(listId)
                .orElseThrow(() -> new EntityNotFoundException("List not found"));

        householdAuth.require(list.getHousehold().getId(), principal.getUser(), Permission.LIST_READ);

        String normalizedFilter = (filter == null) ? "all" : filter.toLowerCase();

        Sort springSort = ItemSort.fromString(sort).toSort();

        List<ItemEntity> entities = switch (normalizedFilter) {
            case "all" -> repository.findByList(list, springSort);
            case "open" -> repository.findByListAndChecked(list, false, springSort);
            case "checked" -> repository.findByListAndChecked(list, true, springSort);
            default -> throw new IllegalArgumentException("Invalid filter: " + filter);
        };

        return entities.stream().map(this::toDto).toList();
    }

    public Optional<ListItem> getItem(UUID listId, UUID itemId, UserPrincipal principal) {

        ListEntity list = listRepository.findById(listId)
                .orElseThrow(() -> new EntityNotFoundException("List not found"));

        householdAuth.require(list.getHousehold().getId(), principal.getUser(), Permission.LIST_READ);

        return repository.findByIdAndList(itemId, list).map(this::toDto);
    }

    @Transactional
    public ListItem deleteItem(UUID listId, UUID itemId, UserPrincipal principal) {

        ListEntity list = listRepository.findById(listId)
                .orElseThrow(() -> new EntityNotFoundException("List not found"));

        householdAuth.require(list.getHousehold().getId(), principal.getUser(), Permission.ITEM_DELETE);

        ItemEntity item = repository.findByIdAndList(itemId, list)
                .orElseThrow(() -> new EntityNotFoundException("Item not found"));

        String title = item.getTitle();
        UUID deletedId = item.getId();

        repository.delete(item);

        listActivityService.record(
                list,
                principal.getUser(),
                ListActivityType.ITEM_DELETED,
                deletedId,
                title,
                null,
                null);

        return toDto(item);

    }

    @Transactional
    public int deleteCheckedItems(UUID listId, UserPrincipal principal) {
        ListEntity list = listRepository.findById(listId)
                .orElseThrow(() -> new EntityNotFoundException("List not found"));

        householdAuth.require(list.getHousehold().getId(), principal.getUser(), Permission.ITEM_DELETE);

        int deleted = repository.deleteByListAndCheckedTrue(list);

        if (deleted > 0) {
            listActivityService.record(
                    list,
                    principal.getUser(),
                    ListActivityType.CHECKED_CLEARED,
                    null,
                    null,
                    deleted,
                    null);
        }

        return deleted;
    }

    @Transactional
    public ListItem setChecked(UUID listId, UUID itemId, boolean checked, UserPrincipal principal) {

        ListEntity list = listRepository.findById(listId)
                .orElseThrow(() -> new EntityNotFoundException("List not found"));

        householdAuth.require(list.getHousehold().getId(), principal.getUser(), Permission.ITEM_TOGGLE);

        ItemEntity item = repository.findByIdAndList(itemId, list)
                .orElseThrow(() -> new EntityNotFoundException("Item not found"));

        if (item.isChecked() != checked) {
            item.setChecked(checked);
            listActivityService.record(
                    list,
                    principal.getUser(),
                    checked ? ListActivityType.ITEM_CHECKED : ListActivityType.ITEM_UNCHECKED,
                    item.getId(),
                    item.getTitle(),
                    null,
                    null);
        }

        return toDto(item);
    }

    @Transactional
    public ListItem updateItem(UUID listId, UUID itemId, ItemPatch body, UserPrincipal principal) {
        ListEntity list = listRepository.findById(listId)
                .orElseThrow(() -> new EntityNotFoundException("List not found"));

        householdAuth.requireMember(list.getHousehold().getId(), principal.getUser());
        if (body.title() != null) {
            householdAuth.require(list.getHousehold().getId(), principal.getUser(), Permission.ITEM_RENAME);
        }
        if (body.checked() != null) {
            householdAuth.require(list.getHousehold().getId(), principal.getUser(), Permission.ITEM_TOGGLE);
        }

        ItemEntity item = repository.findByIdAndList(itemId, list)
                .orElseThrow(() -> new EntityNotFoundException("Item not found"));

        boolean titleChanged = false;
        Boolean checkedChangedTo = null;

        if (body.checked() != null && item.isChecked() != body.checked()) {
            item.setChecked(body.checked());
            checkedChangedTo = body.checked();
        }

        if (body.title() != null) {
            String trimmed = body.title().trim();
            if (trimmed.isEmpty()) {
                throw new IllegalArgumentException("title must not be blank");
            }
            item.setTitle(trimmed);
            item.setQuantity(body.quantity());
            item.setUnitText(normalizeText(body.unitText()));
            item.setBrand(normalizeText(body.brand()));
            if (list.isTodo() && body.todo() != null) item.setTodo(body.todo());
            titleChanged = true;
        }

        if (body.checked() == null && body.title() == null) {
            throw new IllegalArgumentException("No fields provided to update");
        }

        if (titleChanged) {
            listActivityService.record(
                    list,
                    principal.getUser(),
                    ListActivityType.ITEM_UPDATED,
                    item.getId(),
                    item.getTitle(),
                    null,
                    null);
        } else if (checkedChangedTo != null) {
            listActivityService.record(
                    list,
                    principal.getUser(),
                    checkedChangedTo
                            ? ListActivityType.ITEM_CHECKED
                            : ListActivityType.ITEM_UNCHECKED,
                    item.getId(),
                    item.getTitle(),
                    null,
                    null);
        }

        return toDto(item);
    }

    private ListItem toDto(ItemEntity entity) {
        return new ListItem(entity.getId(), entity.getList().getId(), entity.getHousehold().getId(),
                entity.getTitle(), entity.getQuantity(), entity.getUnitText(), entity.getBrand(),
                entity.getCategoryId(), entity.isChecked(), entity.getNotes(),
                entity.getSortIndex(), entity.getVersion(), entity.getCreatedBy().getId(),
                entity.getCreatedAt(), entity.getUpdatedAt(), entity.getSourceRecipeId(),
                entity.getSourceRecipeTitle(), entity.getTodo());
    }

    private String normalizeText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
