package com.example.ops.module.dashboard.vo;

import lombok.Builder;
import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SummaryVO {
    private Long deviceTotal;
    private Long deviceNormal;
    private Long deviceAlarm;
    private Long deviceRepairing;
    private Long todayAlarms;
    private Long unhandledAlarms;
    private Long pendingWorkOrders;
    private Long finishedWorkOrdersToday;
}
