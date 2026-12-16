/**
 * Public API of the Module 4 bundle (Parts Inventory &amp; Procurement).
 *
 * <p>This is the only package other bundles can see. It holds the provided interface
 * {@link com.autocare.osgi.inventory.api.InventoryService} and the model classes it uses.
 * The implementation stays in the private {@code internal} package, so it can be replaced
 * without changing any bundle that uses the API.
 */
@Export
@Version("1.0.0")
package com.autocare.osgi.inventory.api;

import org.osgi.annotation.bundle.Export;
import org.osgi.annotation.versioning.Version;
