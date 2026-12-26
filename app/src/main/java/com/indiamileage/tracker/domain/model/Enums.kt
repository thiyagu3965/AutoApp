package com.indiamileage.tracker.domain.model

enum class VehicleType(val displayName: String) {
    MOTORCYCLE("Motorcycle"),
    SCOOTER("Scooter"),
    CAR("Car"),
    SUV("SUV"),
    AUTO_RICKSHAW("Auto rickshaw"),
    COMMERCIAL("Commercial vehicle"),
    TRUCK("Truck"),
    BUS("Bus"),
    OTHER("Other")
}

enum class FuelType(
    val displayName: String,
    val quantityUnit: String,
    val quantityLabel: String,
    val mileageUnit: String,
    val priceUnit: String
) {
    PETROL("Petrol", "L", "Litres", "KM/L", "₹/L"),
    DIESEL("Diesel", "L", "Litres", "KM/L", "₹/L"),
    CNG("CNG", "Kg", "Kg", "KM/Kg", "₹/Kg"),
    LPG("LPG", "Kg", "Kg", "KM/Kg", "₹/Kg"),
    ELECTRIC("Electric", "kWh", "kWh", "KM/kWh", "₹/kWh"),
    HYBRID("Hybrid", "L", "Litres", "KM/L", "₹/L"),
    OTHER("Other", "L", "Units", "KM/unit", "₹/unit")
}

enum class PaymentMethod(val displayName: String) {
    UPI("UPI"),
    CASH("Cash"),
    CREDIT_CARD("Credit Card"),
    DEBIT_CARD("Debit Card"),
    FLEET_CARD("Fleet Card"),
    FASTAG("FASTag"),
    WALLET("Wallet"),
    OTHER("Other")
}

enum class ServiceCategory(val displayName: String) {
    GENERAL_SERVICE("General service"),
    ENGINE_OIL("Engine oil"),
    OIL_FILTER("Oil filter"),
    AIR_FILTER("Air filter"),
    BRAKE_SERVICE("Brake service"),
    TYRE_REPLACEMENT("Tyre replacement"),
    WHEEL_ALIGNMENT("Wheel alignment"),
    BATTERY("Battery"),
    CHAIN_MAINTENANCE("Chain maintenance"),
    COOLANT("Coolant"),
    AC_SERVICE("AC service"),
    REPAIRS("Repairs"),
    OTHER("Other")
}

enum class ExpenseCategory(val displayName: String) {
    FUEL("Fuel"),
    SERVICE("Service"),
    REPAIR("Repair"),
    INSURANCE("Insurance"),
    PUC("PUC"),
    TYRES("Tyres"),
    BATTERY("Battery"),
    TOLL("Toll"),
    PARKING("Parking"),
    ACCESSORIES("Accessories"),
    ROAD_TAX("Road tax"),
    OTHER("Other")
}

enum class ReminderType(val displayName: String) {
    INSURANCE_EXPIRY("Insurance expiry"),
    PUC_EXPIRY("PUC expiry"),
    SERVICE_DUE_DATE("Service due date"),
    SERVICE_DUE_KM("Service due KM"),
    TYRE_REPLACEMENT("Tyre replacement"),
    BATTERY_REPLACEMENT("Battery replacement"),
    CUSTOM("Custom")
}

enum class FuelInputMode(val displayName: String) {
    ENTER_AMOUNT("Enter Amount"),
    ENTER_LITRES("Enter Litres")
}

enum class TripType(val displayName: String) {
    ONE_WAY("One-way"),
    ROUND_TRIP("Round trip")
}

enum class MileageCycleStatus {
    COMPLETED,
    WAITING_FOR_NEXT_FULL_TANK,
    INVALID
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("System default"),
    LIGHT("Light"),
    DARK("Dark")
}
