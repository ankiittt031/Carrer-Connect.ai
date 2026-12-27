package com.careerconnect.service;

import com.careerconnect.entity.Resume;
import com.careerconnect.entity.StudentProfile;
import com.careerconnect.exception.BadRequestException;
import com.careerconnect.exception.ForbiddenException;
import com.careerconnect.exception.ResourceNotFoundException;
import com.careerconnect.repository.ApplicationRepository;
import com.careerconnect.repository.RecruiterProfileRepository;
import com.careerconnect.repository.ResumeRepository;
import com.careerconnect.repository.StudentProfileRepository;
import com.careerconnect.security.UserPrincipal;
import com.careerconnect.service.StudentProfileService.ResumeSummaryDto;
import com.careerconnect.service.storage.FileStorageService;
import com.careerconnect.service.storage.FileStorageService.StoredFile;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Service
public class ResumeService {

    private static final int MAX_RESUMES_PER_STUDENT = 5;

    private final ResumeRepository resumeRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final ApplicationRepository applicationRepository;
    private final FileStorageService fileStorageService;

    public ResumeService(
            ResumeRepository resumeRepository,
            StudentProfileRepository studentProfileRepository,
            RecruiterProfileRepository recruiterProfileRepository,
            ApplicationRepository applicationRepository,
            FileStorageService fileStorageService
    ) {
        this.resumeRepository = resumeRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.applicationRepository = applicationRepository;
        this.fileStorageService = fileStorageService;
    }

    @Transactional
    public ResumeSummaryDto upload(UUID userId, MultipartFile file, boolean makePrimary) {
        StudentProfile student = studentProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));

        long currentCount = resumeRepository.countByStudentId(student.getId());
        if (currentCount >= MAX_RESUMES_PER_STUDENT) {
            throw new BadRequestException("You can store at most " + MAX_RESUMES_PER_STUDENT + " resumes. Delete an older one first.");
        }

        StoredFile stored = fileStorageService.storeResume(file);

        boolean shouldBePrimary = makePrimary || currentCount == 0;
        if (shouldBePrimary) {
            clearPrimary(student.getId());
        }

        Resume resume = new Resume();
        resume.setStudent(student);
        resume.setOriginalFilename(stored.originalFilename());
        resume.setStoredFilename(stored.storedFilename());
        resume.setContentType(stored.contentType());
        resume.setFileSizeBytes(stored.fileSizeBytes());
        resume.setPrimary(shouldBePrimary);

        return ResumeSummaryDto.from(resumeRepository.save(resume));
    }

    @Transactional(readOnly = true)
    public List<ResumeSummaryDto> listMyResumes(UUID userId) {
        StudentProfile student = studentProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        return resumeRepository.findByStudentIdOrderByUploadedAtDesc(student.getId())
                .stream().map(ResumeSummaryDto::from).toList();
    }

    @Transactional
    public ResumeSummaryDto setPrimary(UUID userId, UUID resumeId) {
        StudentProfile student = studentProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        Resume resume = resumeRepository.findByIdAndStudentId(resumeId, student.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));

        clearPrimary(student.getId());
        resume.setPrimary(true);
        return ResumeSummaryDto.from(resumeRepository.save(resume));
    }

    @Transactional
    public void delete(UUID userId, UUID resumeId) {
        StudentProfile student = studentProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        Resume resume = resumeRepository.findByIdAndStudentId(resumeId, student.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));

        String storedFilename = resume.getStoredFilename();
        boolean wasPrimary = resume.isPrimary();
        resumeRepository.delete(resume);
        fileStorageService.deleteQuietly(storedFilename);

        if (wasPrimary) {
            resumeRepository.findByStudentIdOrderByUploadedAtDesc(student.getId())
                    .stream().findFirst().ifPresent(next -> {
                        next.setPrimary(true);
                        resumeRepository.save(next);
                    });
        }
    }

    @Transactional(readOnly = true)
    public ResumeDownload download(UUID resumeId, UserPrincipal viewer) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));

        boolean isOwner = resume.getStudent().getUser().getId().equals(viewer.getId());
        boolean isAdmin = viewer.getRole().name().equals("ADMIN");
        boolean isAuthorizedRecruiter = false;
        if (viewer.getRole().name().equals("RECRUITER")) {
            isAuthorizedRecruiter = recruiterProfileRepository.findByUserId(viewer.getId())
                    .map(rp -> applicationRepository.isResumeAccessibleByRecruiter(resumeId, rp.getId())
                            || applicationRepository.hasStudentAppliedToRecruiter(resume.getStudent().getId(), rp.getId()))
                    .orElse(false);
        }

        if (!isOwner && !isAdmin && !isAuthorizedRecruiter) {
            throw new ForbiddenException("You do not have permission to download this resume");
        }

        Resource resource = fileStorageService.loadAsResource(resume.getStoredFilename());
        return new ResumeDownload(resource, resume.getOriginalFilename(), resume.getContentType());
    }

    private void clearPrimary(UUID studentId) {
        resumeRepository.findByStudentIdAndPrimaryTrue(studentId).ifPresent(r -> {
            r.setPrimary(false);
            resumeRepository.save(r);
        });
    }

    public record ResumeDownload(Resource resource, String filename, String contentType) {}
}
