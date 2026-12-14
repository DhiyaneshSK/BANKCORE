package com.bankcore.repository;

import com.bankcore.entity.Customer;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByUserId(Long userId);

    Optional<Customer> findByUserEmailIgnoreCase(String email);

    @Query("""
            SELECT c FROM Customer c
            JOIN FETCH c.user u
            WHERE (:query IS NULL OR :query = ''
                OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :query, '%'))
                OR LOWER(u.email) LIKE LOWER(CONCAT('%', :query, '%'))
                OR c.phone LIKE CONCAT('%', :query, '%'))
            ORDER BY c.createdAt DESC
            """)
    List<Customer> searchCustomers(@Param("query") String query);
}
