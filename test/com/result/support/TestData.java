package com.result.support;

import com.result.model.CatalogCourse;
import com.result.model.Course;
import com.result.model.CourseCredits;
import com.result.model.MarkComponent;
import com.result.model.MarkItem;
import com.result.model.MarkScheme;
import com.result.model.Marks;
import com.result.model.Semester;
import com.result.model.Term;
import com.result.util.DisplayFormats;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class TestData {

    // A scheme with only a Final out of 100, so the total of complete marks is the Final mark.
    public static final MarkScheme FINAL_ONLY = new MarkScheme(0, 0, 0, 0, 0, 100, 0, 0);
    public static final MarkItem FINAL = MarkItem.of(MarkComponent.FINAL);

    public static final CourseCredits THEORY_ONLY = credits("3.0", "0.0");
    public static final CourseCredits THEORY_AND_LAB = credits("3.0", "1.0");
    public static final CourseCredits LAB_ONLY = credits("0.0", "1.0");

    // The catalog every TestApplication starts with: theory-only, theory-and-lab, and lab-only courses.
    public static final List<CatalogCourse> CATALOG = Collections.unmodifiableList(Arrays.asList(
        new CatalogCourse("ENG101", "Basic English", THEORY_ONLY),
        new CatalogCourse("ENG102", "Composition and Communication Skills", THEORY_ONLY),
        new CatalogCourse("MAT101", "Differential & Integral Calculus", THEORY_ONLY),
        new CatalogCourse("PHY209", "Engineering Physics-II", THEORY_ONLY),
        new CatalogCourse("CSE103", "Structured Programming", credits("3.0", "1.5")),
        new CatalogCourse("CSE207", "Data Structures", THEORY_AND_LAB),
        new CatalogCourse("CSE209", "Electrical Circuits", THEORY_AND_LAB),
        new CatalogCourse("CSE200", "Computer-Aided Engineering Drawing", LAB_ONLY)
    ));

    private TestData() {}

    public static CourseCredits credits(String theory, String lab) {
        return new CourseCredits(new BigDecimal(theory), new BigDecimal(lab));
    }

    /**
     * Returns a theory-only course with this credit, marked only by a Final out of 100.
     */
    public static Course course(long courseId, String code, Term term, int year, String credit) {
        return course(courseId, code, term, year, credits(credit, "0"), FINAL_ONLY);
    }

    public static Course course(long courseId, String code, Term term, int year, CourseCredits credits, MarkScheme scheme) {
        return new Course(courseId, "rhale", code, code + " Title", credits, 1, new Semester(term, year), scheme);
    }

    /**
     * Returns marks that add up to the total in a course marked by FINAL_ONLY.
     */
    public static Marks totalOf(String total) {
        return Marks.NONE.withMark(FINAL, new BigDecimal(total));
    }

    public static LocalDate date(String text) {
        return LocalDate.parse(text, DisplayFormats.DATE_FORMATTER);
    }

    public static Marks withMark(Marks marks, MarkItem item, String mark) {
        return marks.withMark(item, new BigDecimal(mark));
    }
}
