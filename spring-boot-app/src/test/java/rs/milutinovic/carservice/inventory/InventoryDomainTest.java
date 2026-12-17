package rs.milutinovic.carservice.inventory;

import org.junit.jupiter.api.Test;
import rs.milutinovic.carservice.common.exception.InvalidStateException;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Unit tests for the Module 4 business rules that live on the entities (no Spring, no database). */
class InventoryDomainTest {

    private static Part part(long id, int onHand, int reorderLevel, int reorderQty) {
        return Part.builder().id(id).partNumber("P-" + id).name("Part " + id).category(PartCategory.BRAKE)
                .unitCost(new BigDecimal("10.00")).sellingPrice(new BigDecimal("20.00"))
                .quantityOnHand(onHand).reorderLevel(reorderLevel).reorderQuantity(reorderQty).build();
    }

    private static PurchaseOrder draftPo() {
        Supplier supplier = Supplier.builder().id(1L).name("Supplier").leadTimeDays(3).build();
        return PurchaseOrder.builder().poNumber("PO-TEST-0001").supplier(supplier).build();
    }

    // ----- Part: stock and compatibility -----

    @Test
    void deductStock_refusesToGoBelowZero() {
        Part p = part(1, 3, 2, 10);
        assertThatThrownBy(() -> p.deductStock(4))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("Not enough stock");
        assertThat(p.getQuantityOnHand()).isEqualTo(3);
    }

    @Test
    void lowStock_isAtOrBelowReorderLevel() {
        Part p = part(1, 5, 4, 10);
        assertThat(p.isLowStock()).isFalse();
        p.deductStock(1);
        assertThat(p.isLowStock()).isTrue();
    }

    @Test
    void fits_matchesMakeModelAndYearRange_caseInsensitive() {
        Part p = part(1, 5, 2, 10);
        p.addCompatibility(PartCompatibility.builder().make("Perodua").model("Myvi").yearFrom(2018).yearTo(2024).build());

        assertThat(p.fits("perodua", "MYVI", 2020)).isTrue();
        assertThat(p.fits("Perodua", "Myvi", 2017)).isFalse();
        assertThat(p.fits("Perodua", "Axia", 2020)).isFalse();
    }

    @Test
    void universalPart_fitsEveryVehicle() {
        Part p = part(1, 5, 2, 10);
        p.setUniversal(true);
        assertThat(p.fits("Honda", "City", 2015)).isTrue();
    }

    // ----- Low-stock suggestion -----

    @Test
    void suggestedQuantity_isReorderQuantity_whenNothingOnOrder() {
        assertThat(StockService.suggestedOrderQuantity(part(1, 2, 5, 20), 0)).isEqualTo(20);
    }

    @Test
    void suggestedQuantity_isZero_whenOpenOrdersAlreadyCoverIt() {
        assertThat(StockService.suggestedOrderQuantity(part(1, 2, 5, 20), 20)).isZero();
    }

    @Test
    void suggestedQuantity_coversTheGap_whenReorderQuantityIsTooSmall() {
        // 0 on hand, level 10, reorder qty 4: ordering 4 would still be low, so suggest 11
        assertThat(StockService.suggestedOrderQuantity(part(1, 0, 10, 4), 0)).isEqualTo(11);
    }

    // ----- Purchase order life cycle -----

    @Test
    void submit_needsAtLeastOneLine() {
        PurchaseOrder po = draftPo();
        assertThatThrownBy(() -> po.submit(LocalDate.now())).isInstanceOf(InvalidStateException.class);
    }

    @Test
    void submit_setsExpectedDateFromSupplierLeadTime() {
        PurchaseOrder po = draftPo();
        po.addLine(part(1, 0, 2, 10), 5, new BigDecimal("10.00"));
        po.submit(LocalDate.of(2026, 12, 1));
        assertThat(po.getStatus()).isEqualTo(PurchaseOrderStatus.ORDERED);
        assertThat(po.getExpectedDate()).isEqualTo(LocalDate.of(2026, 12, 4));
    }

    @Test
    void addLine_samePartTwice_topsUpTheSameLine() {
        PurchaseOrder po = draftPo();
        Part p = part(1, 0, 2, 10);
        po.addLine(p, 5, new BigDecimal("10.00"));
        po.addLine(p, 3, new BigDecimal("10.00"));
        assertThat(po.getLines()).hasSize(1);
        assertThat(po.getLines().get(0).getQuantityOrdered()).isEqualTo(8);
    }

    @Test
    void linesAreLockedAfterSubmit() {
        PurchaseOrder po = draftPo();
        po.addLine(part(1, 0, 2, 10), 5, new BigDecimal("10.00"));
        po.submit(LocalDate.now());
        assertThatThrownBy(() -> po.addLine(part(2, 0, 2, 10), 1, BigDecimal.ONE))
                .isInstanceOf(InvalidStateException.class);
    }

    @Test
    void receive_partialThenRest_movesStatusToReceived() {
        PurchaseOrder po = draftPo();
        PurchaseOrderLine line = po.addLine(part(1, 0, 2, 10), 10, new BigDecimal("10.00"));
        po.submit(LocalDate.now());

        po.receive(line, 4);
        assertThat(po.getStatus()).isEqualTo(PurchaseOrderStatus.PARTIALLY_RECEIVED);
        assertThat(line.outstanding()).isEqualTo(6);

        po.receive(line, 6);
        assertThat(po.getStatus()).isEqualTo(PurchaseOrderStatus.RECEIVED);
        assertThat(po.getReceivedAt()).isNotNull();
    }

    @Test
    void receive_moreThanOutstanding_isRefused() {
        PurchaseOrder po = draftPo();
        PurchaseOrderLine line = po.addLine(part(1, 0, 2, 10), 5, new BigDecimal("10.00"));
        po.submit(LocalDate.now());
        assertThatThrownBy(() -> po.receive(line, 6))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("only 5 still outstanding");
    }

    @Test
    void receive_onDraft_isRefused() {
        PurchaseOrder po = draftPo();
        PurchaseOrderLine line = po.addLine(part(1, 0, 2, 10), 5, new BigDecimal("10.00"));
        assertThatThrownBy(() -> po.receive(line, 1)).isInstanceOf(InvalidStateException.class);
    }

    @Test
    void cancel_notAllowedOnceGoodsArrived() {
        PurchaseOrder po = draftPo();
        PurchaseOrderLine line = po.addLine(part(1, 0, 2, 10), 5, new BigDecimal("10.00"));
        po.submit(LocalDate.now());
        po.receive(line, 1);
        assertThatThrownBy(po::cancel).isInstanceOf(InvalidStateException.class);
    }

    @Test
    void addLine_samePartAgain_usesTheLatestUnitCost() {
        PurchaseOrder po = draftPo();
        Part p = part(1, 0, 2, 10);
        po.addLine(p, 2, new BigDecimal("10.00"));
        po.addLine(p, 3, new BigDecimal("12.50"));
        assertThat(po.getLines()).singleElement().satisfies(l -> {
            assertThat(l.getQuantityOrdered()).isEqualTo(5);
            assertThat(l.getUnitCost()).isEqualByComparingTo("12.50");
        });
    }
}
