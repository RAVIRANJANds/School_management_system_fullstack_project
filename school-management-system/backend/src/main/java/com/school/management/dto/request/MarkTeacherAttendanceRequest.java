package com.school.management.dto.request;

import com.school.management.enums.AttendanceStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record MarkTeacherAttendanceRequest(
        @NotNull @PastOrPresent LocalDate date,
        @NotEmpty @Valid List<Entry> entries) {

    public record Entry(@NotNull Long teacherId, @NotNull AttendanceStatus status, @Size(max = 255) String remarks) {
    }
}
