package ro.catalog.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;

// A period during which a student belongs to a class. endDate == null means it is the student's current class.
@Entity
@Table(name = "enrollments")
public class Enrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // explicit join column names: the default would be "student_user_id" (field name + target's PK column)
    @ManyToOne(optional = false)
    @JoinColumn(name = "student_id")
    private Student student;

    @ManyToOne(optional = false)
    @JoinColumn(name = "class_id")
    private SchoolClass schoolClass;

    private LocalDate startDate;

    // stored as text; without @JdbcTypeCode Hibernate would expect a MySQL ENUM column
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private StartReason startReason;

    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private EndReason endReason;

    protected Enrollment() {
        // required by JPA
    }

    public Enrollment(Student student, SchoolClass schoolClass, LocalDate startDate, StartReason startReason) {
        this.student = student;
        this.schoolClass = schoolClass;
        this.startDate = startDate;
        this.startReason = startReason;
    }

    public void close(LocalDate endDate, EndReason endReason) {
        this.endDate = endDate;
        this.endReason = endReason;
    }

    public boolean isOpen() {
        return endDate == null;
    }

    public Integer getId() {
        return id;
    }

    public Student getStudent() {
        return student;
    }

    public SchoolClass getSchoolClass() {
        return schoolClass;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public StartReason getStartReason() {
        return startReason;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public EndReason getEndReason() {
        return endReason;
    }
}
