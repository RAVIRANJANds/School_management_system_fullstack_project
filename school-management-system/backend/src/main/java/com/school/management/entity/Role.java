package com.school.management.entity;

import com.school.management.enums.RoleName;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** @Entity marks a class whose objects are stored as rows of a database table. */
@Entity
@Table(name = "roles")
@Getter
@Setter
@NoArgsConstructor
public class Role extends BaseEntity {

    /** @Enumerated(STRING) stores "ADMIN" instead of the fragile ordinal 0. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true, length = 30)
    private RoleName name;
}
