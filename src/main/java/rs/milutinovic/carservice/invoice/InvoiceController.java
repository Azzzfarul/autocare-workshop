package rs.milutinovic.carservice.invoice;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import rs.milutinovic.carservice.invoice.dto.InvoiceResponse;

import java.net.URI;

@RestController
@RequiredArgsConstructor
@Tag(name = "Invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;

    @PostMapping("/api/work-orders/{workOrderId}/invoice")
    @Operation(summary = "Generate an invoice", description = "422 unless the work order is COMPLETED; 409 if it already has an invoice.")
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
    @Operation(summary = "Mark an invoice paid", description = "422 if it's already paid.")
    public InvoiceResponse markPaid(@PathVariable Long id) {
        return InvoiceResponse.from(invoiceService.markPaid(id));
    }
}
