package rs.milutinovic.carservice.vehicle;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * An odometer reading. {@code service} marks the readings taken when the car was serviced.
 */
@Entity
@Table(name = "mileage_reading")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MileageReading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @Column(name = "reading_km", nullable = false)
    private int km;

    @Column(name = "reading_date", nullable = false)
    private LocalDate date;

    @Column(length = 200)
    private String note;

    @Column(name = "is_service", nullable = false)
    private boolean service;
}
