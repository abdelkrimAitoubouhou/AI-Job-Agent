package com.jobagent.application.dto;

public record JobApplicationDashboardResponse(
    long total,
    long toReview,
    long saved,
    long rejectedByUser,
    long selected,
    long preparing,
    long pendingApproval,
    long approved,
    long submitted,
    long interviews,
    long refused,
    long accepted,
    long closed,
    long dueReminders
) {}
