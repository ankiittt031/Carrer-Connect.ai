package com.careerconnect.controller;

import com.careerconnect.dto.response.ApiResponse;
import com.careerconnect.dto.response.PagedResponse;
import com.careerconnect.security.SecurityUtils;
import com.careerconnect.service.CompanyService;
import com.careerconnect.service.CompanyService.CompanyDto;
import com.careerconnect.service.CompanyService.CompanyRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/companies")
@Tag(name = "Companies", description = "Company directory and profile management")
public class CompanyController {

    private final CompanyService companyService;

    public CompanyController(CompanyService companyService) {
        this.companyService = companyService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<CompanyDto>>> list(
            @RequestParam(required = false) Boolean verified,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(companyService.listCompanies(
                verified, query, PageRequest.of(page, Math.min(size, 50), Sort.by("name")))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CompanyDto>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(companyService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CompanyDto>> create(@Valid @RequestBody CompanyRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Company created", companyService.createCompany(req)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<ApiResponse<CompanyDto>> update(
            @PathVariable UUID id, @Valid @RequestBody CompanyRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Company updated",
                companyService.updateCompany(id, req, SecurityUtils.getCurrentPrincipal())));
    }
}
