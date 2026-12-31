package com.school.management.redis;

/**
 * Names of all Redis caches. Keys in Redis look like "school:students::42".
 * Only data that is READ OFTEN and CHANGES RARELY is cached.
 */
public final class CacheNames {

    public static final String STUDENTS = "students";          // StudentResponse by id
    public static final String BOOKS = "books";                // BookResponse by id
    public static final String CLASSES = "classes";            // full list of classes
    public static final String SUBJECTS = "subjects";          // full list of subjects
    public static final String DASHBOARD = "dashboardStats";   // aggregated counters

    private CacheNames() {
    }
}
