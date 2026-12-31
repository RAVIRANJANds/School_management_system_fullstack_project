package com.school.management.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Named SchoolClass because "Class" clashes with java.lang.Class. */
@Entity
@Table(name = "school_classes")
@Getter
@Setter
@NoArgsConstructor
public class SchoolClass extends BaseEntity {

    @Column(nullable = false, length = 50)
    private String name;

    @Column(name = "grade_level", nullable = false)
    private Integer gradeLevel;

    @Column(name = "academic_year", nullable = false, length = 9)
    private String academicYear;

    @Column(length = 255)
    private String description;

    /**
     * One-to-Many: one class has many sections.
     * mappedBy = "schoolClass" means the FOREIGN KEY lives on the Section side
     * (sections.class_id); this list is just the "inverse" view.
     */
    @OneToMany(mappedBy = "schoolClass")
    @OrderBy("name ASC")
    private List<Section> sections = new ArrayList<>();

    /** Many-to-Many via class_subjects. LAZY: loaded only when accessed. */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "class_subjects",
            joinColumns = @JoinColumn(name = "class_id"),
            inverseJoinColumns = @JoinColumn(name = "subject_id"))
    private Set<Subject> subjects = new HashSet<>();
}
