package com.school.management.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Join entity for the 3-way relationship Teacher + Section + Subject.
 * A plain @ManyToMany can only link two tables and cannot carry extra data,
 * so a relationship like this becomes its own entity.
 */
@Entity
@Table(name = "teaching_assignments")
@Getter
@Setter
@NoArgsConstructor
public class TeachingAssignment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Teacher teacher;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "section_id", nullable = false)
    private Section section;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;
}
