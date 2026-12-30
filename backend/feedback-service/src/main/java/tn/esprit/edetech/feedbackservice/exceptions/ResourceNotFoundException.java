package tn.esprit.edetech.feedbackservice.exceptions;

/**
 * Exception levée lorsqu'une ressource (Feedback, Correction, Exercise) est introuvable.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
