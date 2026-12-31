package com.school.management.repository;

import com.school.management.entity.BusRoute;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BusRouteRepository extends JpaRepository<BusRoute, Long> {

    boolean existsByRouteCode(String routeCode);

    boolean existsByRouteCodeAndIdNot(String routeCode, Long id);
}
