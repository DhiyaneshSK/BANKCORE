package com.bankcore.controller;

import com.bankcore.dto.BeneficiaryRequest;
import com.bankcore.dto.BeneficiaryResponse;
import com.bankcore.service.BeneficiaryService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/beneficiaries")
public class BeneficiaryController {

    private final BeneficiaryService beneficiaryService;

    public BeneficiaryController(BeneficiaryService beneficiaryService) {
        this.beneficiaryService = beneficiaryService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BeneficiaryResponse addBeneficiary(
            Authentication auth,
            @Valid @RequestBody BeneficiaryRequest request
    ) {
        return beneficiaryService.addBeneficiary(auth.getName(), request);
    }

    @GetMapping
    public List<BeneficiaryResponse> listBeneficiaries(Authentication auth) {
        return beneficiaryService.listBeneficiaries(auth.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBeneficiary(Authentication auth, @PathVariable Long id) {
        beneficiaryService.deleteBeneficiary(auth.getName(), id);
    }
}
