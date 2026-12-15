package rs.milutinovic.carservice.appointment;

import jakarta.persistence.*;

@Entity
@Table(name = "service_bays")
public class ServiceBay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(name = "bay_type", nullable = false)
    private String bayType;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getBayType() { return bayType; }
    public void setBayType(String bayType) { this.bayType = bayType; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}