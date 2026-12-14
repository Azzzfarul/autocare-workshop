package com.autocare.osgi.common;

/**
 * Every module bundle registers one ModuleInfo service so the app can list which modules are running.
 */
public interface ModuleInfo {

    /** Module number, 1 to 5. */
    int number();

    /** Module name, for example "Customer & Vehicle Management". */
    String name();

    /** Team member who owns the module. */
    String owner();
}
