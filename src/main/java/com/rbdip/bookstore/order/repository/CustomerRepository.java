package com.rbdip.bookstore.order.repository;

import com.rbdip.bookstore.order.entities.Customer;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface CustomerRepository extends Repository<Customer, Long> {

    @Modifying
    @Query(value = """
            INSERT INTO customers (first_name, last_name, address, phone)
            VALUES (:firstName, :lastName, :address, :phone)
            ON CONFLICT (first_name, last_name, address, phone) DO NOTHING
            """, nativeQuery = true)
    void insertIfAbsent(String firstName, String lastName, String address, String phone);

    Customer findByFirstNameAndLastNameAndAddressAndPhone(
            String firstName, String lastName, String address, String phone);

    default Customer getOrCreate(String fullName, String address, String phone) {
        int separator = fullName.indexOf(' ');
        boolean hasLastName = separator >= 0 && separator < fullName.length() - 1;
        String firstName = hasLastName ? fullName.substring(0, separator) : fullName;
        String lastName = hasLastName ? fullName.substring(separator + 1) : "";
        insertIfAbsent(firstName, lastName, address, phone);
        return findByFirstNameAndLastNameAndAddressAndPhone(firstName, lastName, address, phone);
    }
}
