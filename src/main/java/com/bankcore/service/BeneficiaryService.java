package com.bankcore.service;

import com.bankcore.dto.BeneficiaryRequest;
import com.bankcore.dto.BeneficiaryResponse;
import com.bankcore.entity.Account;
import com.bankcore.entity.AccountStatus;
import com.bankcore.entity.Beneficiary;
import com.bankcore.entity.Customer;
import com.bankcore.exception.BadRequestException;
import com.bankcore.exception.ConflictException;
import com.bankcore.exception.ResourceNotFoundException;
import com.bankcore.repository.AccountRepository;
import com.bankcore.repository.BeneficiaryRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BeneficiaryService {

    private final BeneficiaryRepository beneficiaryRepository;
    private final AccountRepository accountRepository;
    private final CustomerService customerService;
    private final AuditService auditService;

    public BeneficiaryService(
            BeneficiaryRepository beneficiaryRepository,
            AccountRepository accountRepository,
            CustomerService customerService,
            AuditService auditService
    ) {
        this.beneficiaryRepository = beneficiaryRepository;
        this.accountRepository = accountRepository;
        this.customerService = customerService;
        this.auditService = auditService;
    }

    @Transactional
    public BeneficiaryResponse addBeneficiary(String email, BeneficiaryRequest request) {
        Customer customer = customerService.getCustomerByEmail(email);
        String accNum = request.accountNumber().trim();

        Account recipientAccount = accountRepository.findByAccountNumber(accNum)
                .orElseThrow(() -> new ResourceNotFoundException("Recipient account not found: " + accNum));

        if (recipientAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Recipient account is not active");
        }
        if (recipientAccount.getCustomer().getId().equals(customer.getId())) {
            throw new BadRequestException("Cannot add your own account as a beneficiary");
        }
        if (beneficiaryRepository.existsByCustomerIdAndAccountNumber(customer.getId(), accNum)) {
            throw new ConflictException("Beneficiary already saved for account: " + accNum);
        }

        Beneficiary b = new Beneficiary();
        b.setCustomer(customer);
        b.setNickname(request.nickname().trim());
        b.setAccountNumber(accNum);
        b.setBankName("BankCore");
        b = beneficiaryRepository.save(b);

        auditService.log(customer.getUser(), "BENEFICIARY_ADDED", "BENEFICIARY",
                b.getId().toString(), "Added beneficiary " + accNum);

        return toResponse(b);
    }

    @Transactional(readOnly = true)
    public List<BeneficiaryResponse> listBeneficiaries(String email) {
        Customer customer = customerService.getCustomerByEmail(email);
        return beneficiaryRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId())
                .stream()
                .map(BeneficiaryService::toResponse)
                .toList();
    }

    @Transactional
    public void deleteBeneficiary(String email, Long beneficiaryId) {
        Customer customer = customerService.getCustomerByEmail(email);
        Beneficiary b = beneficiaryRepository.findByIdAndCustomerId(beneficiaryId, customer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Beneficiary not found: " + beneficiaryId));

        beneficiaryRepository.delete(b);
        auditService.log(customer.getUser(), "BENEFICIARY_REMOVED", "BENEFICIARY",
                beneficiaryId.toString(), "Removed beneficiary " + b.getAccountNumber());
    }

    private static BeneficiaryResponse toResponse(Beneficiary b) {
        return new BeneficiaryResponse(
                b.getId(),
                b.getNickname(),
                b.getAccountNumber(),
                b.getBankName(),
                b.getCreatedAt()
        );
    }
}
