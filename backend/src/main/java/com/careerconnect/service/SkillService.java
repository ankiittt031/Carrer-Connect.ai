package com.careerconnect.service;

import com.careerconnect.entity.Skill;
import com.careerconnect.exception.ConflictException;
import com.careerconnect.repository.SkillRepository;
import com.careerconnect.util.SlugUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SkillService {

    private final SkillRepository skillRepository;

    public SkillService(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "skills", key = "'all'")
    public List<SkillDto> getAllSkills() {
        return skillRepository.findAllByOrderByCategoryAscNameAsc().stream()
                .map(SkillDto::from)
                .toList();
    }

    @Transactional
    @CacheEvict(value = "skills", allEntries = true)
    public SkillDto createSkill(CreateSkillRequest request) {
        String slug = SlugUtil.toSlug(request.name());
        if (skillRepository.findBySlug(slug).isPresent()) {
            throw new ConflictException("Skill '" + request.name() + "' already exists");
        }
        Skill skill = skillRepository.save(new Skill(request.name().trim(), slug, request.category().trim().toUpperCase()));
        return SkillDto.from(skill);
    }

    public record SkillDto(Long id, String name, String slug, String category) {
        public static SkillDto from(Skill s) {
            return new SkillDto(s.getId(), s.getName(), s.getSlug(), s.getCategory());
        }
    }

    public record CreateSkillRequest(
            @NotBlank @Size(max = 80) String name,
            @NotBlank @Size(max = 50) String category
    ) {}
}
