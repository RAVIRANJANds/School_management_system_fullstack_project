package com.school.management.dto.response;

import java.util.Set;

/** Who is logged in. studentId / teacherId are set when the account belongs to one. */
public record UserInfoResponse(Long id, String username, String email, Set<String> roles,
                               Long studentId, Long teacherId, String displayName) {
}
