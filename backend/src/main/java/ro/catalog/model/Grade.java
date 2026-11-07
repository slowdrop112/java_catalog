package ro.catalog.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.LocalDateTime;

// One grade, for exactly one student. Grades are never deleted.
@Entity
@Table(name = "grades")
public class Grade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "student_id")
    private Student student;

    @ManyToOne(optional = false)
    @JoinColumn(name = "subject_id")
    private Subject subject;

    @ManyToOne(optional = false)
    @JoinColumn(name = "teacher_id")
    private Teacher teacher;

    private Integer score; // 1-10, whole numbers only

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private GradeType gradeType;

    private Integer semester; // 1 or 2; null for REEXAM grades (they change the annual average)

    private LocalDate givenOn; // when the grade was earned

    @CreationTimestamp // set by Hibernate when the row is first saved
    @Column(updatable = false)
    private LocalDateTime createdAt;

    protected Grade() {
        // required by JPA
    }

    public Grade(Student student, Subject subject, Teacher teacher, Integer score, GradeType gradeType,
                 Integer semester, LocalDate givenOn) {
        this.student = student;
        this.subject = subject;
        this.teacher = teacher;
        this.score = score;
        this.gradeType = gradeType;
        this.semester = semester;
        this.givenOn = givenOn;
    }

    public Integer getId() {
        return id;
    }

    public Student getStudent() {
        return student;
    }

    public Subject getSubject() {
        return subject;
    }

    public Teacher getTeacher() {
        return teacher;
    }

    public Integer getScore() {
        return score;
    }

    public void setScore(Integer score) {
        this.score = score;
    }

    public GradeType getGradeType() {
        return gradeType;
    }

    public Integer getSemester() {
        return semester;
    }

    public LocalDate getGivenOn() {
        return givenOn;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
