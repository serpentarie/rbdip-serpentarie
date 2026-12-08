package com.rbdip.bookstore.customer;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional
    public Customer findOrCreate(String fullName, String address, String phone) {
        PersonName name = PersonName.parse(fullName);
        return customerRepository.findByFirstNameAndLastName(name.firstName(), name.lastName()).stream()
                .filter(customer -> customer.hasContacts(address, phone))
                .findFirst()
                .orElseGet(() -> customerRepository.save(new Customer(name, address, phone)));
    }
}
