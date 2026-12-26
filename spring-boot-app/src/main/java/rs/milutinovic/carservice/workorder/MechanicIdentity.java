package rs.milutinovic.carservice.workorder;

import jakarta.persistence.*;
import lombok.*;
import rs.milutinovic.carservice.mechanic.Mechanic;

/** Module 3 duty mapping; reuses Module 1 staff accounts without adding login roles. */
@Entity @Table(name="mechanic_identity") @Getter @Setter @NoArgsConstructor
public class MechanicIdentity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true, length=120) private String email;
    @ManyToOne(optional=false) @JoinColumn(name="mechanic_id",nullable=false) private Mechanic mechanic;
    @Column(name="can_inspect",nullable=false) private boolean canInspect;
}
