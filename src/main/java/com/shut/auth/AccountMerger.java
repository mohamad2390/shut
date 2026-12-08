package com.shut.auth;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Hands everything that belongs to one profile over to another: every table with a foreign key to {@code users}
 * is found in the database catalog, so a table added later is moved too without anyone remembering to list it.
 * Roles are not moved here (the caller adds them to the target); they would only collide.
 *
 * <p>A collision, say both profiles own a studio where one is allowed per owner, throws
 * {@link AccountMergeConflictException}; the caller's transaction then rolls back and nothing has moved.
 */
@Service
public class AccountMerger {

    private static final String ROLES_TABLE = "user_roles";

    private static final String REFERENCES = """
            select cl.relname as tbl, att.attname as col
            from pg_constraint c
            join pg_class cl on cl.oid = c.conrelid
            join pg_attribute att on att.attrelid = c.conrelid and att.attnum = c.conkey[1]
            where c.contype = 'f' and c.confrelid = 'users'::regclass and array_length(c.conkey, 1) = 1
            """;

    private final JdbcTemplate jdbc;

    public AccountMerger(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void moveEverything(Long fromUserId, Long toUserId) {
        if (fromUserId.equals(toUserId)) {
            return;
        }
        List<Map<String, Object>> references = jdbc.queryForList(REFERENCES);
        try {
            for (Map<String, Object> reference : references) {
                String table = (String) reference.get("tbl");
                if (ROLES_TABLE.equals(table)) {
                    continue;
                }
                String column = (String) reference.get("col");
                jdbc.update("update " + quote(table) + " set " + quote(column) + " = ? where " + quote(column) + " = ?",
                        toUserId, fromUserId);
            }
        } catch (DataIntegrityViolationException e) {
            throw new AccountMergeConflictException("Both profiles hold data that collides", e);
        }
    }

    private static String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }
}
