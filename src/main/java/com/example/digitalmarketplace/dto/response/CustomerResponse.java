package com.example.digitalmarketplace.dto.response;

import com.example.digitalmarketplace.entity.Customer;

public record CustomerResponse(Long id, String name, String email) {
    public static CustomerResponse from(Customer customer) {
        return new CustomerResponse(customer.id(), customer.name(), customer.email());
    }
}
