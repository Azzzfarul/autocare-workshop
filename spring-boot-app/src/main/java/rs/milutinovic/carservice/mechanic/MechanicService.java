package rs.milutinovic.carservice.mechanic;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.common.exception.ResourceNotFoundException;
import rs.milutinovic.carservice.mechanic.dto.MechanicRequest;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MechanicService {

    private final MechanicRepository mechanicRepository;

    @Transactional
    public Mechanic create(MechanicRequest request) {
        Mechanic mechanic = Mechanic.builder()
                .firstName(request.firstName())
                .lastName(request.lastName())
                .specialization(request.specialization())
                .active(request.active())
                .build();
        return mechanicRepository.save(mechanic);
    }

    public Mechanic getById(Long id) {
        return mechanicRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mechanic", id));
    }

    public Page<Mechanic> list(Pageable pageable) {
        return mechanicRepository.findAll(pageable);
    }

    public List<Mechanic> listActive() {
        return mechanicRepository.findByActiveTrue();
    }

    @Transactional
    public Mechanic update(Long id, MechanicRequest request) {
        Mechanic mechanic = getById(id);
        mechanic.setFirstName(request.firstName());
        mechanic.setLastName(request.lastName());
        mechanic.setSpecialization(request.specialization());
        mechanic.setActive(request.active());
        return mechanic;
    }
}
