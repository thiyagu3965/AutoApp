package com.indiamileage.tracker.domain.usecase

import com.indiamileage.tracker.domain.mileage.MileageCalculationEngine
import com.indiamileage.tracker.domain.model.ActivityItem
import com.indiamileage.tracker.domain.model.ActivityType
import com.indiamileage.tracker.domain.model.DashboardStats
import com.indiamileage.tracker.domain.model.ExpenseBreakdownItem
import com.indiamileage.tracker.domain.model.ExpenseCategory
import com.indiamileage.tracker.domain.model.ExpenseLog
import com.indiamileage.tracker.domain.model.FuelLog
import com.indiamileage.tracker.domain.model.MileageCycle
import com.indiamileage.tracker.domain.model.MileageCycleStatus
import com.indiamileage.tracker.domain.model.MonthlyMetric
import com.indiamileage.tracker.domain.model.OdometerLog
import com.indiamileage.tracker.domain.model.Reminder
import com.indiamileage.tracker.domain.model.ReportData
import com.indiamileage.tracker.domain.model.ReportFilter
import com.indiamileage.tracker.domain.model.ServiceCategory
import com.indiamileage.tracker.domain.model.ServiceLog
import com.indiamileage.tracker.domain.model.TripLog
import com.indiamileage.tracker.domain.model.Vehicle
import com.indiamileage.tracker.domain.model.VehicleSummary
import com.indiamileage.tracker.utils.Formatters
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnalyticsUseCase @Inject constructor() {

    fun buildVehicleSummary(
        vehicle: Vehicle,
        fuelLogs: List<FuelLog>,
        odometerLogs: List<OdometerLog>,
        serviceLogs: List<ServiceLog>,
        expenseLogs: List<ExpenseLog>,
        mileageCycles: List<MileageCycle>
    ): VehicleSummary {
        val vFuel = fuelLogs.filter { it.vehicleId == vehicle.id }
        val vOdo = odometerLogs.filter { it.vehicleId == vehicle.id }
        val vService = serviceLogs.filter { it.vehicleId == vehicle.id }
        val vExpense = expenseLogs.filter {
            it.vehicleId == vehicle.id && it.linkedFuelLogId == null && it.linkedServiceLogId == null
        }

        val maxOdo = listOfNotNull(
            vehicle.openingOdometerKm,
            vFuel.maxOfOrNull { it.odometerKm },
            vOdo.maxOfOrNull { it.odometerKm },
            vService.maxOfOrNull { it.odometerKm }
        ).maxOrNull() ?: vehicle.openingOdometerKm

        val totalDistance = (maxOdo - vehicle.openingOdometerKm).coerceAtLeast(0.0)
        val summary = MileageCalculationEngine.summarize(vehicle.id, mileageCycles)

        val totalFuelQty = vFuel.sumOf { it.quantity }
        val totalFuelCost = vFuel.sumOf { it.totalAmount }
        val totalMaintenanceCost = vService.sumOf { it.totalCost }
        val totalOtherExpenseCost = vExpense.sumOf { it.amount }
        val totalExpenses = totalFuelCost + totalMaintenanceCost + totalOtherExpenseCost

        val fuelCostPerKm = if (totalDistance > 0.0) totalFuelCost / totalDistance else null
        val totalRunningCostPerKm = if (totalDistance > 0.0) totalExpenses / totalDistance else null
        val lastFuelPrice = vFuel.maxByOrNull { it.dateTimeMillis }?.pricePerUnit

        return VehicleSummary(
            vehicle = vehicle,
            currentOdometerKm = maxOdo,
            totalDistanceKm = totalDistance,
            latestMileage = summary.latestMileage,
            overallMileage = summary.overallMileage,
            bestMileage = summary.bestMileage,
            lowestMileage = summary.lowestMileage,
            isWaitingForFullTank = summary.activeIncompleteCycle != null,
            pendingCycleDistanceKm = summary.activeIncompleteCycle?.distanceKm ?: 0.0,
            pendingCycleFuel = summary.activeIncompleteCycle?.fuelConsumed ?: 0.0,
            totalFuelQuantity = totalFuelQty,
            totalFuelCost = totalFuelCost,
            totalMaintenanceCost = totalMaintenanceCost,
            totalOtherExpenseCost = totalOtherExpenseCost,
            totalExpenses = totalExpenses,
            fuelCostPerKm = fuelCostPerKm,
            totalRunningCostPerKm = totalRunningCostPerKm,
            lastFuelPrice = lastFuelPrice
        )
    }

    fun buildDashboardStats(
        vehicles: List<Vehicle>,
        selectedVehicleId: Long?,
        fuelLogs: List<FuelLog>,
        odometerLogs: List<OdometerLog>,
        serviceLogs: List<ServiceLog>,
        expenseLogs: List<ExpenseLog>,
        tripLogs: List<TripLog>,
        mileageCycles: List<MileageCycle>,
        reminders: List<Reminder>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DashboardStats {
        if (vehicles.isEmpty()) return DashboardStats()

        val selectedVehicle = selectedVehicleId?.let { id -> vehicles.firstOrNull { it.id == id } }
        val targetVehicles = if (selectedVehicle != null) listOf(selectedVehicle) else vehicles
        val targetIds = targetVehicles.map { it.id }.toSet()

        val vFuel = fuelLogs.filter { it.vehicleId in targetIds }
        val vOdo = odometerLogs.filter { it.vehicleId in targetIds }
        val vService = serviceLogs.filter { it.vehicleId in targetIds }
        val vExpense = expenseLogs.filter {
            it.vehicleId in targetIds && it.linkedFuelLogId == null && it.linkedServiceLogId == null
        }
        val vTrips = tripLogs.filter { it.vehicleId in targetIds }
        val vCycles = mileageCycles.filter { it.vehicleId in targetIds }

        val unitSet = targetVehicles.map { it.fuelType.mileageUnit }.toSet()
        val hasMixedUnits = selectedVehicle == null && unitSet.size > 1
        val displayMileageUnit = selectedVehicle?.fuelType?.mileageUnit
            ?: targetVehicles.firstOrNull()?.fuelType?.mileageUnit ?: "KM/L"
        val displayQuantityUnit = selectedVehicle?.fuelType?.quantityUnit
            ?: targetVehicles.firstOrNull()?.fuelType?.quantityUnit ?: "L"

        var totalDistance = 0.0
        var currentOdo = 0.0
        for (v in targetVehicles) {
            val maxV = listOfNotNull(
                v.openingOdometerKm,
                vFuel.filter { it.vehicleId == v.id }.maxOfOrNull { it.odometerKm },
                vOdo.filter { it.vehicleId == v.id }.maxOfOrNull { it.odometerKm },
                vService.filter { it.vehicleId == v.id }.maxOfOrNull { it.odometerKm }
            ).maxOrNull() ?: v.openingOdometerKm
            totalDistance += (maxV - v.openingOdometerKm).coerceAtLeast(0.0)
            if (selectedVehicle != null) currentOdo = maxV
        }
        if (selectedVehicle == null) {
            currentOdo = targetVehicles.maxOfOrNull { v ->
                listOfNotNull(
                    v.openingOdometerKm,
                    vFuel.filter { it.vehicleId == v.id }.maxOfOrNull { it.odometerKm },
                    vOdo.filter { it.vehicleId == v.id }.maxOfOrNull { it.odometerKm }
                ).maxOrNull() ?: v.openingOdometerKm
            } ?: 0.0
        }

        val completedCycles = vCycles.filter {
            it.status == MileageCycleStatus.COMPLETED && it.actualMileage != null && it.distanceKm > 0.0 && it.fuelConsumed > 0.0
        }.sortedWith(compareBy<MileageCycle> { it.endDateMillis ?: it.startDateMillis }.thenBy { it.endOdometerKm ?: 0.0 })

        val showMileage = !hasMixedUnits
        val latestMileage = if (showMileage) completedCycles.lastOrNull()?.actualMileage else null
        val totalCompDist = completedCycles.sumOf { it.distanceKm }
        val totalCompFuel = completedCycles.sumOf { it.fuelConsumed }
        val overallMileage = if (showMileage && totalCompFuel > 0.0) totalCompDist / totalCompFuel else null
        val bestMileage = if (showMileage) completedCycles.maxOfOrNull { it.actualMileage!! } else null
        val lowestMileage = if (showMileage) completedCycles.minOfOrNull { it.actualMileage!! } else null

        val activeIncomplete = if (selectedVehicle != null) {
            vCycles.lastOrNull { it.status == MileageCycleStatus.WAITING_FOR_NEXT_FULL_TANK }
        } else null

        val totalFuelCost = vFuel.sumOf { it.totalAmount }
        val totalMaintenanceCost = vService.sumOf { it.totalCost }
        val totalOtherExpenseCost = vExpense.sumOf { it.amount }
        val totalExpenses = totalFuelCost + totalMaintenanceCost + totalOtherExpenseCost

        val fuelCostPerKm = if (totalDistance > 0.0) totalFuelCost / totalDistance else null
        val totalRunningCostPerKm = if (totalDistance > 0.0) totalExpenses / totalDistance else null

        // Build last 6 months metrics
        val currentYm = YearMonth.now(zoneId)
        val months = (5 downTo 0).map { currentYm.minusMonths(it.toLong()) }
        val monthlyMetrics = months.map { ym ->
            val start = ym.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
            val end = ym.atEndOfMonth().atTime(23, 59, 59, 999_000_000).atZone(zoneId).toInstant().toEpochMilli()
            val mFuel = vFuel.filter { it.dateTimeMillis in start..end }
            val mService = vService.filter { it.serviceDateMillis in start..end }
            val mExp = vExpense.filter { it.dateMillis in start..end }
            val mCycles = completedCycles.filter { (it.endDateMillis ?: it.startDateMillis) in start..end }
            val mDist = computeMonthlyDistance(targetVehicles, fuelLogs, odometerLogs, serviceLogs, start, end)
            val mAvgMileage = if (showMileage && mCycles.isNotEmpty()) {
                val f = mCycles.sumOf { it.fuelConsumed }
                if (f > 0.0) mCycles.sumOf { it.distanceKm } / f else null
            } else null

            MonthlyMetric(
                yearMonth = ym.toString(),
                label = Formatters.formatShortMonth(start, zoneId),
                fuelCost = mFuel.sumOf { it.totalAmount },
                fuelQuantity = mFuel.sumOf { it.quantity },
                distanceKm = mDist,
                averageMileage = mAvgMileage,
                totalExpense = mFuel.sumOf { it.totalAmount } + mService.sumOf { it.totalCost } + mExp.sumOf { it.amount }
            )
        }

        val currentMonthDistance = monthlyMetrics.lastOrNull()?.distanceKm ?: 0.0

        val mileageTrendPoints = if (showMileage) {
            completedCycles.takeLast(12).map { cycle ->
                Formatters.formatDate(cycle.endDateMillis ?: cycle.startDateMillis, zoneId).substring(0, 5) to
                    (cycle.actualMileage ?: 0.0)
            }
        } else emptyList()

        val breakdown = buildExpenseBreakdown(vFuel, vService, vExpense)

        val vehicleMap = vehicles.associateBy { it.id }
        val activities = mutableListOf<ActivityItem>()
        vFuel.forEach {
            val v = vehicleMap[it.vehicleId] ?: return@forEach
            activities.add(
                ActivityItem(
                    id = "fuel_${it.id}",
                    vehicleId = it.vehicleId,
                    vehicleName = v.name,
                    type = ActivityType.FUEL,
                    title = if (it.isFullTank) "Fuel • Full tank" else "Fuel • Partial",
                    subtitle = "${Formatters.formatQuantity(it.quantity, v.fuelType.quantityUnit)} @ ${Formatters.formatCurrency(it.pricePerUnit)}/${v.fuelType.quantityUnit}",
                    amount = it.totalAmount,
                    odometerKm = it.odometerKm,
                    dateMillis = it.dateTimeMillis
                )
            )
        }
        vService.forEach {
            val v = vehicleMap[it.vehicleId] ?: return@forEach
            activities.add(
                ActivityItem(
                    id = "service_${it.id}",
                    vehicleId = it.vehicleId,
                    vehicleName = v.name,
                    type = ActivityType.SERVICE,
                    title = it.category.displayName,
                    subtitle = it.serviceCentre ?: "Maintenance record",
                    amount = it.totalCost,
                    odometerKm = it.odometerKm,
                    dateMillis = it.serviceDateMillis
                )
            )
        }
        vExpense.forEach {
            val v = vehicleMap[it.vehicleId] ?: return@forEach
            activities.add(
                ActivityItem(
                    id = "expense_${it.id}",
                    vehicleId = it.vehicleId,
                    vehicleName = v.name,
                    type = ActivityType.EXPENSE,
                    title = it.category.displayName,
                    subtitle = it.description,
                    amount = it.amount,
                    odometerKm = null,
                    dateMillis = it.dateMillis
                )
            )
        }
        vOdo.forEach {
            val v = vehicleMap[it.vehicleId] ?: return@forEach
            activities.add(
                ActivityItem(
                    id = "odo_${it.id}",
                    vehicleId = it.vehicleId,
                    vehicleName = v.name,
                    type = ActivityType.ODOMETER,
                    title = if (it.isCorrection) "Odometer correction" else "Odometer reading",
                    subtitle = "+${Formatters.formatDistance(it.distanceSincePreviousKm)}",
                    amount = null,
                    odometerKm = it.odometerKm,
                    dateMillis = it.dateTimeMillis
                )
            )
        }
        vTrips.forEach {
            val v = vehicleMap[it.vehicleId] ?: return@forEach
            activities.add(
                ActivityItem(
                    id = "trip_${it.id}",
                    vehicleId = it.vehicleId,
                    vehicleName = v.name,
                    type = ActivityType.TRIP,
                    title = "${it.startLocation} → ${it.destination}",
                    subtitle = "${Formatters.formatDistance(it.distanceKm)} (${if (it.isEstimatedMileage) "Est." else "Actual"})",
                    amount = it.totalTripCost,
                    odometerKm = null,
                    dateMillis = it.tripDateMillis
                )
            )
        }

        val upcomingCutoff = LocalDate.now(zoneId).plusDays(30).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val upcomingRemindersCount = reminders.count { r ->
            !r.isCompleted && r.isEnabled && (r.vehicleId in targetIds) && (
                (r.dueDateMillis != null && r.dueDateMillis <= upcomingCutoff) ||
                    (r.dueOdometerKm != null && r.dueOdometerKm <= currentOdo + 1000.0)
                )
        }

        return DashboardStats(
            totalVehicles = vehicles.size,
            selectedVehicle = selectedVehicle,
            currentOdometerKm = currentOdo,
            totalDistanceKm = totalDistance,
            monthlyDistanceKm = currentMonthDistance,
            latestMileage = latestMileage,
            overallMileage = overallMileage,
            bestMileage = bestMileage,
            lowestMileage = lowestMileage,
            mileageUnit = displayMileageUnit,
            quantityUnit = displayQuantityUnit,
            isWaitingForFullTank = activeIncomplete != null,
            pendingCycleDistanceKm = activeIncomplete?.distanceKm ?: 0.0,
            pendingCycleFuel = activeIncomplete?.fuelConsumed ?: 0.0,
            hasMixedFuelUnits = hasMixedUnits,
            totalFuelCost = totalFuelCost,
            totalMaintenanceCost = totalMaintenanceCost,
            totalOtherExpenseCost = totalOtherExpenseCost,
            totalExpenses = totalExpenses,
            fuelCostPerKm = fuelCostPerKm,
            totalRunningCostPerKm = totalRunningCostPerKm,
            monthlyMetrics = monthlyMetrics,
            mileageTrendPoints = mileageTrendPoints,
            expenseBreakdown = breakdown,
            recentActivity = activities.sortedByDescending { it.dateMillis }.take(8),
            upcomingRemindersCount = upcomingRemindersCount
        )
    }

    fun buildReport(
        filter: ReportFilter,
        vehicles: List<Vehicle>,
        fuelLogs: List<FuelLog>,
        odometerLogs: List<OdometerLog>,
        serviceLogs: List<ServiceLog>,
        expenseLogs: List<ExpenseLog>,
        mileageCycles: List<MileageCycle>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ReportData {
        val selectedVehicle = filter.vehicleId?.let { id -> vehicles.firstOrNull { it.id == id } }
        val targetVehicles = if (selectedVehicle != null) listOf(selectedVehicle) else vehicles
        val targetIds = targetVehicles.map { it.id }.toSet()

        val start = filter.startDateMillis ?: Long.MIN_VALUE
        val end = filter.endDateMillis ?: Long.MAX_VALUE

        val fFuel = fuelLogs.filter { it.vehicleId in targetIds && it.dateTimeMillis in start..end }
            .sortedByDescending { it.dateTimeMillis }
        val fService = serviceLogs.filter { it.vehicleId in targetIds && it.serviceDateMillis in start..end }
            .sortedByDescending { it.serviceDateMillis }
        val fExpense = expenseLogs.filter {
            it.vehicleId in targetIds &&
                it.linkedFuelLogId == null &&
                it.linkedServiceLogId == null &&
                it.dateMillis in start..end
        }.sortedByDescending { it.dateMillis }
        val fCycles = mileageCycles.filter {
            it.vehicleId in targetIds &&
                it.status == MileageCycleStatus.COMPLETED &&
                (it.endDateMillis ?: it.startDateMillis) in start..end &&
                it.actualMileage != null
        }.sortedBy { it.endDateMillis ?: it.startDateMillis }

        val unitSet = targetVehicles.map { it.fuelType.mileageUnit }.toSet()
        val hasMixedUnits = selectedVehicle == null && unitSet.size > 1
        val mileageUnit = selectedVehicle?.fuelType?.mileageUnit
            ?: targetVehicles.firstOrNull()?.fuelType?.mileageUnit ?: "KM/L"
        val quantityUnit = selectedVehicle?.fuelType?.quantityUnit
            ?: targetVehicles.firstOrNull()?.fuelType?.quantityUnit ?: "L"

        val totalFuelQty = fFuel.sumOf { it.quantity }
        val totalFuelCost = fFuel.sumOf { it.totalAmount }
        val avgPrice = if (totalFuelQty > 0.0) totalFuelCost / totalFuelQty else null

        val vehicleDistances = targetVehicles.map { v ->
            val d = if (filter.startDateMillis == null && filter.endDateMillis == null) {
                val maxOdo = listOfNotNull(
                    v.openingOdometerKm,
                    fuelLogs.filter { it.vehicleId == v.id }.maxOfOrNull { it.odometerKm },
                    odometerLogs.filter { it.vehicleId == v.id }.maxOfOrNull { it.odometerKm },
                    serviceLogs.filter { it.vehicleId == v.id }.maxOfOrNull { it.odometerKm }
                ).maxOrNull() ?: v.openingOdometerKm
                (maxOdo - v.openingOdometerKm).coerceAtLeast(0.0)
            } else {
                computeMonthlyDistance(listOf(v), fuelLogs, odometerLogs, serviceLogs, start, end)
            }
            v.name to d
        }
        val totalDistance = vehicleDistances.sumOf { it.second }

        val compDist = fCycles.sumOf { it.distanceKm }
        val compFuel = fCycles.sumOf { it.fuelConsumed }
        val overallMileage = if (!hasMixedUnits && compFuel > 0.0) compDist / compFuel else null
        val latestMileage = if (!hasMixedUnits) fCycles.lastOrNull()?.actualMileage else null
        val bestMileage = if (!hasMixedUnits) fCycles.maxOfOrNull { it.actualMileage!! } else null
        val lowestMileage = if (!hasMixedUnits) fCycles.minOfOrNull { it.actualMileage!! } else null

        val repairCost = fService.filter { it.category == ServiceCategory.REPAIRS }.sumOf { it.totalCost } +
            fExpense.filter { it.category == ExpenseCategory.REPAIR }.sumOf { it.amount }
        val serviceCost = fService.filter { it.category != ServiceCategory.REPAIRS }.sumOf { it.totalCost }
        val otherCost = fExpense.filter { it.category != ExpenseCategory.REPAIR }.sumOf { it.amount }
        val totalRunningCost = totalFuelCost + serviceCost + repairCost + otherCost

        val fuelCostPerKm = if (totalDistance > 0.0) totalFuelCost / totalDistance else null
        val runningCostPerKm = if (totalDistance > 0.0) totalRunningCost / totalDistance else null

        // Group monthly averages inside the filtered logs
        val monthKeys = (fFuel.map { Formatters.formatYearMonthKey(it.dateTimeMillis, zoneId) } +
            fCycles.map { Formatters.formatYearMonthKey(it.endDateMillis ?: it.startDateMillis, zoneId) } +
            fExpense.map { Formatters.formatYearMonthKey(it.dateMillis, zoneId) } +
            fService.map { Formatters.formatYearMonthKey(it.serviceDateMillis, zoneId) })
            .distinct()
            .sorted()

        val monthlyAverages = monthKeys.map { key ->
            val ym = YearMonth.parse(key)
            val ms = ym.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
            val me = ym.atEndOfMonth().atTime(23, 59, 59, 999_000_000).atZone(zoneId).toInstant().toEpochMilli()
            val mFuel = fFuel.filter { it.dateTimeMillis in ms..me }
            val mServ = fService.filter { it.serviceDateMillis in ms..me }
            val mExp = fExpense.filter { it.dateMillis in ms..me }
            val mCyc = fCycles.filter { (it.endDateMillis ?: it.startDateMillis) in ms..me }
            val mFuelSum = mCyc.sumOf { it.fuelConsumed }
            val mAvg = if (!hasMixedUnits && mFuelSum > 0.0) mCyc.sumOf { it.distanceKm } / mFuelSum else null
            MonthlyMetric(
                yearMonth = key,
                label = Formatters.formatMonthYear(ms, zoneId),
                fuelCost = mFuel.sumOf { it.totalAmount },
                fuelQuantity = mFuel.sumOf { it.quantity },
                distanceKm = computeMonthlyDistance(targetVehicles, fuelLogs, odometerLogs, serviceLogs, ms, me),
                averageMileage = mAvg,
                totalExpense = mFuel.sumOf { it.totalAmount } + mServ.sumOf { it.totalCost } + mExp.sumOf { it.amount }
            )
        }

        return ReportData(
            filter = filter,
            vehicleName = selectedVehicle?.name ?: "All Vehicles",
            mileageUnit = mileageUnit,
            quantityUnit = quantityUnit,
            hasMixedFuelUnits = hasMixedUnits,
            totalFuelQuantity = totalFuelQty,
            totalFuelCost = totalFuelCost,
            averageFuelPrice = avgPrice,
            refillCount = fFuel.size,
            fuelLogs = fFuel,
            latestMileage = latestMileage,
            overallMileage = overallMileage,
            bestMileage = bestMileage,
            lowestMileage = lowestMileage,
            completedCycles = fCycles,
            monthlyAverages = monthlyAverages,
            totalDistanceKm = totalDistance,
            vehicleDistances = vehicleDistances,
            fuelExpenses = totalFuelCost,
            serviceExpenses = serviceCost,
            repairExpenses = repairCost,
            otherExpenses = otherCost,
            totalRunningCost = totalRunningCost,
            fuelCostPerKm = fuelCostPerKm,
            runningCostPerKm = runningCostPerKm,
            expenseBreakdown = buildExpenseBreakdown(fFuel, fService, fExpense),
            serviceLogs = fService,
            expenseLogs = fExpense
        )
    }

    private fun computeMonthlyDistance(
        vehicles: List<Vehicle>,
        allFuel: List<FuelLog>,
        allOdo: List<OdometerLog>,
        allService: List<ServiceLog>,
        startMillis: Long,
        endMillis: Long
    ): Double {
        return vehicles.sumOf { v ->
            val readingsInWindow = mutableListOf<Double>()
            allFuel.filter { it.vehicleId == v.id && it.dateTimeMillis in startMillis..endMillis }
                .forEach { readingsInWindow.add(it.odometerKm) }
            allOdo.filter { it.vehicleId == v.id && it.dateTimeMillis in startMillis..endMillis }
                .forEach { readingsInWindow.add(it.odometerKm) }
            allService.filter { it.vehicleId == v.id && it.serviceDateMillis in startMillis..endMillis }
                .forEach { readingsInWindow.add(it.odometerKm) }

            if (readingsInWindow.isEmpty()) {
                0.0
            } else {
                val maxInWindow = readingsInWindow.maxOrNull() ?: 0.0
                val priorMax = listOfNotNull(
                    v.openingOdometerKm,
                    allFuel.filter { it.vehicleId == v.id && it.dateTimeMillis < startMillis }.maxOfOrNull { it.odometerKm },
                    allOdo.filter { it.vehicleId == v.id && it.dateTimeMillis < startMillis }.maxOfOrNull { it.odometerKm },
                    allService.filter { it.vehicleId == v.id && it.serviceDateMillis < startMillis }.maxOfOrNull { it.odometerKm }
                ).maxOrNull() ?: v.openingOdometerKm
                val minInWindow = readingsInWindow.minOrNull() ?: priorMax
                val baseline = if (priorMax <= maxInWindow) priorMax else minInWindow
                (maxInWindow - baseline).coerceAtLeast(0.0)
            }
        }
    }

    fun buildExpenseBreakdown(
        fuelLogs: List<FuelLog>,
        serviceLogs: List<ServiceLog>,
        expenseLogs: List<ExpenseLog>
    ): List<ExpenseBreakdownItem> {
        val totals = linkedMapOf<ExpenseCategory, Double>()
        val fuelTotal = fuelLogs.sumOf { it.totalAmount }
        if (fuelTotal > 0.0) totals[ExpenseCategory.FUEL] = fuelTotal

        serviceLogs.forEach { s ->
            val cat = if (s.category == ServiceCategory.REPAIRS) ExpenseCategory.REPAIR else ExpenseCategory.SERVICE
            totals[cat] = (totals[cat] ?: 0.0) + s.totalCost
        }

        expenseLogs.filter { it.linkedFuelLogId == null && it.linkedServiceLogId == null }.forEach { e ->
            totals[e.category] = (totals[e.category] ?: 0.0) + e.amount
        }

        val grandTotal = totals.values.sum()
        if (grandTotal <= 0.0) return emptyList()

        return totals.entries
            .filter { it.value > 0.0 }
            .sortedByDescending { it.value }
            .map { (cat, amt) ->
                ExpenseBreakdownItem(
                    category = cat,
                    amount = amt,
                    percentage = (amt / grandTotal) * 100.0
                )
            }
    }

    fun isDateInDaysAhead(dueMillis: Long?, days: Int, zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        if (dueMillis == null) return false
        val dueDate = Instant.ofEpochMilli(dueMillis).atZone(zoneId).toLocalDate()
        val cutoff = LocalDate.now(zoneId).plusDays(days.toLong())
        return !dueDate.isAfter(cutoff)
    }
}
