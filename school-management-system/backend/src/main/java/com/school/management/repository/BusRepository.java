package com.school.management.repository;

import com.school.management.entity.Bus;
import com.school.management.enums.BusStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BusRepository extends JpaRepository<Bus, Long> {

    boolean existsByRegistrationNumber(String registrationNumber);

    boolean existsByRegistrationNumberAndIdNot(String registrationNumber, Long id);

    boolean existsByDriverId(Long driverId);

    boolean existsByDriverIdAndIdNot(Long driverId, Long id);

    long countByStatus(BusStatus status);

    @EntityGraph(attributePaths = {"driver", "route"})
    Optional<Bus> findWithDetailsById(Long id);

    @Override
    @EntityGraph(attributePaths = {"driver", "route"})
    Page<Bus> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"driver", "route"})
    List<Bus> findByRouteId(Long routeId);

    /**
     * PESSIMISTIC_WRITE = "SELECT ... FOR UPDATE". The bus row stays locked
     * until our transaction ends, so two allocations for the last seat are
     * processed one after the other, never at the same time.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Bus b WHERE b.id = :id")
    Optional<Bus> findByIdForUpdate(@Param("id") Long id);
}
