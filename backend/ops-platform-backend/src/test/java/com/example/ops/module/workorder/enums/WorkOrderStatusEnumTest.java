package com.example.ops.module.workorder.enums;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WorkOrderStatusEnumTest {

    @Test
    void canTransitTo_validPaths() {
        assertTrue(WorkOrderStatusEnum.PENDING_ASSIGN.canTransitTo(WorkOrderStatusEnum.PROCESSING));
        assertTrue(WorkOrderStatusEnum.PENDING_ASSIGN.canTransitTo(WorkOrderStatusEnum.CANCELLED));
        assertTrue(WorkOrderStatusEnum.PROCESSING.canTransitTo(WorkOrderStatusEnum.PENDING_REVIEW));
        assertTrue(WorkOrderStatusEnum.PROCESSING.canTransitTo(WorkOrderStatusEnum.CANCELLED));
        assertTrue(WorkOrderStatusEnum.PENDING_REVIEW.canTransitTo(WorkOrderStatusEnum.CLOSED));
        assertTrue(WorkOrderStatusEnum.PENDING_REVIEW.canTransitTo(WorkOrderStatusEnum.PROCESSING));
    }

    @Test
    void canTransitTo_invalidPaths() {
        // 不能跳过中间状态
        assertFalse(WorkOrderStatusEnum.PENDING_ASSIGN.canTransitTo(WorkOrderStatusEnum.PENDING_REVIEW));
        assertFalse(WorkOrderStatusEnum.PENDING_ASSIGN.canTransitTo(WorkOrderStatusEnum.CLOSED));
        // 处理中不能直接关闭,必须先提交待审核
        assertFalse(WorkOrderStatusEnum.PROCESSING.canTransitTo(WorkOrderStatusEnum.CLOSED));
        // 不能回退到待派单
        assertFalse(WorkOrderStatusEnum.PROCESSING.canTransitTo(WorkOrderStatusEnum.PENDING_ASSIGN));
        assertFalse(WorkOrderStatusEnum.PENDING_REVIEW.canTransitTo(WorkOrderStatusEnum.PENDING_ASSIGN));
    }

    @Test
    void canTransitTo_terminalStatesAreDeadEnds() {
        for (WorkOrderStatusEnum target : WorkOrderStatusEnum.values()) {
            assertFalse(WorkOrderStatusEnum.CLOSED.canTransitTo(target),
                    "CLOSED 不应能流转到 " + target);
            assertFalse(WorkOrderStatusEnum.CANCELLED.canTransitTo(target),
                    "CANCELLED 不应能流转到 " + target);
        }
    }

    @Test
    void canTransitTo_selfTransitionNotAllowed() {
        for (WorkOrderStatusEnum s : WorkOrderStatusEnum.values()) {
            assertFalse(s.canTransitTo(s), s + " 不应能自转");
        }
    }
}
