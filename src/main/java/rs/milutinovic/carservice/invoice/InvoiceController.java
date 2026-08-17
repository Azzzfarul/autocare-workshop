package rs.milutinovic.carservice.invoice;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import rs.milutinovic.carservice.invoice.dto.InvoiceResponse;

import java.net.URI;

@RestController
@RequiredArgsConstructor
public class InvoiceController {

    private final InvoiceService invoiceService;

    @PostMapping("/api/work-orders/{workOrderId}/invoice")
    public ResponseEntity<InvoiceResponse> generate(@PathVariable Long workOrderId) {
        Invoice invoice = invoiceService.generate(workOrderId);
        return ResponseEntity.created(URI.create("/api/invoices/" + invoice.getId()))
                .body(InvoiceResponse.from(invoice));
    }

    @GetMapping("/api/invoices/{id}")
    public InvoiceResponse getById(@PathVariable Long id) {
        return InvoiceResponse.from(invoiceService.getById(id));
    }

    @GetMapping("/api/work-orders/{workOrderId}/invoice")
    public InvoiceResponse getByWorkOrder(@PathVariable Long workOrderId) {
        return InvoiceResponse.from(invoiceService.getByWorkOrder(workOrderId));
    }

    @PostMapping("/api/invoices/{id}/pay")
    public InvoiceResponse markPaid(@PathVariable Long id) {
        return InvoiceResponse.from(invoiceService.markPaid(id));
    }
}
