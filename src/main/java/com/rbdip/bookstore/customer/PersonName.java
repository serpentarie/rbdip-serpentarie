package com.rbdip.bookstore.customer;

import java.util.Objects;

/** ЛР3: customer_full_name разбит на first_name / last_name. */
public record PersonName(String firstName, String lastName) {

    private static final char SEPARATOR = ' ';

    public PersonName {
        Objects.requireNonNull(firstName, "firstName");
        lastName = lastName == null ? "" : lastName;
    }

    public static PersonName parse(String fullName) {
        String normalized = fullName.strip();
        int separator = normalized.indexOf(SEPARATOR);
        if (separator < 0) {
            return new PersonName(normalized, "");
        }
        return new PersonName(normalized.substring(0, separator), normalized.substring(separator + 1).strip());
    }

    public String fullName() {
        return lastName.isEmpty() ? firstName : firstName + SEPARATOR + lastName;
    }
}
