package com.autocare.osgi.appointment.api;
/** Required work-order creation contract implemented by Module 3. */
@FunctionalInterface public interface WorkOrderCreation {
    long create(String vehiclePlate,String serviceName,String notes);
}
