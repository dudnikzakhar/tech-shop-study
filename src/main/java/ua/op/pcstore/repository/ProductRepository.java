package ua.op.pcstore.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ua.op.pcstore.domain.Product;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    @EntityGraph(attributePaths = {"category", "manufacturer"})
    List<Product> findTop4ByActiveTrueAndFeaturedTrueOrderByIdAsc();

    @EntityGraph(attributePaths = {"category", "manufacturer"})
    List<Product> findTop8ByActiveTrueOrderByIdDesc();

    @Query("""
            SELECT p FROM Product p
            JOIN FETCH p.category
            JOIN FETCH p.manufacturer
            LEFT JOIN FETCH p.specifications
            WHERE p.id = :id
            """)
    Optional<Product> findDetailedById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id IN :ids ORDER BY p.id ASC")
    List<Product> findAllByIdInForUpdate(@Param("ids") Collection<Long> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"category", "manufacturer"})
    List<Product> findAllByIdIn(Collection<Long> ids);

    @EntityGraph(attributePaths = {"category", "manufacturer"})
    List<Product> findAllByOrderByActiveDescIdDesc();
}
