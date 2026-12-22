package rs.milutinovic.carservice.vehicle;

import java.time.LocalDate;

public enum ExpiryStatus {
    NOT_RECORDED,
    EXPIRED,
    DUE_SOON,
    OK;

    public static final int DUE_SOON_DAYS = 30;

    /** A document is still valid on its expiry date. */
    public static ExpiryStatus of(LocalDate expiry, LocalDate today) {
        if (expiry == null) {
            return NOT_RECORDED;
        }
        if (expiry.isBefore(today)) {
            return EXPIRED;
        }
        return expiry.isAfter(today.plusDays(DUE_SOON_DAYS)) ? OK : DUE_SOON;
    }

    public boolean needsAttention() {
        return this == EXPIRED || this == DUE_SOON;
    }
}
