package com.autocare.osgi.customer.internal;

import com.autocare.osgi.common.ModuleInfo;
import org.osgi.service.component.annotations.Component;

/**
 * Module 1: Customer & Vehicle Management (owner: Azfarul).
 *
 * <p>Registers this module in the service registry so {@code autocare:modules} lists it.
 */
@Component(service = ModuleInfo.class)
public class CustomerModuleInfo implements ModuleInfo {

    @Override
    public int number() {
        return 1;
    }

    @Override
    public String name() {
        return "Customer & Vehicle Management";
    }

    @Override
    public String owner() {
        return "Azfarul";
    }
}
