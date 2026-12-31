package com.school.management.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "bus_routes")
@Getter
@Setter
@NoArgsConstructor
public class BusRoute extends BaseEntity {

    @Column(name = "route_code", nullable = false, unique = true, length = 20)
    private String routeCode;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "start_point", nullable = false, length = 100)
    private String startPoint;

    @Column(name = "end_point", nullable = false, length = 100)
    private String endPoint;

    @Column(length = 1000)
    private String stops;

    @Column(name = "monthly_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal monthlyFee;
}
