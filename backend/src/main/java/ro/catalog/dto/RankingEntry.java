package ro.catalog.dto;

import ro.catalog.service.AverageCalculator.Status;

import java.math.BigDecimal;

// place is shared on ties (8.50, 8.50 -> both 2nd, next is 4th); null for students without a general average yet
public record RankingEntry(Integer place, UserSummary student, BigDecimal generalAverage, Status status) {
}
