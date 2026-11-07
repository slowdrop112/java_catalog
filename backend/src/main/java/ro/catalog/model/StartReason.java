package ro.catalog.model;

// Why an enrollment (a student's period in a class) started
public enum StartReason {
    ADMITTED,       // entered 9th grade
    TRANSFERRED_IN, // came from another school
    CHANGED_CLASS,  // moved from another class of this school
    REPEATING       // repeats the year in the next cohort
}
