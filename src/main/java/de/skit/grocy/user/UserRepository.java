package de.skit.grocy.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<UserEntity, UUID> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserEntity u where u.id = :id and u.deletedAt is null")
    Optional<UserEntity> lockActiveById(@Param("id") UUID id);

    Optional<UserEntity> findByEmail(String email);

    boolean existsByEmail(String email);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update UserEntity user
            set user.magicMode = coalesce(:enabled, user.magicMode),
                user.magicCursorTrail = coalesce(:cursorTrail, user.magicCursorTrail),
                user.magicCheckFairy = coalesce(:checkFairy, user.magicCheckFairy),
                user.magicCheckDust = coalesce(:checkDust, user.magicCheckDust),
                user.magicBackgroundIntensity = coalesce(:intensity, user.magicBackgroundIntensity),
                user.magicBackground = coalesce(:background, user.magicBackground),
                user.updatedAt = :updatedAt
            where user.id = :userId and user.deletedAt is null
            """)
    int updateMagicMode(@Param("userId") UUID userId, @Param("enabled") Boolean enabled,
            @Param("cursorTrail") Boolean cursorTrail, @Param("checkFairy") Boolean checkFairy,
            @Param("checkDust") Boolean checkDust, @Param("background") Boolean background,
            @Param("intensity") Integer intensity, @Param("updatedAt") OffsetDateTime updatedAt);

    long countByDeletedAtIsNull();

    long countByDeletedAtIsNullAndCreatedAtAfter(OffsetDateTime createdAfter);

    long countByDeletedAtIsNullAndLastLoginAtAfter(OffsetDateTime lastLoginAfter);
}
