package com.rbdip.bookstore.customer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import org.junit.jupiter.api.Test;

class PersonNameTest {

    @Test
    void splitsFirstWordAsFirstNameAndRestAsLastName() {
        assertThat(PersonName.parse("Anna Sidorova")).isEqualTo(new PersonName("Anna", "Sidorova"));
        assertThat(PersonName.parse("  Anna   Maria Sidorova ")).isEqualTo(new PersonName("Anna", "Maria Sidorova"));
    }

    @Test
    void singleWordHasEmptyLastName() {
        assertThat(PersonName.parse(" Cher ")).isEqualTo(new PersonName("Cher", ""));
    }

    @Test
    void fullNameJoinsPartsWithSpace() {
        assertThat(new PersonName("Ivan", "Petrov").fullName()).isEqualTo("Ivan Petrov");
        assertThat(new PersonName("Cher", "").fullName()).isEqualTo("Cher");
    }

    @Test
    void parsingNormalizedNameRoundTrips() {
        assertThat(PersonName.parse("Ivan Petrov").fullName()).isEqualTo("Ivan Petrov");
    }

    @Test
    void nullLastNameBecomesEmpty() {
        assertThat(new PersonName("Cher", null).lastName()).isEmpty();
    }

    @Test
    void firstNameIsRequired() {
        assertThatNullPointerException().isThrownBy(() -> new PersonName(null, "Petrov"));
    }
}
