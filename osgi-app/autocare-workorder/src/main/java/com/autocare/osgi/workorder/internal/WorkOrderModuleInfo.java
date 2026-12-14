package com.autocare.osgi.workorder.internal;

import com.autocare.osgi.common.ModuleInfo;
import org.osgi.service.component.annotations.Component;

/**
 * Module 3: Work Order & Mechanic Workflow (owner: Dong Mingkang).
 *
 * <p>Registers this module in the service registry so {@code autocare:modules} lists it.
 *
 * <p>TODO (Dong Mingkang): build your module in this bundle.
 * <ul>
 *   <li>Public service interfaces and model classes go in {@code com.autocare.osgi.workorder.api}.
 *       Add a package-info.java with {@code @Export} and {@code @Version("1.0.0")} so other bundles can use them.</li>
 *   <li>Implementations ({@code @Component} classes) and Gogo commands go in
 *       {@code com.autocare.osgi.workorder.internal}, which is private to this bundle.</li>
 * </ul>
 */
@Component(service = ModuleInfo.class)
public class WorkOrderModuleInfo implements ModuleInfo {

    @Override
    public int number() {
        return 3;
    }

    @Override
    public String name() {
        return "Work Order & Mechanic Workflow";
    }

    @Override
    public String owner() {
        return "Dong Mingkang";
    }
}
