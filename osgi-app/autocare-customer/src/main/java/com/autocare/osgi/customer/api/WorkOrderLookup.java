package com.autocare.osgi.customer.api;

import java.util.List;

/**
 * What this module needs to know about work orders. It is a required interface: the work order bundle implements it
 * and registers it as a service, and this bundle picks it up at run time. Declaring it here means the two bundles
 * do not depend on each other in a circle.
 */
public interface WorkOrderLookup {

    /** True while the vehicle has a work order that is not completed or cancelled. */
    boolean hasOpenWorkOrder(String plate);

    /** Newest first. */
    List<ServiceRecord> serviceHistory(String plate);
}
