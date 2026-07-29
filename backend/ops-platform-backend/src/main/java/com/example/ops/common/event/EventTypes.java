package com.example.ops.common.event;

public final class EventTypes {
    public static final String ALARM_CREATED = "alarm.created";
    public static final String ALARM_STATUS_CHANGED = "alarm.status-changed";
    public static final String WORK_ORDER_CREATED = "work-order.created";
    public static final String WORK_ORDER_STATUS_CHANGED = "work-order.status-changed";
    public static final String DEVICE_CHANGED = "device.changed";
    public static final String KNOWLEDGE_DOCUMENT_UPLOADED = "knowledge.document-uploaded";
    public static final String KNOWLEDGE_DOCUMENT_DELETED = "knowledge.document-deleted";

    private EventTypes() {
    }
}
