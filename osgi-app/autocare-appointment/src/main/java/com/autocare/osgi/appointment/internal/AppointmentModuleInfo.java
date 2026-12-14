package com.autocare.osgi.appointment.internal;

import com.autocare.osgi.common.ModuleInfo;
import org.osgi.service.component.annotations.Component;

/**
 * Module 2: Appointment Booking & Scheduling (owner: Insyirah).
 *
 * <p>Registers this module in the service registry so {@code autocare:modules} lists it.
 *
 * <p>TODO (Insyirah): build your module in this bundle.
 * <ul>
 *   <li>Public service interfaces and model classes go in {@code com.autocare.osgi.appointment.api}.
 *       Add a package-info.java with {@code @Export} and {@code @Version("1.0.0")} so other bundles can use them.</li>
 *   <li>Implementations ({@code @Component} classes) and Gogo commands go in
 *       {@code com.autocare.osgi.appointment.internal}, which is private to this bundle.</li>
 * </ul>
 */
@Component(service = ModuleInfo.class)
public class AppointmentModuleInfo implements ModuleInfo {

    @Override
    public int number() {
        return 2;
    }

    @Override
    public String name() {
        return "Appointment Booking & Scheduling";
    }

    @Override
    public String owner() {
        return "Insyirah";
    }
}
