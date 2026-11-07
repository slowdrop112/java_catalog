package ro.catalog.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "students")
@DiscriminatorValue("STUDENT")
@PrimaryKeyJoinColumn(name = "user_id") // students.user_id is both the primary key and the link to users.id
public class Student extends User {

    private String fatherInitial;
    private String registrationNumber;

    protected Student() {
        // required by JPA
    }

    public Student(String firstName, String lastName, String email, LocalDate birthDate,
                   String fatherInitial, String registrationNumber) {
        super(firstName, lastName, email, birthDate);
        this.fatherInitial = fatherInitial;
        this.registrationNumber = registrationNumber;
    }

    public String getFatherInitial() {
        return fatherInitial;
    }

    public void setFatherInitial(String fatherInitial) {
        this.fatherInitial = fatherInitial;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }
}
