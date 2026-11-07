package ro.catalog.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "teachers")
@DiscriminatorValue("TEACHER")
@PrimaryKeyJoinColumn(name = "user_id")
public class Teacher extends User {

    private boolean active = true;

    // the subjects this teacher is qualified to teach (many-to-many through teacher_subjects)
    @ManyToMany
    @JoinTable(name = "teacher_subjects",
            joinColumns = @JoinColumn(name = "teacher_id"),
            inverseJoinColumns = @JoinColumn(name = "subject_id"))
    private Set<Subject> subjects = new HashSet<>();

    protected Teacher() {
        // required by JPA
    }

    public Teacher(String firstName, String lastName, String email, LocalDate birthDate, Set<Subject> subjects) {
        super(firstName, lastName, email, birthDate);
        this.subjects = new HashSet<>(subjects);
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Set<Subject> getSubjects() {
        return subjects;
    }
}
