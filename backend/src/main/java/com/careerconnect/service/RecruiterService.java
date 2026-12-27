package com.careerconnect.service;

import com.careerconnect.dto.response.PagedResponse;
import com.careerconnect.entity.RecruiterProfile;
import com.careerconnect.entity.StudentProfile;
import com.careerconnect.entity.StudentSkill;
import com.careerconnect.enums.PlacementStatus;
import com.careerconnect.enums.VerificationStatus;
import com.careerconnect.exception.ForbiddenException;
import com.careerconnect.exception.ResourceNotFoundException;
import com.careerconnect.repository.RecruiterProfileRepository;
import com.careerconnect.repository.StudentProfileRepository;
import com.careerconnect.repository.StudentSkillRepository;
import com.careerconnect.service.CompanyService.CompanyDto;
import com.careerconnect.util.StringUtil;
import com.careerconnect.validation.SafeHttpUrl;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class RecruiterService {

    private final RecruiterProfileRepository recruiterProfileRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final StudentSkillRepository studentSkillRepository;

    public RecruiterService(
            RecruiterProfileRepository recruiterProfileRepository,
            StudentProfileRepository studentProfileRepository,
            StudentSkillRepository studentSkillRepository
    ) {
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.studentSkillRepository = studentSkillRepository;
    }

    @Transactional(readOnly = true)
    public RecruiterProfileDto getMyProfile(UUID userId) {
        return RecruiterProfileDto.from(getByUserId(userId));
    }

    @Transactional
    public RecruiterProfileDto updateMyProfile(UUID userId, UpdateRecruiterRequest req) {
        RecruiterProfile rp = getByUserId(userId);
        rp.setDesignation(StringUtil.blankToNull(req.designation()));
        rp.setDepartment(StringUtil.blankToNull(req.department()));
        rp.setPhone(StringUtil.blankToNull(req.phone()));
        rp.setLinkedinUrl(StringUtil.blankToNull(req.linkedinUrl()));
        return RecruiterProfileDto.from(recruiterProfileRepository.save(rp));
    }

    @Transactional(readOnly = true)
    public PagedResponse<CandidateCardDto> searchCandidates(
            UUID recruiterUserId,
            String query,
            BigDecimal minCgpa,
            String degree,
            Integer graduationYear,
            Long skillId,
            PlacementStatus placementStatus,
            Pageable pageable
    ) {
        RecruiterProfile rp = getByUserId(recruiterUserId);
        if (rp.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new ForbiddenException("Your recruiter account must be verified by an admin to search candidates");
        }

        Specification<StudentProfile> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("user").get("fullName")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("headline"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("branch"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("university"), "")), pattern)
                ));
            }
            if (minCgpa != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("cgpa"), minCgpa));
            }
            if (degree != null && !degree.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("degree")), degree.trim().toLowerCase()));
            }
            if (graduationYear != null) {
                predicates.add(cb.equal(root.get("graduationYear"), graduationYear));
            }
            if (placementStatus != null) {
                predicates.add(cb.equal(root.get("placementStatus"), placementStatus));
            }
            if (skillId != null) {
                Subquery<UUID> sq = cq.subquery(UUID.class);
                Root<StudentSkill> ssRoot = sq.from(StudentSkill.class);
                sq.select(ssRoot.get("student").get("id"))
                        .where(cb.equal(ssRoot.get("skill").get("id"), skillId));
                predicates.add(root.get("id").in(sq));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<StudentProfile> rawPage = studentProfileRepository.findAll(spec, pageable);
        List<UUID> studentIds = rawPage.getContent().stream().map(StudentProfile::getId).toList();

        // Batch-load skills for all students on the page in a single query (eliminates N+1)
        Map<UUID, List<String>> skillsByStudent = new HashMap<>();
        if (!studentIds.isEmpty()) {
            for (StudentSkill ss : studentSkillRepository.findByStudentIdIn(studentIds)) {
                skillsByStudent.computeIfAbsent(ss.getStudent().getId(), k -> new ArrayList<>())
                        .add(ss.getSkill().getName());
            }
        }

        Page<CandidateCardDto> page = rawPage.map(sp -> new CandidateCardDto(
                sp.getId(), sp.getUser().getFullName(), sp.getUser().getEmail(),
                sp.getHeadline(), sp.getUniversity(), sp.getDegree(), sp.getBranch(),
                sp.getGraduationYear(), sp.getCgpa(), sp.getYearsOfExperience(),
                sp.getLocation(), sp.getPlacementStatus(),
                skillsByStudent.getOrDefault(sp.getId(), Collections.emptyList())
        ));
        return PagedResponse.from(page);
    }

    public RecruiterProfile getByUserId(UUID userId) {
        return recruiterProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter profile not found"));
    }

    public record UpdateRecruiterRequest(
            @Size(max = 120) String designation,
            @Size(max = 100) String department,
            @Size(max = 30) String phone,
            @SafeHttpUrl @Size(max = 255) String linkedinUrl
    ) {}

    public record RecruiterProfileDto(
            UUID id, UUID userId, String fullName, String email,
            String designation, String department, String phone, String linkedinUrl,
            VerificationStatus verificationStatus, Instant verifiedAt, String rejectionReason,
            CompanyDto company
    ) {
        public static RecruiterProfileDto from(RecruiterProfile r) {
            return new RecruiterProfileDto(
                    r.getId(), r.getUser().getId(), r.getUser().getFullName(), r.getUser().getEmail(),
                    r.getDesignation(), r.getDepartment(), r.getPhone(), r.getLinkedinUrl(),
                    r.getVerificationStatus(), r.getVerifiedAt(), r.getRejectionReason(),
                    CompanyDto.from(r.getCompany())
            );
        }
    }

    public record CandidateCardDto(
            UUID studentId, String fullName, String email, String headline,
            String university, String degree, String branch, Integer graduationYear,
            BigDecimal cgpa, BigDecimal yearsOfExperience, String location,
            PlacementStatus placementStatus, List<String> skills
    ) {}
}
