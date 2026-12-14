package com.autocare.osgi.common.internal;

import com.autocare.osgi.common.ModuleInfo;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.annotations.ReferencePolicy;
import org.osgi.service.component.annotations.ReferencePolicyOption;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Gogo shell command {@code autocare:modules}: lists the AutoCare modules that are currently active.
 *
 * <p>Uses the OSGi service registry: each module bundle registers a {@link ModuleInfo} service,
 * and this component is told whenever one appears or disappears. Stop a module bundle with
 * {@code stop <id>} and it drops out of the list; start it again and it comes back.
 */
@Component(
        service = ModulesCommand.class,
        property = {
                "osgi.command.scope=autocare",
                "osgi.command.function=modules"
        })
public class ModulesCommand {

    @Reference(
            cardinality = ReferenceCardinality.MULTIPLE,
            policy = ReferencePolicy.DYNAMIC,
            policyOption = ReferencePolicyOption.GREEDY)
    private volatile List<ModuleInfo> modules;

    public void modules() {
        List<ModuleInfo> active = modules == null ? new ArrayList<>() : new ArrayList<>(modules);
        if (active.isEmpty()) {
            System.out.println("No AutoCare modules are active.");
            return;
        }
        active.sort(Comparator.comparingInt(ModuleInfo::number));
        System.out.println("Active AutoCare modules:");
        for (ModuleInfo module : active) {
            System.out.printf("  Module %d: %s (owner: %s)%n", module.number(), module.name(), module.owner());
        }
    }
}
