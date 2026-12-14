package com.autocare.osgi.customer.internal;

import com.autocare.osgi.common.ModuleInfo;
import org.osgi.service.component.annotations.Component;

/**
 * Module 1: Customer & Vehicle Management (owner: Azfarul).
 *
 * <p>Registers this module in the service registry so {@code autocare:modules} lists it.
 *
 * <p>TODO (Azfarul): build your module in this bundle.
 * <ul>
 *   <li>Public service interfaces and model classes go in {@code com.autocare.osgi.customer.api}.
 *       Add a package-info.java with {@code @Export} and {@code @Version("1.0.0")} so other bundles can use them.</li>
 *   <li>Implementations ({@code @Component} classes) and Gogo commands go in
 *       {@code com.autocare.osgi.customer.internal}, which is private to this bundle.</li>
 * </ul>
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
