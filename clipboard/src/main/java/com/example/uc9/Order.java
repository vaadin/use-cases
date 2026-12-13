package com.example.uc9;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A row of the UC9 orders grid. */
public record Order(int number, String customer, String product, int quantity,
        BigDecimal total, Status status, LocalDate ordered) {

    /** Where an order is in its life cycle. */
    public enum Status {
        NEW("New"), PAID("Paid"), SHIPPED("Shipped"), CANCELLED("Cancelled");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        /** The text the grid shows for the status. */
        public String label() {
            return label;
        }
    }
}
