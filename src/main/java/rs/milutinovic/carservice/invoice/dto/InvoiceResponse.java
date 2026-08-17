package rs.milutinovic.carservice.invoice.dto;

import rs.milutinovic.carservice.invoice.Invoice;

import java.math.BigDecimal;
import java.time.Instant;

public record InvoiceResponse(
        Long id,
        Long workOrderId,
        Instant issuedAt,
        BigDecimal totalAmount,
        boolean paid,
        Instant paidAt
) {
    public static InvoiceResponse from(Invoice invoice) {
        return new InvoiceResponse(
                invoice.getId(),
                invoice.getWorkOrder().getId(),
                invoice.getIssuedAt(),
                invoice.getTotalAmount(),
                invoice.isPaid(),
                invoice.getPaidAt()
        );
    }
}
