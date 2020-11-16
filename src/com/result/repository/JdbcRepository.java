package com.result.repository;

import com.result.config.AcademicConfig;
import com.result.exception.DataAccessException;
import com.result.util.DisplayFormats;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Every query uses a prepared statement, so values are never written into SQL text.
 */
abstract class JdbcRepository {

    private static final String FAILURE_MESSAGE = "The database could not be read or updated: ";
    private static final String FIRST_ROW_ONLY = " LIMIT 1";

    private final Database database;

    protected JdbcRepository(Database database) {
        this.database = Objects.requireNonNull(database, "database");
    }

    protected <T> List<T> query(String sql, RowMapper<T> mapper, Object... parameters) {
        try (PreparedStatement statement = prepare(sql, parameters); ResultSet rows = statement.executeQuery()) {
            List<T> results = new ArrayList<>();
            while (rows.next()) {
                results.add(mapper.map(rows));
            }

            return results;
        } catch (SQLException e) {
            throw toDataAccessException(e);
        }
    }

    protected <T> Optional<T> queryFirst(String sql, RowMapper<T> mapper, Object... parameters) {
        return query(sql + FIRST_ROW_ONLY, mapper, parameters).stream().findFirst();
    }

    protected boolean exists(String sql, Object... parameters) {
        return queryFirst(sql, row -> Boolean.TRUE, parameters).isPresent();
    }

    protected void executeUpdate(String sql, Object... parameters) {
        try (PreparedStatement statement = prepare(sql, parameters)) {
            statement.executeUpdate();
        } catch (SQLException e) {
            throw toDataAccessException(e);
        }
    }

    protected long insertReturningKey(String sql, Object... parameters) {
        try (PreparedStatement statement = connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, parameters);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }

            throw new SQLException("The database generated no key.");
        } catch (SQLException e) {
            throw toDataAccessException(e);
        }
    }

    /**
     * Reads a nullable decimal column with a fixed number of decimal places.
     */
    protected static BigDecimal readDecimal(ResultSet row, String column, int scale) throws SQLException {
        double value = row.getDouble(column);
        return row.wasNull() ? null : BigDecimal.valueOf(value).setScale(scale, AcademicConfig.ROUNDING_MODE);
    }

    /**
     * Reads a nullable date column stored as dd-MM-yyyy text.
     */
    protected static LocalDate readDate(ResultSet row, String column) throws SQLException {
        String text = row.getString(column);
        return text == null ? null : LocalDate.parse(text, DisplayFormats.DATE_FORMATTER);
    }

    private Connection connection() {
        return database.getConnection();
    }

    private PreparedStatement prepare(String sql, Object... parameters) throws SQLException {
        PreparedStatement statement = connection().prepareStatement(sql);
        try {
            bind(statement, parameters);
            return statement;
        } catch (SQLException e) {
            statement.close();
            throw e;
        }
    }

    /**
     * Binds decimals as numbers, dates as dd-MM-yyyy text, and enum constants by name; every other value is bound as it is.
     */
    private static void bind(PreparedStatement statement, Object... parameters) throws SQLException {
        for (int index = 0; index < parameters.length; index++) {
            Object value = parameters[index];
            int position = index + 1;
            if (value instanceof BigDecimal) {
                statement.setDouble(position, ((BigDecimal) value).doubleValue());
            } else if (value instanceof LocalDate) {
                statement.setString(position, DisplayFormats.formatDate((LocalDate) value));
            } else if (value instanceof Enum) {
                statement.setString(position, ((Enum<?>) value).name());
            } else {
                statement.setObject(position, value);
            }
        }
    }

    private static DataAccessException toDataAccessException(SQLException e) {
        return new DataAccessException(FAILURE_MESSAGE + e.getMessage(), e);
    }
}
