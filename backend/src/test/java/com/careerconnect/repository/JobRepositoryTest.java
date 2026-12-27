package com.careerconnect.repository;

import com.careerconnect.entity.Company;
import com.careerconnect.entity.Job;
import com.careerconnect.entity.RecruiterProfile;
import com.careerconnect.entity.User;
import com.careerconnect.enums.JobStatus;
import com.careerconnect.enums.JobType;
import com.careerconnect.enums.Role;
import com.careerconnect.enums.WorkMode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class JobRepositoryTest {

    @Autowired private UserRepository userRepository;
    @Autowired private CompanyRepository companyRepository;
    @Autowired private RecruiterProfileRepository recruiterProfileRepository;
    @Autowired private JobRepository jobRepository;

    @Test
    void expiresOnlyActiveJobsPastDeadline() {
        User u = userRepository.save(new User("rec@test.dev", "hash", "Rec", Role.RECRUITER));
        Company c = companyRepository.save(new Company("TestCo", "testco"));
        RecruiterProfile rp = recruiterProfileRepository.save(new RecruiterProfile(u, c));

        Job past = makeJob(c, rp, "Expired Role", Instant.now().minus(Duration.ofDays(1)));
        Job future = makeJob(c, rp, "Open Role", Instant.now().plus(Duration.ofDays(10)));
        jobRepository.save(past);
        jobRepository.save(future);

        int updated = jobRepository.expirePastDeadlineJobs(JobStatus.ACTIVE, JobStatus.EXPIRED, Instant.now());

        assertThat(updated).isEqualTo(1);
        assertThat(jobRepository.findById(past.getId()).orElseThrow().getStatus()).isEqualTo(JobStatus.EXPIRED);
        assertThat(jobRepository.findById(future.getId()).orElseThrow().getStatus()).isEqualTo(JobStatus.ACTIVE);
    }

    private Job makeJob(Company c, RecruiterProfile rp, String title, Instant deadline) {
        Job j = new Job();
        j.setCompany(c);
        j.setRecruiter(rp);
        j.setTitle(title);
        j.setSlug(title.toLowerCase().replace(' ', '-'));
        j.setDescription("Desc");
        j.setLocation("Remote");
        j.setWorkMode(WorkMode.REMOTE);
        j.setJobType(JobType.FULL_TIME);
        j.setStatus(JobStatus.ACTIVE);
        j.setApplicationDeadline(deadline);
        return j;
    }
}
