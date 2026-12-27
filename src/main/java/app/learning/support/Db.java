package app.learning.support;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/**
 * Small helpers for moving values in and out of nullable database columns.
 * Each one passes a SQL NULL through as a Java null, because the columns allow it.
 */
public final class Db {

    private Db() {}

    public static OffsetDateTime ts(Instant instant) {
        if (instant == null) {
            return null;
        }

        return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    public static Instant instant(ResultSet resultSet, String column) throws SQLException {
        OffsetDateTime value = resultSet.getObject(column, OffsetDateTime.class);
        if (value == null) {
            return null;
        }

        return value.toInstant();
    }

    public static Integer nullableInt(ResultSet resultSet, String column) throws SQLException {
        int value = resultSet.getInt(column);
        if (resultSet.wasNull()) {
            return null;
        }

        return value;
    }

    public static Double nullableDouble(ResultSet resultSet, String column) throws SQLException {
        double value = resultSet.getDouble(column);
        if (resultSet.wasNull()) {
            return null;
        }

        return value;
    }
}
