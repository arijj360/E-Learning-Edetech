package com.oralis.userprogress;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import javax.sql.DataSource;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "edetech.demo.seed", havingValue = "true")
public class LocalDemoUsers {
    private final DataSource source;

    public LocalDemoUsers(DataSource source) {
        this.source = source;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void seedLearner() throws Exception {
        try (Connection c = source.getConnection()) {
            String url = c.getMetaData().getURL().split(";", 2)[0];
            if (!"jdbc:h2:mem:userprogressdb".equals(url)) {
                System.out.println("Demo seed skipped: unexpected database.");
                return;
            }
            try (Statement s = c.createStatement()) {
                try (ResultSet rows = s.executeQuery(
                        "SELECT id, email, role FROM users WHERE id = 42 OR LOWER(email) = 'apprenant@edetech.local'")) {
                    if (rows.next()) {
                        boolean same = rows.getLong(1) == 42
                                && "apprenant@edetech.local".equals(rows.getString(2))
                                && "LEARNER".equals(rows.getString(3)) && !rows.next();
                        System.out.println(same ? "Demo learner 42 already present."
                                : "Demo seed skipped: ID or email conflict.");
                        return;
                    }
                }
                // Advance the H2 identity only if it could later generate ID 42.
                try (ResultSet rows = s.executeQuery(
                        "SELECT IDENTITY_BASE FROM INFORMATION_SCHEMA.COLUMNS "
                        + "WHERE TABLE_SCHEMA = CURRENT_SCHEMA AND LOWER(TABLE_NAME) = 'users' "
                        + "AND LOWER(COLUMN_NAME) = 'id'")) {
                    if (!rows.next() || rows.getObject(1) == null) {
                        System.out.println("Demo seed skipped: cannot verify H2 identity.");
                        return;
                    }
                    if (rows.getLong(1) <= 42) {
                        rows.close();
                        try (ResultSet ids = s.executeQuery("SELECT MAX(id) FROM users")) {
                            ids.next();
                            if (ids.getLong(1) >= 43) {
                                System.out.println("Demo seed skipped: unexpected ID range.");
                                return;
                            }
                        }
                        s.execute("ALTER TABLE users ALTER COLUMN id RESTART WITH 43");
                    }
                }
                try (PreparedStatement p = c.prepareStatement(
                        "INSERT INTO users (id, first_name, last_name, email, password, role, target_level, created_at) "
                        + "VALUES (42, 'Alice', 'Apprenant', 'apprenant@edetech.local', ?, 'LEARNER', 'B2', CURRENT_TIMESTAMP)")) {
                    p.setString(1, UUID.randomUUID().toString());
                    p.executeUpdate();
                }
                System.out.println("Edetech demo learner 42 ready.");
            }
        }
    }
}
