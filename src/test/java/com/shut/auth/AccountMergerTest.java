package com.shut.auth;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountMergerTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final AccountMerger merger = new AccountMerger(jdbc);

    private void references() {
        when(jdbc.queryForList(anyString())).thenReturn(List.of(
                Map.of("tbl", "studios", "col", "owner_id"),
                Map.of("tbl", "user_roles", "col", "user_id"),
                Map.of("tbl", "web_sessions", "col", "user_id")));
    }

    @Test
    void everyTableThatPointsAtTheProfileIsMovedExceptRoles() {
        references();

        merger.moveEverything(1L, 2L);

        verify(jdbc).update("update \"studios\" set \"owner_id\" = ? where \"owner_id\" = ?", 2L, 1L);
        verify(jdbc).update("update \"web_sessions\" set \"user_id\" = ? where \"user_id\" = ?", 2L, 1L);
        verify(jdbc, never()).update(org.mockito.ArgumentMatchers.contains("user_roles"),
                org.mockito.ArgumentMatchers.<Object>any(), org.mockito.ArgumentMatchers.<Object>any());
    }

    @Test
    void aCollisionBecomesAMergeConflict() {
        references();
        when(jdbc.update("update \"studios\" set \"owner_id\" = ? where \"owner_id\" = ?", 2L, 1L))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> merger.moveEverything(1L, 2L)).isInstanceOf(AccountMergeConflictException.class);
    }

    @Test
    void movingAProfileOntoItselfDoesNothing() {
        merger.moveEverything(1L, 1L);

        verify(jdbc, never()).queryForList(anyString());
    }
}
