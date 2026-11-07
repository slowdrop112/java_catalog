package ro.catalog.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

// "Class" is a Java keyword, hence SchoolClass. A class is a cohort (startYear-endYear) plus a section ("A");
// its display name ("10A") depends on the school year and is computed, not stored.
@Entity
@Table(name = "classes")
public class SchoolClass {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private String section;
    private String specialization;
    private Integer startYear;
    private Integer endYear;

    @ManyToOne(optional = false)
    @JoinColumn(name = "homeroom_teacher_id")
    private Teacher homeroomTeacher;

    protected SchoolClass() {
        // required by JPA
    }

    public SchoolClass(String section, String specialization, Integer startYear, Integer endYear,
                       Teacher homeroomTeacher) {
        this.section = section;
        this.specialization = specialization;
        this.startYear = startYear;
        this.endYear = endYear;
        this.homeroomTeacher = homeroomTeacher;
    }

    // High school starts in 9th grade: the 2025-2029 cohort is "10A" in school year 2026-2027.
    // Outside its years (e.g. a graduated cohort) the class is named by section and cohort: "A 2021-2025".
    public String nameIn(int schoolYear) {
        return isActiveIn(schoolYear)
                ? (9 + schoolYear - startYear) + section
                : section + " " + startYear + "-" + endYear;
    }

    // whether the class has students in that school year (a cohort studies from startYear until endYear)
    public boolean isActiveIn(int schoolYear) {
        return schoolYear >= startYear && schoolYear < endYear;
    }

    public Integer getId() {
        return id;
    }

    public String getSection() {
        return section;
    }

    public String getSpecialization() {
        return specialization;
    }

    public Integer getStartYear() {
        return startYear;
    }

    public Integer getEndYear() {
        return endYear;
    }

    public Teacher getHomeroomTeacher() {
        return homeroomTeacher;
    }

    public void setHomeroomTeacher(Teacher homeroomTeacher) {
        this.homeroomTeacher = homeroomTeacher;
    }
}
