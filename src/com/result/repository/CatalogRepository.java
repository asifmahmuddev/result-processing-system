package com.result.repository;

import com.result.config.AcademicConfig;
import com.result.model.CatalogCourse;
import com.result.model.CourseCredits;

import java.util.List;
import java.util.Optional;

/**
 * Course codes are not case-sensitive.
 */
public final class CatalogRepository extends JdbcRepository {

    private static final RowMapper<CatalogCourse> CATALOG_COURSE_MAPPER = row -> new CatalogCourse(
        row.getString("code"),
        row.getString("title"),
        new CourseCredits(readDecimal(row, "theory_credit", AcademicConfig.CREDIT_SCALE), readDecimal(row, "lab_credit", AcademicConfig.CREDIT_SCALE))
    );

    public CatalogRepository(Database database) {
        super(database);
    }

    public List<CatalogCourse> findAll() {
        return query("SELECT * FROM catalog_course ORDER BY code", CATALOG_COURSE_MAPPER);
    }

    public Optional<CatalogCourse> findByCode(String code) {
        return queryFirst("SELECT * FROM catalog_course WHERE code = ?", CATALOG_COURSE_MAPPER, code);
    }

    public boolean existsByCode(String code) {
        return exists("SELECT 1 FROM catalog_course WHERE code = ?", code);
    }

    public void insert(CatalogCourse course) {
        executeUpdate(
            "INSERT INTO catalog_course (code, title, theory_credit, lab_credit) VALUES (?, ?, ?, ?)",
            course.getCode(),
            course.getTitle(),
            course.getCredits().getTheory(),
            course.getCredits().getLab()
        );
    }

    public void update(CatalogCourse course) {
        executeUpdate(
            "UPDATE catalog_course SET title = ?, theory_credit = ?, lab_credit = ? WHERE code = ?",
            course.getTitle(),
            course.getCredits().getTheory(),
            course.getCredits().getLab(),
            course.getCode()
        );
    }

    public void delete(String code) {
        executeUpdate("DELETE FROM catalog_course WHERE code = ?", code);
    }
}
