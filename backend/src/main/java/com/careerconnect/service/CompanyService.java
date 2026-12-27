package com.careerconnect.service;

import com.careerconnect.dto.response.PagedResponse;
import com.careerconnect.entity.Company;
import com.careerconnect.entity.RecruiterProfile;
import com.careerconnect.enums.Role;
import com.careerconnect.exception.ForbiddenException;
import com.careerconnect.exception.ResourceNotFoundException;
import com.careerconnect.repository.CompanyRepository;
import com.careerconnect.repository.RecruiterProfileRepository;
import com.careerconnect.security.UserPrincipal;
import com.careerconnect.util.SlugUtil;
import com.careerconnect.util.StringUtil;
import com.careerconnect.validation.SafeHttpUrl;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;

    public CompanyService(CompanyRepository companyRepository, RecruiterProfileRepository recruiterProfileRepository) {
        this.companyRepository = companyRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
    }

    @Transactional(readOnly = true)
    public PagedResponse<CompanyDto> listCompanies(Boolean verified, String query, Pageable pageable) {
        Page<CompanyDto> page = companyRepository.searchCompanies(verified, query, pageable)
                .map(CompanyDto::from);
        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public CompanyDto getById(UUID id) {
        Company c = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));
        return CompanyDto.from(c);
    }

    @Transactional
    public CompanyDto createCompany(CompanyRequest req) {
        String slug = SlugUtil.toSlug(req.name());
        if (companyRepository.existsBySlug(slug)) {
            slug = SlugUtil.toUniqueSlug(req.name());
        }
        Company c = new Company(req.name().trim(), slug);
        applyFields(c, req);
        return CompanyDto.from(companyRepository.save(c));
    }

    @Transactional
    public CompanyDto updateCompany(UUID id, CompanyRequest req, UserPrincipal actor) {
        Company c = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));

        if (actor.getRole() != Role.ADMIN) {
            RecruiterProfile rp = recruiterProfileRepository.findByUserId(actor.getId())
                    .orElseThrow(() -> new ForbiddenException("Recruiter profile not found"));
            if (!rp.getCompany().getId().equals(id)) {
                throw new ForbiddenException("You can only edit your own company profile");
            }
        }
        applyFields(c, req);
        return CompanyDto.from(companyRepository.save(c));
    }

    @Transactional
    @CacheEvict(value = "analytics", allEntries = true)
    public CompanyDto setVerified(UUID id, boolean verified) {
        Company c = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));
        c.setVerified(verified);
        return CompanyDto.from(companyRepository.save(c));
    }

    private void applyFields(Company c, CompanyRequest req) {
        c.setName(req.name().trim());
        c.setIndustry(StringUtil.blankToNull(req.industry()));
        c.setWebsite(StringUtil.blankToNull(req.website()));
        c.setHeadquarters(StringUtil.blankToNull(req.headquarters()));
        c.setSizeRange(StringUtil.blankToNull(req.sizeRange()));
        c.setDescription(StringUtil.blankToNull(req.description()));
        c.setLogoUrl(StringUtil.blankToNull(req.logoUrl()));
    }

    public record CompanyRequest(
            @NotBlank @Size(max = 180) String name,
            @Size(max = 100) String industry,
            @SafeHttpUrl @Size(max = 255) String website,
            @Size(max = 150) String headquarters,
            @Size(max = 40) String sizeRange,
            @Size(max = 3000) String description,
            @SafeHttpUrl @Size(max = 255) String logoUrl
    ) {}

    public record CompanyDto(
            UUID id, String name, String slug, String industry, String website,
            String headquarters, String sizeRange, String description, String logoUrl,
            boolean verified, Instant createdAt
    ) {
        public static CompanyDto from(Company c) {
            return new CompanyDto(c.getId(), c.getName(), c.getSlug(), c.getIndustry(), c.getWebsite(),
                    c.getHeadquarters(), c.getSizeRange(), c.getDescription(), c.getLogoUrl(),
                    c.isVerified(), c.getCreatedAt());
        }
    }
}
