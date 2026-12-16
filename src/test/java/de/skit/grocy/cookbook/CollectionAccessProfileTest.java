package de.skit.grocy.cookbook;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import static org.assertj.core.api.Assertions.assertThat;

class CollectionAccessProfileTest {
    @Test
    void localAccessDoesNotOverrideProduction() {
        MockEnvironment env = new MockEnvironment();
        CollectionAccess access = new CollectionAccess(null, env, null);
        env.setActiveProfiles("local");
        assertThat(access.local()).isTrue();
        env.setActiveProfiles("local", "prod");
        assertThat(access.local()).isFalse();
    }
}
