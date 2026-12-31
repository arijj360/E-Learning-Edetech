package com.edetech.recordservice.security;

import com.edetech.recordservice.exception.InvalidRecordingException;
import com.edetech.recordservice.repository.RecordingRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Contrôle du propriétaire : un apprenant n'accède qu'à ses enregistrements,
 * un formateur peut tous les consulter.
 */
@Component("recordingAccess")
public class RecordingAccess {

    /** Claim numérique ajouté au JWT par Keycloak (attribut utilisateur du même nom). */
    public static final String USER_ID_CLAIM = "user_id";

    private final RecordingRepository recordingRepository;

    public RecordingAccess(RecordingRepository recordingRepository) {
        this.recordingRepository = recordingRepository;
    }

    public boolean canReadForAnalysis(Authentication authentication, Long recordingId) {
        if (authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_SERVICE".equals(a.getAuthority()))) {
            return authentication.getPrincipal() instanceof Jwt jwt
                    && "analysis-service".equals(jwt.getClaimAsString("azp"));
        }
        return canRead(authentication, recordingId);
    }

    public boolean canRead(Authentication authentication, Long recordingId) {
        return isFormateur(authentication) || isOwner(authentication, recordingId);
    }

    /** Vrai aussi si l'enregistrement n'existe pas : le service répond alors 404. */
    public boolean isOwner(Authentication authentication, Long recordingId) {
        Long userId = currentUserId(authentication);
        return recordingRepository.findOwnerId(recordingId).map(userId::equals).orElse(true);
    }

    /** Utilisateur dont on liste les enregistrements : soi-même, ou n'importe lequel pour un formateur. */
    public Long listedUserId(Authentication authentication, Long requestedUserId) {
        if (isFormateur(authentication)) {
            if (requestedUserId == null) {
                throw new InvalidRecordingException("userId est obligatoire pour un formateur");
            }
            return requestedUserId;
        }
        Long userId = currentUserId(authentication);
        if (requestedUserId != null && !requestedUserId.equals(userId)) {
            throw new AccessDeniedException("Vous ne pouvez lister que vos enregistrements");
        }
        return userId;
    }

    public Long currentUserId(Authentication authentication) {
        if (authentication.getPrincipal() instanceof Jwt jwt
                && jwt.getClaim(USER_ID_CLAIM) instanceof Number userId) {
            return userId.longValue();
        }
        throw new AccessDeniedException("Le token ne contient pas de claim " + USER_ID_CLAIM);
    }

    private boolean isFormateur(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_FORMATEUR".equals(authority.getAuthority()));
    }
}
