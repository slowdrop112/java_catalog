package ro.catalog.model;

// Why an enrollment ended
public enum EndReason {
    GRADUATED,
    TRANSFERRED_OUT, // left for another school
    WITHDRAWN,
    CHANGED_CLASS,
    REPEATING
}
