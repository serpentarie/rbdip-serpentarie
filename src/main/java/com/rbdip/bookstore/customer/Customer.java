package com.rbdip.bookstore.customer;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;

/** ЛР2: клиент вынесен из orders в отдельную таблицу. */
@Entity
@Table(name = "customers")
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "last_name", nullable = false)
    private String lastName;

    @Column(name = "address")
    private String address;

    @Column(name = "phone")
    private String phone;

    protected Customer() {
        // for JPA
    }

    public Customer(PersonName name, String address, String phone) {
        this.firstName = name.firstName();
        this.lastName = name.lastName();
        this.address = address;
        this.phone = phone;
    }

    public Long getId() {
        return id;
    }

    public PersonName getName() {
        return new PersonName(firstName, lastName);
    }

    public String getFullName() {
        return getName().fullName();
    }

    public boolean hasContacts(String otherAddress, String otherPhone) {
        return Objects.equals(address, otherAddress) && Objects.equals(phone, otherPhone);
    }
}
