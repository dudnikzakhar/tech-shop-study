package ua.op.pcstore.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ua.op.pcstore.domain.Manufacturer;

import java.util.List;
import java.util.Optional;

public interface ManufacturerRepository extends JpaRepository<Manufacturer, Long> {

    List<Manufacturer> findAllByOrderByNameAsc();

    Optional<Manufacturer> findByNameIgnoreCase(String name);
}
