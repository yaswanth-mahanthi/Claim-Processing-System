package db.migration;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class V3__SeedDemoData extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws Exception {
        Connection connection = context.getConnection();
        String demoPassword = context.getConfiguration().getPlaceholders().get("demo-password");
        if (demoPassword == null || demoPassword.length() < 10 || demoPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Flyway placeholder demo-password must be between 10 and 72 UTF-8 bytes");
        }
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        long policyholderId = addUser(connection, encoder, demoPassword, "policyholder1", "policyholder1@claimflow.local", "POLICYHOLDER");
        addUser(connection, encoder, demoPassword, "adjuster1", "adjuster1@claimflow.local", "ADJUSTER");

        addClaim(connection, policyholderId, "CLM-2026-0001", "AUTO-884102", LocalDate.of(2026, 2, 14),
                "AUTO", 4850, 500, 25000, "UNDER_REVIEW", "Collision damage to the rear passenger door.");
        addClaim(connection, policyholderId, "CLM-2026-0002", "HLT-220716", LocalDate.of(2026, 3, 5),
                "HEALTH", 1860, 250, 50000, "APPROVED", "Emergency visit and follow-up diagnostic imaging.");
        addClaim(connection, policyholderId, "CLM-2026-0003", "HOM-736290", LocalDate.of(2026, 4, 21),
                "PROPERTY", 18200, 1000, 100000, "PARTIALLY_APPROVED", "Wind damage to roof and water intrusion in attic.");
        addClaim(connection, policyholderId, "CLM-2026-0004", "AUTO-884102", LocalDate.of(2026, 5, 9),
                "AUTO", 940, 500, 25000, "REJECTED", "Windshield cracked by road debris during commute.");
        addClaim(connection, policyholderId, "CLM-2026-0005", "HLT-220716", LocalDate.of(2026, 6, 2),
                "HEALTH", 6400, 250, 50000, "SUBMITTED", "Outpatient surgery and related hospital charges.");
    }

    private long addUser(Connection connection, BCryptPasswordEncoder encoder, String password,
            String username, String email, String role) throws Exception {
        String sql = "INSERT INTO users (username, password_hash, email, user_role, created_at, updated_at, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, 'active')";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            Timestamp now = Timestamp.valueOf(LocalDateTime.now());
            statement.setString(1, username);
            statement.setString(2, encoder.encode(password));
            statement.setString(3, email);
            statement.setString(4, role);
            statement.setTimestamp(5, now);
            statement.setTimestamp(6, now);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new IllegalStateException("Could not retrieve seeded user id");
                }
                return keys.getLong(1);
            }
        }
    }

    private void addClaim(Connection connection, long userId, String reference, String policyNumber,
            LocalDate incidentDate, String type, double amount, double deductible, double limit,
            String status, String description) throws Exception {
        String sql = "INSERT INTO claims (user_id, claim_date, claim_amount, email_id, claim_type, description, "
                + "claim_status, last_updated, claim_reference, policy_number, incident_date, deductible_amount, "
                + "coverage_limit, approved_payout_amount) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        long claimId;
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            Timestamp now = Timestamp.valueOf(LocalDateTime.now());
            statement.setLong(1, userId);
            statement.setTimestamp(2, now);
            statement.setDouble(3, amount);
            statement.setString(4, "policyholder1@claimflow.local");
            statement.setString(5, type);
            statement.setString(6, description);
            statement.setString(7, status);
            statement.setTimestamp(8, now);
            statement.setString(9, reference);
            statement.setString(10, policyNumber);
            statement.setDate(11, Date.valueOf(incidentDate));
            statement.setBigDecimal(12, BigDecimal.valueOf(deductible));
            statement.setBigDecimal(13, BigDecimal.valueOf(limit));
            statement.setBigDecimal(14, payout(amount, deductible, limit, status));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new IllegalStateException("Could not retrieve seeded claim id");
                }
                claimId = keys.getLong(1);
            }
        }

        LocalDateTime auditTime = LocalDateTime.now();
        addAudit(connection, claimId, null, "SUBMITTED", "policyholder1", "Claim submitted", auditTime);
        if (!"SUBMITTED".equals(status)) {
            addAudit(connection, claimId, "SUBMITTED", "UNDER_REVIEW", "adjuster1", "Review started", auditTime.plusMinutes(1));
            if (!"UNDER_REVIEW".equals(status)) {
                addAudit(connection, claimId, "UNDER_REVIEW", status, "adjuster1",
                        "Sample review decision", auditTime.plusMinutes(2));
            }
        }
    }

    private BigDecimal payout(double amount, double deductible, double limit, String status) {
        if ("APPROVED".equals(status) || "PARTIALLY_APPROVED".equals(status)) {
            BigDecimal maximum = BigDecimal.valueOf(amount).subtract(BigDecimal.valueOf(deductible))
                    .max(BigDecimal.ZERO).min(BigDecimal.valueOf(limit));
            return "PARTIALLY_APPROVED".equals(status)
                    ? maximum.multiply(new BigDecimal("0.65")).setScale(2, RoundingMode.HALF_UP)
                    : maximum;
        }
        return null;
    }

    private void addAudit(Connection connection, long claimId, String fromStatus, String toStatus,
            String actor, String remarks, LocalDateTime timestamp) throws Exception {
        String sql = "INSERT INTO claim_audit_log "
                + "(claim_id, from_status, to_status, actor_username, remarks, created_at) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, claimId);
            statement.setString(2, fromStatus);
            statement.setString(3, toStatus);
            statement.setString(4, actor);
            statement.setString(5, remarks);
            statement.setTimestamp(6, Timestamp.valueOf(timestamp));
            statement.executeUpdate();
        }
    }
}
