package rs.milutinovic.carservice.account;

/**
 * What an account may do. Spring Security sees these as {@code ROLE_ADMIN} and so on.
 */
public enum Role {
    ADMIN,
    SERVICE_ADVISOR,
    CUSTOMER
}
