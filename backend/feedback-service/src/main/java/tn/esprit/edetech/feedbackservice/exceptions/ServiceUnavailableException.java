package tn.esprit.edetech.feedbackservice.exceptions;

/**
 * Exception levée lorsqu'un microservice distant est indisponible (HTTP 503).
 */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String message) {
        super(message);
    }
}
