package com.dairyconnect.entity;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** All order statuses plus the single source of truth for which status changes are legal. */
public enum BookingStatus {
    PENDING("Pending farmer confirmation", "text-bg-warning"),
    CONFIRMED("Confirmed", "text-bg-success"),
    REJECTED("Rejected", "text-bg-danger"),
    DELIVERY_REQUESTED("Waiting for delivery partner", "text-bg-warning"),
    DELIVERY_ASSIGNED("Delivery partner assigned", "text-bg-info"),
    FARMER_CONFIRMATION_PENDING("Awaiting farmer confirmation", "text-bg-warning"),
    FARMER_CONFIRMED("Farmer confirmed", "text-bg-success"),
    PICKED_UP("Picked up", "text-bg-primary"),
    OUT_FOR_DELIVERY("Out for delivery", "text-bg-primary"),
    DELIVERED("Delivered", "text-bg-success"),
    CANCELLED("Cancelled", "text-bg-secondary");

    private static final Map<BookingStatus, Set<BookingStatus>> NEXT = new EnumMap<>(BookingStatus.class);

    static {
        NEXT.put(PENDING, EnumSet.of(CONFIRMED, REJECTED, CANCELLED));
        NEXT.put(CONFIRMED, EnumSet.of(PICKED_UP, CANCELLED));
        NEXT.put(DELIVERY_REQUESTED, EnumSet.of(DELIVERY_ASSIGNED, CANCELLED));
        NEXT.put(DELIVERY_ASSIGNED, EnumSet.of(FARMER_CONFIRMATION_PENDING, CANCELLED));
        NEXT.put(FARMER_CONFIRMATION_PENDING, EnumSet.of(FARMER_CONFIRMED, DELIVERY_ASSIGNED, CANCELLED));
        NEXT.put(FARMER_CONFIRMED, EnumSet.of(PICKED_UP, CANCELLED));
        NEXT.put(PICKED_UP, EnumSet.of(OUT_FOR_DELIVERY));
        NEXT.put(OUT_FOR_DELIVERY, EnumSet.of(DELIVERED));
    }

    private final String label;
    private final String badgeClass;

    BookingStatus(String label, String badgeClass) {
        this.label = label;
        this.badgeClass = badgeClass;
    }

    public String getLabel() { return label; }
    public String getBadgeClass() { return badgeClass; }

    public boolean canMoveTo(BookingStatus next) {
        return NEXT.getOrDefault(this, Set.of()).contains(next);
    }
}
