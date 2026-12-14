package rs.milutinovic.carservice.common.exception;

/**
 * Raised when an operation is attempted that violates a domain state
 * invariant (e.g. an illegal work order status transition).
 */
public class InvalidStateException extends RuntimeException {

    public InvalidStateException(String message) {
        super(message);
    }
}
