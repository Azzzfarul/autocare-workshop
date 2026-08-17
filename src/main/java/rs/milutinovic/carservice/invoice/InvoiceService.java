package rs.milutinovic.carservice.invoice;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.common.exception.DuplicateResourceException;
import rs.milutinovic.carservice.common.exception.InvalidStateException;
import rs.milutinovic.carservice.common.exception.ResourceNotFoundException;
import rs.milutinovic.carservice.workorder.WorkOrder;
import rs.milutinovic.carservice.workorder.WorkOrderItem;
import rs.milutinovic.carservice.workorder.WorkOrderRepository;
import rs.milutinovic.carservice.workorder.WorkOrderStatus;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final WorkOrderRepository workOrderRepository;

    @Transactional
    public Invoice generate(Long workOrderId) {
        WorkOrder workOrder = workOrderRepository.findById(workOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("WorkOrder", workOrderId));

        if (workOrder.getStatus() != WorkOrderStatus.COMPLETED) {
            throw new InvalidStateException(
                    "Cannot invoice work order " + workOrderId + ": status is " + workOrder.getStatus()
                            + ", must be COMPLETED");
        }
        if (invoiceRepository.existsByWorkOrderId(workOrderId)) {
            throw new DuplicateResourceException("Work order " + workOrderId + " already has an invoice");
        }

        BigDecimal total = workOrder.getItems().stream()
                .map(WorkOrderItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Invoice invoice = Invoice.builder()
                .workOrder(workOrder)
                .totalAmount(total)
                .build();
        return invoiceRepository.save(invoice);
    }

    public Invoice getById(Long id) {
        return invoiceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", id));
    }

    public Invoice getByWorkOrder(Long workOrderId) {
        return invoiceRepository.findByWorkOrderId(workOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice for work order", workOrderId));
    }

    @Transactional
    public Invoice markPaid(Long id) {
        Invoice invoice = getById(id);
        if (invoice.isPaid()) {
            throw new InvalidStateException("Invoice " + id + " is already paid");
        }
        invoice.markPaid();
        return invoice;
    }
}
