/**
 * Public API of the Module 1 bundle (Customer &amp; Vehicle Management).
 *
 * <p>Other bundles can use {@link com.autocare.osgi.customer.api.CustomerService} and
 * {@link com.autocare.osgi.customer.api.AccountService}. The work order bundle can also provide
 * {@link com.autocare.osgi.customer.api.WorkOrderLookup}, which this bundle uses when it is there.
 */
@Export
@Version("1.0.0")
package com.autocare.osgi.customer.api;

import org.osgi.annotation.bundle.Export;
import org.osgi.annotation.versioning.Version;
