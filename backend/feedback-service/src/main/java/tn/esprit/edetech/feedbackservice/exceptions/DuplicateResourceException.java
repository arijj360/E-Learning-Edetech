package tn.esprit.edetech.feedbackservice.exceptions;

/**
 * Exception levée lorsqu'un feedback existe déjà pour un même enregistrement.
 */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
