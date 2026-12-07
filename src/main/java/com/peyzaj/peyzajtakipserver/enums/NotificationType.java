package com.peyzaj.peyzajtakipserver.enums;

public enum NotificationType {
    STOCK_LOW,          // Stok kritik seviyenin altına düştüğünde
    MAINTENANCE_TIME,   // Planlanan bakım/proje zamanı geldiğinde veya atandığında
    TASK_ASSIGNED,      // Çalışana görev atandığında
    GENERAL             // Genel bildirim
}