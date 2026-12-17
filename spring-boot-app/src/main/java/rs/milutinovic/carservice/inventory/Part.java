package rs.milutinovic.carservice.inventory;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import rs.milutinovic.carservice.common.exception.InvalidStateException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * A spare part kept in the workshop store. Module 4 (new): the base app has no inventory.
 *
 * <p>The stock rules live here so they are in one place: stock can never go below zero,
 * and a part is "low on stock" when the quantity on hand is at or below its reorder level.
 */
@Entity
@Table(name = "part")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Part {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "part_number", nullable = false, unique = true, length = 40)
    private String partNumber;

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PartCategory category;

    /** What the workshop pays the supplier for one unit (updated from the last goods received). */
    @Column(name = "unit_cost", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitCost;

    /** What the customer is charged for one unit (used by Module 5 on the invoice). */
    @Column(name = "selling_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal sellingPrice;

    @Column(name = "quantity_on_hand", nullable = false)
    @Builder.Default
    private Integer quantityOnHand = 0;

    /** At or below this quantity the part shows up as a low-stock alert. */
    @Column(name = "reorder_level", nullable = false)
    private Integer reorderLevel;

    /** How many units to order when the part runs low. */
    @Column(name = "reorder_quantity", nullable = false)
    private Integer reorderQuantity;

    /** "Universal" parts (e.g. engine oil, wiper fluid) fit every vehicle and need no compatibility rows. */
    @Column(nullable = false)
    @Builder.Default
    private boolean universal = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "preferred_supplier_id")
    private Supplier preferredSupplier;

    @OneToMany(mappedBy = "part", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PartCompatibility> compatibilities = new ArrayList<>();

    public boolean isLowStock() {
        return quantityOnHand <= reorderLevel;
    }

    public boolean isOutOfStock() {
        return quantityOnHand == 0;
    }

    /** Takes units out of the store. Refuses to go below zero. */
    public void deductStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        if (quantity > quantityOnHand) {
            throw new InvalidStateException("Not enough stock for " + partNumber + ": "
                    + quantityOnHand + " on hand, " + quantity + " requested");
        }
        quantityOnHand -= quantity;
    }

    /** Puts units into the store (goods received or a part returned from a job). */
    public void addStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        quantityOnHand += quantity;
    }

    public void addCompatibility(PartCompatibility compatibility) {
        compatibility.setPart(this);
        compatibilities.add(compatibility);
    }

    /** Whether this part fits a vehicle of the given make, model and year. */
    public boolean fits(String make, String model, int year) {
        return universal || compatibilities.stream().anyMatch(c -> c.matches(make, model, year));
    }
}
