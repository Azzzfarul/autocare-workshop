package rs.milutinovic.carservice.inventory;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One car model a part fits, for example "Perodua Myvi 2018 to 2024". Module 4 (new).
 * A part can have many of these rows.
 */
@Entity
@Table(name = "part_compatibility")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PartCompatibility {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "part_id", nullable = false)
    private Part part;

    @Column(nullable = false, length = 50)
    private String make;

    @Column(nullable = false, length = 50)
    private String model;

    @Column(name = "year_from", nullable = false)
    private Integer yearFrom;

    @Column(name = "year_to", nullable = false)
    private Integer yearTo;

    public boolean matches(String vehicleMake, String vehicleModel, int vehicleYear) {
        return make.equalsIgnoreCase(vehicleMake.trim())
                && model.equalsIgnoreCase(vehicleModel.trim())
                && vehicleYear >= yearFrom
                && vehicleYear <= yearTo;
    }

    public String label() {
        return make + " " + model + " (" + yearFrom + "-" + yearTo + ")";
    }
}
