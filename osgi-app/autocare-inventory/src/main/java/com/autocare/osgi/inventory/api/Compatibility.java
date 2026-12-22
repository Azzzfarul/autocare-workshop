package com.autocare.osgi.inventory.api;

/** One car model a part fits, for example Perodua Myvi 2018 to 2025. */
public record Compatibility(String make, String model, int yearFrom, int yearTo) {

    public boolean matches(String vehicleMake, String vehicleModel, int year) {
        return make.equalsIgnoreCase(vehicleMake.trim()) && model.equalsIgnoreCase(vehicleModel.trim())
                && year >= yearFrom && year <= yearTo;
    }

    public boolean overlaps(Compatibility other) {
        return make.equalsIgnoreCase(other.make) && model.equalsIgnoreCase(other.model)
                && yearFrom <= other.yearTo && yearTo >= other.yearFrom;
    }

    @Override
    public String toString() {
        return make + " " + model + " (" + yearFrom + "-" + yearTo + ")";
    }
}
