package com.autocare.osgi.workorder.internal;

import com.autocare.osgi.common.ModuleInfo;
import org.osgi.service.component.annotations.Component;

/**
 * Module 3: Work Order & Mechanic Workflow (owner: Dong Mingkang).
 *
 * <p>Registers this module in the service registry so {@code autocare:modules} lists it.
 *
 * <p>Workflow rules, a public service API and Gogo commands are implemented in this bundle.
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
