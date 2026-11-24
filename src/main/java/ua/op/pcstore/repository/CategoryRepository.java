package ua.op.pcstore.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ua.op.pcstore.domain.Category;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findAllByOrderByNameAsc();

    Optional<Category> findBySlug(String slug);

    boolean existsByNameIgnoreCase(String name);
}
