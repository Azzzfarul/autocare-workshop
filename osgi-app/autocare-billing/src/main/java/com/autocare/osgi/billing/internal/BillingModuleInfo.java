package com.autocare.osgi.billing.internal;

import com.autocare.osgi.common.ModuleInfo;
import org.osgi.service.component.annotations.Component;

/**
 * Module 5: Billing, Payment & Reports (owner: Neha).
 *
 * <p>Registers this module in the service registry so {@code autocare:modules} lists it.
 *
 * <p>TODO (Neha): build your module in this bundle.
 * <ul>
 *   <li>Public service interfaces and model classes go in {@code com.autocare.osgi.billing.api}.
 *       Add a package-info.java with {@code @Export} and {@code @Version("1.0.0")} so other bundles can use them.</li>
 *   <li>Implementations ({@code @Component} classes) and Gogo commands go in
 *       {@code com.autocare.osgi.billing.internal}, which is private to this bundle.</li>
 * </ul>
 */
@Component(service = ModuleInfo.class)
public class BillingModuleInfo implements ModuleInfo {

    @Override
    public int number() {
        return 5;
    }

    @Override
    public String name() {
        return "Billing, Payment & Reports";
    }

    @Override
    public String owner() {
        return "Neha";
    }
}
