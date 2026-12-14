package com.autocare.osgi.inventory.internal;

import com.autocare.osgi.common.ModuleInfo;
import org.osgi.service.component.annotations.Component;

/**
 * Module 4: Parts Inventory & Procurement (owner: Yong Yew Sing).
 *
 * <p>Registers this module in the service registry so {@code autocare:modules} lists it.
 *
 * <p>TODO (Yong Yew Sing): build your module in this bundle.
 * <ul>
 *   <li>Public service interfaces and model classes go in {@code com.autocare.osgi.inventory.api}.
 *       Add a package-info.java with {@code @Export} and {@code @Version("1.0.0")} so other bundles can use them.</li>
 *   <li>Implementations ({@code @Component} classes) and Gogo commands go in
 *       {@code com.autocare.osgi.inventory.internal}, which is private to this bundle.</li>
 * </ul>
 */
@Component(service = ModuleInfo.class)
public class InventoryModuleInfo implements ModuleInfo {

    @Override
    public int number() {
        return 4;
    }

    @Override
    public String name() {
        return "Parts Inventory & Procurement";
    }

    @Override
    public String owner() {
        return "Yong Yew Sing";
    }
}
