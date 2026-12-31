package com.school.management.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "sections")
@Getter
@Setter
@NoArgsConstructor
public class Section extends BaseEntity {

    @Column(nullable = false, length = 10)
    private String name;

    @Column(nullable = false)
    private Integer capacity;

    @Column(name = "room_number", length = 20)
    private String roomNumber;

    /**
     * Many-to-One: many sections belong to one class. This side owns the
     * foreign key column class_id. Always LAZY - JPA's default for @ManyToOne
     * is EAGER, which silently loads data you may not need.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_id", nullable = false)
    private SchoolClass schoolClass;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "class_teacher_id")
    private Teacher classTeacher;
}
