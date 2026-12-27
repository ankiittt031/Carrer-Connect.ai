package com.careerconnect.service;

import com.careerconnect.config.AppProperties;
import com.careerconnect.entity.AuditLog;
import com.careerconnect.entity.User;
import com.careerconnect.repository.AuditLogRepository;
import com.careerconnect.util.RequestIpUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;
    private final AppProperties appProperties;

    public AuditService(AuditLogRepository auditLogRepository, ObjectMapper objectMapper, AppProperties appProperties) {
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
        this.appProperties = appProperties;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void record(
            User actor,
            String action,
            String entityType,
            String entityId,
            Map<String, Object> metadata,
            HttpServletRequest request
    ) {
        AuditLog entry = new AuditLog();
        entry.setActor(actor);
        entry.setActorEmail(actor != null ? actor.getEmail() : "system");
        entry.setActorRole(actor != null ? actor.getRole().name() : "SYSTEM");
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        if (metadata != null && !metadata.isEmpty()) {
            try {
                entry.setMetadata(objectMapper.writeValueAsString(metadata));
            } catch (JsonProcessingException ex) {
                log.warn("Could not serialize audit metadata for action {}", action);
            }
        }
        if (request != null) {
            entry.setIpAddress(RequestIpUtil.resolveClientIp(
                    request, appProperties.getSecurity().isTrustForwardedHeaders()));
            String ua = request.getHeader("User-Agent");
            entry.setUserAgent(ua != null && ua.length() > 300 ? ua.substring(0, 300) : ua);
        }
        auditLogRepository.save(entry);
    }
}
