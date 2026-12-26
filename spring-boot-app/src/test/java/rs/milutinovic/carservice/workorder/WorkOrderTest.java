package rs.milutinovic.carservice.workorder;
import org.junit.jupiter.api.Test;
import rs.milutinovic.carservice.common.exception.InvalidStateException;
import rs.milutinovic.carservice.mechanic.*;
import rs.milutinovic.carservice.servicecatalog.ServiceType;
import java.math.BigDecimal;
import java.time.Instant;
import static org.assertj.core.api.Assertions.*;
class WorkOrderTest {
    @Test void oldStatusEndpointCannotSkipApprovalOrQuality() {
        var order=WorkOrder.builder().id(1L).build();
        assertThatThrownBy(()->order.transitionTo(WorkOrderStatus.IN_PROGRESS)).isInstanceOf(InvalidStateException.class);
        var mechanic=Mechanic.builder().id(2L).active(true).specialization(Specialization.GENERAL).build();order.assign(mechanic);
        var item=WorkOrderItem.of(ServiceType.builder().id(1L).basePrice(new BigDecimal("40")).build(),2);order.addItem(item);
        var w=order.getWorkflow();w.quote("Brake service",new BigDecimal("80"),"GENERAL");order.applyWorkflow(w);
        assertThatThrownBy(()->order.transitionTo(WorkOrderStatus.IN_PROGRESS)).isInstanceOf(InvalidStateException.class);
        w.decide(1,1,true);order.applyWorkflow(w);order.transitionTo(WorkOrderStatus.IN_PROGRESS);
        assertThat(order.getStartedAt()).isNotNull();
        assertThatThrownBy(()->order.transitionTo(WorkOrderStatus.COMPLETED)).isInstanceOf(InvalidStateException.class);
        w=order.getWorkflow();w.clockIn(2,Instant.now());w.clockOut(2,Instant.now());order.applyWorkflow(w);order.transitionTo(WorkOrderStatus.QUALITY_CHECK);
        w=order.getWorkflow();w.inspect(3,true,true,"Road test passed");order.applyWorkflow(w);
        assertThat(order.getCompletedAt()).isNotNull();assertThat(order.getWorkflow().getEvents()).isNotEmpty();
        assertThatThrownBy(()->order.addItem(item)).isInstanceOf(InvalidStateException.class);
    }
    @Test void itemsSnapshotPricesAndFreezeAtQuotation() {
        var order=new WorkOrder();var service=ServiceType.builder().basePrice(new BigDecimal("45.00")).build();var item=WorkOrderItem.of(service,2);order.addItem(item);
        assertThat(item.getLineTotal()).isEqualByComparingTo("90");assertThat(item.getWorkOrder()).isSameAs(order);
        var w=order.getWorkflow();w.quote("Service",new BigDecimal("90"),"GENERAL");order.applyWorkflow(w);
        assertThatThrownBy(()->order.removeItem(item)).isInstanceOf(InvalidStateException.class);
    }
}
