package com.bankcore.repository;

import com.bankcore.entity.Beneficiary;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {
    List<Beneficiary> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    Optional<Beneficiary> findByIdAndCustomerId(Long id, Long customerId);
    boolean existsByCustomerIdAndAccountNumber(Long customerId, String accountNumber);
}
