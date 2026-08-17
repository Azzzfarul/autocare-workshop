package rs.milutinovic.carservice.servicecatalog;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.common.exception.DuplicateResourceException;
import rs.milutinovic.carservice.common.exception.ResourceNotFoundException;
import rs.milutinovic.carservice.servicecatalog.dto.ServiceTypeRequest;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ServiceTypeService {

    private final ServiceTypeRepository serviceTypeRepository;

    @Transactional
    public ServiceType create(ServiceTypeRequest request) {
        if (serviceTypeRepository.existsByCodeIgnoreCase(request.code())) {
            throw new DuplicateResourceException("A service type with code " + request.code() + " already exists");
        }
        ServiceType serviceType = ServiceType.builder()
                .code(request.code().toUpperCase())
                .name(request.name())
                .description(request.description())
                .basePrice(request.basePrice())
                .estimatedMinutes(request.estimatedMinutes())
                .build();
        return serviceTypeRepository.save(serviceType);
    }

    public ServiceType getById(Long id) {
        return serviceTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ServiceType", id));
    }

    public Page<ServiceType> list(Pageable pageable) {
        return serviceTypeRepository.findAll(pageable);
    }

    @Transactional
    public ServiceType update(Long id, ServiceTypeRequest request) {
        ServiceType serviceType = getById(id);
        if (!serviceType.getCode().equalsIgnoreCase(request.code())
                && serviceTypeRepository.existsByCodeIgnoreCase(request.code())) {
            throw new DuplicateResourceException("A service type with code " + request.code() + " already exists");
        }
        serviceType.setCode(request.code().toUpperCase());
        serviceType.setName(request.name());
        serviceType.setDescription(request.description());
        serviceType.setBasePrice(request.basePrice());
        serviceType.setEstimatedMinutes(request.estimatedMinutes());
        return serviceType;
    }
}
