package ro.catalog.dto;

import ro.catalog.model.User;

// A short reference to a person inside another response (e.g. a class's homeroom teacher)
public record UserSummary(Integer id, String fullName) {

    public static UserSummary from(User user) {
        return new UserSummary(user.getId(), user.getFullName());
    }
}
