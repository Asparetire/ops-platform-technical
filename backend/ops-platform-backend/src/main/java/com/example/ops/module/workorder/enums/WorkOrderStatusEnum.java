package com.example.ops.module.workorder.enums;

import java.util.EnumSet;
import java.util.Set;

public enum WorkOrderStatusEnum {
    PENDING_ASSIGN,
    PROCESSING,
    PENDING_REVIEW,
    CLOSED,
    CANCELLED;

    public boolean canTransitTo(WorkOrderStatusEnum target) {
        Set<WorkOrderStatusEnum> allowed = switch (this) {
            case PENDING_ASSIGN -> EnumSet.of(PROCESSING, CANCELLED);
            case PROCESSING -> EnumSet.of(PENDING_REVIEW, CANCELLED);
            case PENDING_REVIEW -> EnumSet.of(CLOSED, PROCESSING);
            case CLOSED, CANCELLED -> EnumSet.noneOf(WorkOrderStatusEnum.class);
        };
        return allowed.contains(target);
    }
}
