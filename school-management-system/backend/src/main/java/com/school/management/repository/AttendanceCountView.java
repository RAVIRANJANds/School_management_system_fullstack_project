package com.school.management.repository;

/** Interface-based projection: Spring Data fills these getters from query aliases. */
public interface AttendanceCountView {
    Long getPersonId();

    Integer getRollNumber();

    String getName();

    Long getPresentCount();

    Long getAbsentCount();

    Long getLateCount();

    Long getLeaveCount();

    Long getTotalCount();
}
