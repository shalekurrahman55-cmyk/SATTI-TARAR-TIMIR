package com.example.util

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.local.entity.*
import org.json.JSONArray
import org.json.JSONObject

object ExportHelper {

    fun printHtmlAsPdf(context: Context, jobName: String, title: String, htmlBody: String) {
        val fullHtml = """
            <!DOCTYPE html>
            <html lang="bn">
            <head>
              <meta charset="UTF-8" />
              <style>
                body { font-family: sans-serif; color: #132219; margin: 24px; }
                .header { border-bottom: 2px solid #16834A; padding-bottom: 12px; margin-bottom: 16px; }
                .title { font-size: 20px; font-weight: bold; color: #105C38; }
                .subtitle { font-size: 13px; color: #4B6154; margin-top: 4px; }
                table { width: 100%; border-collapse: collapse; margin-top: 12px; font-size: 12px; }
                th { background: #16834A; color: #FFFFFF; padding: 8px; text-align: left; }
                td { border: 1px solid #D5E8DC; padding: 7px; }
                tr:nth-child(even) td { background: #EAF7EF; }
                .summary { margin-top: 16px; padding: 12px; background: #EAF7EF; border-radius: 8px; }
                .footer { margin-top: 24px; font-size: 11px; color: #4B6154; text-align: right; }
              </style>
            </head>
            <body>
              <div class="header">
                <div class="title">সাতটি তারার তিমির (Satti Tarar Timir)</div>
                <div class="subtitle">$title</div>
              </div>
              $htmlBody
              <div class="footer">Printed from Satti Tarar Timir Smart Building System (Asia/Dhaka)</div>
            </body>
            </html>
        """.trimIndent()

        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                val printAdapter = webView.createPrintDocumentAdapter(jobName)
                printManager?.print(
                    jobName,
                    printAdapter,
                    PrintAttributes.Builder().build()
                )
            }
        }
        webView.loadDataWithBaseURL(null, fullHtml, "text/html", "UTF-8", null)
    }

    fun buildCsv(headers: List<String>, rows: List<List<String>>): String {
        val sb = StringBuilder()
        // UTF-8 BOM so Excel opens Bangla characters cleanly
        sb.append('\uFEFF')
        sb.append(headers.joinToString(",") { escapeCsv(it) }).append('\n')
        for (row in rows) {
            sb.append(row.joinToString(",") { escapeCsv(it) }).append('\n')
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return "\"$clean\""
    }

    fun buildBackupJson(
        settings: BuildingSettingsEntity,
        floors: List<FloorEntity>,
        apartments: List<ApartmentEntity>,
        gasReadings: List<GasReadingEntity>,
        descoReadings: List<DescoReadingEntity>,
        serviceCharges: List<ServiceChargeEntity>,
        staff: List<StaffEntity>,
        salaryRecords: List<SalaryRecordEntity>,
        fuelPurchases: List<FuelPurchaseEntity>,
        fuelConsumptions: List<FuelConsumptionEntity>,
        generatorMaintenance: List<GeneratorMaintenanceEntity>,
        lifts: List<LiftRecordEntity>,
        liftServices: List<LiftServiceEntity>,
        transactions: List<TransactionEntity>,
        openingBalances: List<OpeningBalanceEntity>,
        calendarEvents: List<CalendarEventEntity>,
        notices: List<BuildingNoticeEntity>
    ): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        root.put("settings", JSONObject().apply {
            put("buildingNameBn", settings.buildingNameBn)
            put("buildingNameEn", settings.buildingNameEn)
            put("address", settings.address)
            put("mapsUrl", settings.mapsUrl)
            put("calendarStartYear", settings.calendarStartYear)
            put("calendarEndYear", settings.calendarEndYear)
            put("financialYearStartMonth", settings.financialYearStartMonth)
            put("gasNotifyDay", settings.gasNotifyDay)
            put("descoNotifyDay", settings.descoNotifyDay)
            put("serviceChargeNotifyDay", settings.serviceChargeNotifyDay)
            put("salaryNotifyDay", settings.salaryNotifyDay)
            put("lowFuelThresholdLiters", settings.lowFuelThresholdLiters)
            put("liftReminderDaysBefore", settings.liftReminderDaysBefore)
        })

        root.put("floors", JSONArray().apply {
            floors.forEach {
                put(JSONObject().apply {
                    put("id", it.id)
                    put("floorNumber", it.floorNumber)
                    put("floorName", it.floorName)
                    put("notes", it.notes)
                })
            }
        })

        root.put("apartments", JSONArray().apply {
            apartments.forEach {
                put(JSONObject().apply {
                    put("id", it.id)
                    put("floorId", it.floorId)
                    put("floorNumber", it.floorNumber)
                    put("apartmentNumber", it.apartmentNumber)
                    put("sizeSqFt", it.sizeSqFt)
                    put("status", it.status.name)
                    put("tenantFullName", it.tenantFullName)
                    put("phoneNumber", it.phoneNumber)
                    put("altPhoneNumber", it.altPhoneNumber)
                    put("familyMembersCount", it.familyMembersCount)
                    put("moveInDate", it.moveInDate)
                    put("moveOutDate", it.moveOutDate)
                    put("gasMeterNumber", it.gasMeterNumber)
                    put("descoMeterNumber", it.descoMeterNumber)
                    put("defaultServiceCharge", it.defaultServiceCharge)
                    put("notes", it.notes)
                })
            }
        })

        root.put("gasReadings", JSONArray().apply {
            gasReadings.forEach {
                put(JSONObject().apply {
                    put("floorNumber", it.floorNumber)
                    put("apartmentId", it.apartmentId)
                    put("apartmentNumber", it.apartmentNumber)
                    put("gasMeterNumber", it.gasMeterNumber)
                    put("month", it.month)
                    put("year", it.year)
                    put("openingReading", it.openingReading)
                    put("closingReading", it.closingReading)
                    put("consumption", it.consumption)
                    put("ratePerUnit", it.ratePerUnit)
                    put("totalCost", it.totalCost)
                    put("updateDateMillis", it.updateDateMillis)
                    put("updatedBy", it.updatedBy)
                    put("remarks", it.remarks)
                })
            }
        })

        root.put("descoReadings", JSONArray().apply {
            descoReadings.forEach {
                put(JSONObject().apply {
                    put("floorNumber", it.floorNumber)
                    put("apartmentId", it.apartmentId)
                    put("apartmentNumber", it.apartmentNumber)
                    put("descoMeterNumber", it.descoMeterNumber)
                    put("month", it.month)
                    put("year", it.year)
                    put("openingReading", it.openingReading)
                    put("closingReading", it.closingReading)
                    put("consumption", it.consumption)
                    put("electricityBill", it.electricityBill)
                    put("paymentStatus", it.paymentStatus.name)
                    put("remarks", it.remarks)
                    put("updateDateMillis", it.updateDateMillis)
                    put("updatedBy", it.updatedBy)
                })
            }
        })

        root.put("serviceCharges", JSONArray().apply {
            serviceCharges.forEach {
                put(JSONObject().apply {
                    put("apartmentId", it.apartmentId)
                    put("floorNumber", it.floorNumber)
                    put("apartmentNumber", it.apartmentNumber)
                    put("tenantName", it.tenantName)
                    put("month", it.month)
                    put("year", it.year)
                    put("monthlyCharge", it.monthlyCharge)
                    put("additionalCharges", it.additionalCharges)
                    put("discount", it.discount)
                    put("totalDue", it.totalDue)
                    put("amountPaid", it.amountPaid)
                    put("dueAmount", it.dueAmount)
                    put("paymentMethod", it.paymentMethod)
                    put("paymentStatus", it.paymentStatus.name)
                    put("transactionRef", it.transactionRef)
                    put("remarks", it.remarks)
                })
            }
        })

        root.put("staff", JSONArray().apply {
            staff.forEach {
                put(JSONObject().apply {
                    put("id", it.id)
                    put("fullName", it.fullName)
                    put("phoneNumber", it.phoneNumber)
                    put("designation", it.designation)
                    put("category", it.category.name)
                    put("joiningDate", it.joiningDate)
                    put("monthlySalary", it.monthlySalary)
                    put("isActive", it.isActive)
                    put("notes", it.notes)
                })
            }
        })

        root.put("salaryRecords", JSONArray().apply {
            salaryRecords.forEach {
                put(JSONObject().apply {
                    put("staffId", it.staffId)
                    put("staffName", it.staffName)
                    put("designation", it.designation)
                    put("category", it.category.name)
                    put("month", it.month)
                    put("year", it.year)
                    put("basicSalary", it.basicSalary)
                    put("bonus", it.bonus)
                    put("deduction", it.deduction)
                    put("totalPayable", it.totalPayable)
                    put("amountPaid", it.amountPaid)
                    put("paymentMethod", it.paymentMethod)
                    put("paymentStatus", it.paymentStatus.name)
                    put("remarks", it.remarks)
                })
            }
        })

        root.put("fuelPurchases", JSONArray().apply {
            fuelPurchases.forEach {
                put(JSONObject().apply {
                    put("dateMillis", it.dateMillis)
                    put("month", it.month)
                    put("year", it.year)
                    put("fuelType", it.fuelType)
                    put("quantityLiters", it.quantityLiters)
                    put("pricePerLiter", it.pricePerLiter)
                    put("totalCost", it.totalCost)
                    put("supplierName", it.supplierName)
                    put("invoiceNumber", it.invoiceNumber)
                    put("notes", it.notes)
                })
            }
        })

        root.put("fuelConsumptions", JSONArray().apply {
            fuelConsumptions.forEach {
                put(JSONObject().apply {
                    put("dateMillis", it.dateMillis)
                    put("month", it.month)
                    put("year", it.year)
                    put("openingBalance", it.openingBalance)
                    put("fuelAdded", it.fuelAdded)
                    put("fuelConsumed", it.fuelConsumed)
                    put("closingBalance", it.closingBalance)
                    put("runningHours", it.runningHours)
                    put("isAuthorizedCorrection", it.isAuthorizedCorrection)
                    put("notes", it.notes)
                })
            }
        })

        root.put("generatorMaintenance", JSONArray().apply {
            generatorMaintenance.forEach {
                put(JSONObject().apply {
                    put("maintenanceDateMillis", it.maintenanceDateMillis)
                    put("maintenanceType", it.maintenanceType)
                    put("serviceProvider", it.serviceProvider)
                    put("totalCost", it.totalCost)
                    put("nextMaintenanceDateMillis", it.nextMaintenanceDateMillis ?: 0L)
                    put("remarks", it.remarks)
                })
            }
        })

        root.put("lifts", JSONArray().apply {
            lifts.forEach {
                put(JSONObject().apply {
                    put("id", it.id)
                    put("liftName", it.liftName)
                    put("serviceCompany", it.serviceCompany)
                    put("technicianName", it.technicianName)
                    put("contactNumber", it.contactNumber)
                    put("warrantyDetails", it.warrantyDetails)
                    put("remarks", it.remarks)
                })
            }
        })

        root.put("liftServices", JSONArray().apply {
            liftServices.forEach {
                put(JSONObject().apply {
                    put("liftId", it.liftId)
                    put("liftName", it.liftName)
                    put("serviceCompany", it.serviceCompany)
                    put("technicianName", it.technicianName)
                    put("contactNumber", it.contactNumber)
                    put("lastServiceDateMillis", it.lastServiceDateMillis)
                    put("nextServiceDateMillis", it.nextServiceDateMillis)
                    put("serviceType", it.serviceType)
                    put("serviceCost", it.serviceCost)
                    put("partsReplaced", it.partsReplaced)
                    put("maintenanceDetails", it.maintenanceDetails)
                    put("warrantyDetails", it.warrantyDetails)
                    put("remarks", it.remarks)
                })
            }
        })

        root.put("transactions", JSONArray().apply {
            transactions.forEach {
                put(JSONObject().apply {
                    put("transactionCode", it.transactionCode)
                    put("dateMillis", it.dateMillis)
                    put("month", it.month)
                    put("year", it.year)
                    put("type", it.type.name)
                    put("category", it.category)
                    put("description", it.description)
                    put("amount", it.amount)
                    put("paymentMethod", it.paymentMethod)
                    put("enteredBy", it.enteredBy)
                    put("remarks", it.remarks)
                    put("sourceRefKey", it.sourceRefKey)
                })
            }
        })

        root.put("openingBalances", JSONArray().apply {
            openingBalances.forEach {
                put(JSONObject().apply {
                    put("periodKey", it.periodKey)
                    put("month", it.month)
                    put("year", it.year)
                    put("openingBalance", it.openingBalance)
                    put("enteredBy", it.enteredBy)
                })
            }
        })

        root.put("calendarEvents", JSONArray().apply {
            calendarEvents.forEach {
                put(JSONObject().apply {
                    put("title", it.title)
                    put("description", it.description)
                    put("eventDateMillis", it.eventDateMillis)
                    put("month", it.month)
                    put("year", it.year)
                    put("eventType", it.eventType.name)
                    put("reminderEnabled", it.reminderEnabled)
                    put("createdBy", it.createdBy)
                })
            }
        })

        root.put("notices", JSONArray().apply {
            notices.forEach {
                put(JSONObject().apply {
                    put("title", it.title)
                    put("content", it.content)
                    put("priority", it.priority.name)
                    put("publishedBy", it.publishedBy)
                    put("publishedDateMillis", it.publishedDateMillis)
                })
            }
        })

        return root.toString(2)
    }
}
