package com.indiamileage.tracker.domain.model

data class VehicleSummary(
    val vehicle: Vehicle,
    val currentOdometerKm: Double,
    val totalDistanceKm: Double,
    val latestMileage: Double?,
    val overallMileage: Double?,
    val bestMileage: Double?,
    val lowestMileage: Double?,
    val isWaitingForFullTank: Boolean,
    val pendingCycleDistanceKm: Double,
    val pendingCycleFuel: Double,
    val totalFuelQuantity: Double,
    val totalFuelCost: Double,
    val totalMaintenanceCost: Double,
    val totalOtherExpenseCost: Double,
    val totalExpenses: Double,
    val fuelCostPerKm: Double?,
    val totalRunningCostPerKm: Double?,
    val lastFuelPrice: Double?
)

data class MonthlyMetric(
    val yearMonth: String, // e.g., "2026-12"
    val label: String,     // e.g., "Dec"
    val fuelCost: Double = 0.0,
    val fuelQuantity: Double = 0.0,
    val distanceKm: Double = 0.0,
    val averageMileage: Double? = null,
    val totalExpense: Double = 0.0
)

data class ExpenseBreakdownItem(
    val category: ExpenseCategory,
    val amount: Double,
    val percentage: Double
)

data class ActivityItem(
    val id: String,
    val vehicleId: Long,
    val vehicleName: String,
    val type: ActivityType,
    val title: String,
    val subtitle: String,
    val amount: Double?,
    val odometerKm: Double?,
    val dateMillis: Long
)

enum class ActivityType {
    FUEL, ODOMETER, SERVICE, EXPENSE, TRIP
}

data class DashboardStats(
    val totalVehicles: Int = 0,
    val selectedVehicle: Vehicle? = null,
    val currentOdometerKm: Double = 0.0,
    val totalDistanceKm: Double = 0.0,
    val monthlyDistanceKm: Double = 0.0,
    val latestMileage: Double? = null,
    val overallMileage: Double? = null,
    val bestMileage: Double? = null,
    val lowestMileage: Double? = null,
    val mileageUnit: String = "KM/L",
    val quantityUnit: String = "L",
    val isWaitingForFullTank: Boolean = false,
    val pendingCycleDistanceKm: Double = 0.0,
    val pendingCycleFuel: Double = 0.0,
    val hasMixedFuelUnits: Boolean = false,
    val totalFuelCost: Double = 0.0,
    val totalMaintenanceCost: Double = 0.0,
    val totalOtherExpenseCost: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val fuelCostPerKm: Double? = null,
    val totalRunningCostPerKm: Double? = null,
    val monthlyMetrics: List<MonthlyMetric> = emptyList(),
    val mileageTrendPoints: List<Pair<String, Double>> = emptyList(),
    val expenseBreakdown: List<ExpenseBreakdownItem> = emptyList(),
    val recentActivity: List<ActivityItem> = emptyList(),
    val upcomingRemindersCount: Int = 0
)

data class ReportFilter(
    val vehicleId: Long? = null, // null = All vehicles
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null,
    val label: String = "All Time"
)

data class ReportData(
    val filter: ReportFilter,
    val vehicleName: String,
    val mileageUnit: String,
    val quantityUnit: String,
    val hasMixedFuelUnits: Boolean,
    // Fuel report
    val totalFuelQuantity: Double,
    val totalFuelCost: Double,
    val averageFuelPrice: Double?,
    val refillCount: Int,
    val fuelLogs: List<FuelLog>,
    // Mileage report
    val latestMileage: Double?,
    val overallMileage: Double?,
    val bestMileage: Double?,
    val lowestMileage: Double?,
    val completedCycles: List<MileageCycle>,
    val monthlyAverages: List<MonthlyMetric>,
    // Distance report
    val totalDistanceKm: Double,
    val vehicleDistances: List<Pair<String, Double>>,
    // Expense report
    val fuelExpenses: Double,
    val serviceExpenses: Double,
    val repairExpenses: Double,
    val otherExpenses: Double,
    val totalRunningCost: Double,
    val fuelCostPerKm: Double?,
    val runningCostPerKm: Double?,
    val expenseBreakdown: List<ExpenseBreakdownItem>,
    val serviceLogs: List<ServiceLog>,
    val expenseLogs: List<ExpenseLog>
)
