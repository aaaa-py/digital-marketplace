package com.example.digitalmarketplace.repository;

import com.example.digitalmarketplace.entity.Customer;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class CustomerRepository {
    private final Map<Long, Customer> customers = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public Customer save(Customer customer) {
        Customer saved = new Customer(sequence.incrementAndGet(), customer.name(), customer.email());
        customers.put(saved.id(), saved);
        return saved;
    }

    public Optional<Customer> findById(Long id) {
        return Optional.ofNullable(customers.get(id));
    }

    public boolean existsByEmail(String email) {
        return customers.values().stream().anyMatch(customer -> customer.email().equals(email));
    }
}
