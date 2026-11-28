package com.meta.wearable.dat.externalsampleapps.cameraaccess

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.Documents
import com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.Privacy
import com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.SearchDocumentsTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday.CallControlTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday.DailyBriefingTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday.HearingBoost
import com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday.HearingBoostTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.food.LogMealTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.food.MealScanner
import com.meta.wearable.dat.externalsampleapps.cameraaccess.food.MealStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.sa.ExplainDocumentTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.sa.Grocery
import com.meta.wearable.dat.externalsampleapps.cameraaccess.sa.GroceryTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.AlertStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.Alerts
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.CameraFrame
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.LocationNudges
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTools
import java.io.File
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Runs the new voice tools inside the installed app and logs what each says (tag ToolSmoke). Everything a test
 * adds is removed again. Never sends texts (share_trip and SOS are not run).
 * Run: adb shell am instrument -w -e class ...ToolSmokeTest <pkg>.test/androidx.test.runner.AndroidJUnitRunner
 */
@RunWith(AndroidJUnit4::class)
class ToolSmokeTest {
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    @Before fun setUp() {
        SettingsManager.init(ctx)
        NativeTools.init(ctx)
        MealStore.init(ctx)
        AlertStore.init(ctx)
        Documents.init(ctx)
        LocationNudges.init(ctx)
    }

    private fun log(name: String, result: String) = Log.i("ToolSmoke", "$name → $result")

    @Test fun groceryRunningTotal(): Unit = runBlocking {
        val before = Grocery.items(ctx); val budget = Grocery.budget(ctx)
        try {
            Grocery.save(ctx, emptyList()); Grocery.setBudget(ctx, 0)
            val a = GroceryTool.execute(JSONObject().put("action", "add").put("name", "milk").put("price", 24.99))
            val b = GroceryTool.execute(JSONObject().put("action", "add").put("name", "bread").put("price", 18.50).put("quantity", 2))
            val budgetMsg = GroceryTool.execute(JSONObject().put("action", "budget").put("price", 70))
            val r = GroceryTool.execute(JSONObject().put("action", "remove").put("name", "bread"))
            val t = GroceryTool.execute(JSONObject().put("action", "total"))
            listOf(a, b, budgetMsg, r, t).forEach { log("grocery", it) }
            assertTrue(a, a.contains("R24.99"))
            assertTrue(b, b.contains("R61.99"))      // 24.99 + 2 × 18.50
            assertTrue(r, r.contains("R43.49"))
            assertTrue(t, t.contains("2 items"))
        } finally { Grocery.save(ctx, before); Grocery.setBudget(ctx, budget) }
    }

    @Test fun timerStartsShowsAndCancels() {
        val msg = Alerts.startTimer(ctx, 90, "smoke test")
        log("timer", msg)
        val item = AlertStore.items.value.lastOrNull { it.title == "Smoke test timer" }
        if (!Alerts.notificationsAllowed(ctx)) { assertTrue(msg, msg.contains("Notifications are off")); return }
        assertTrue("timer stored", item != null)
        assertEquals(90, item!!.totalSeconds)
        AlertStore.cancel(ctx, item.id)
        assertTrue(AlertStore.items.value.none { it.id == item.id })
        // Invalid input from the AI is refused, not scheduled.
        assertTrue(Alerts.startTimer(ctx, 0, null).contains("between 1 second and about 19 years"))
        assertTrue(Alerts.startTimer(ctx, com.meta.wearable.dat.externalsampleapps.cameraaccess.util.TimeSpan.MAX_SECONDS + 1, null).contains("about 19 years"))
    }

    /** "A timer to call Mom at 5": counts down to a clock time on the Timer screen (a TIMER, not a reminder). */
    @Test fun timerUntilAClockTime(): Unit = runBlocking {
        if (!Alerts.notificationsAllowed(ctx)) return@runBlocking
        val target = java.util.Calendar.getInstance().apply { add(java.util.Calendar.HOUR_OF_DAY, 2) }
        val msg = com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.TimerTool.execute(
            org.json.JSONObject().put("hour", target.get(java.util.Calendar.HOUR_OF_DAY))
                .put("minute", target.get(java.util.Calendar.MINUTE)).put("label", "smoke clock"),
        )
        log("timer until", msg)
        val item = AlertStore.items.value.lastOrNull { it.title == "Smoke clock timer" }
        assertTrue("timer stored: $msg", item != null)
        assertEquals(AlertStore.TIMER, item!!.kind)
        val left = item.atMillis - System.currentTimeMillis()
        assertTrue("about two hours left: $left ms", left in (2 * 3_600_000L - 120_000L)..(2 * 3_600_000L + 60_000L))
        AlertStore.cancel(ctx, item.id)
    }

    @Test fun documentsSearch(): Unit = runBlocking {
        val f = File(ctx.cacheDir, "geyser_manual.txt")
        f.writeText("Kwikot geyser manual. To reset the thermostat, switch off the isolator, wait 30 minutes, then press the red reset button under the cover plate. Normal setting is 60 degrees.")
        val added = Documents.import(ctx, Uri.fromFile(f))
        log("documents import", added)
        val id = Documents.docs.value.last().id
        try {
            val hit = SearchDocumentsTool.execute(JSONObject().put("query", "geyser reset button"))
            log("search_documents", hit)
            assertTrue(hit, hit.contains("red reset button"))
            val miss = SearchDocumentsTool.execute(JSONObject().put("query", "zebra crossing"))
            assertTrue(miss, miss.contains("Nothing"))
        } finally { Documents.delete(id); f.delete() }
    }

    @Test fun barcodeLookup(): Unit = runBlocking {
        // Coca-Cola 330 ml can, a common Open Food Facts entry.
        val r = MealScanner.fromBarcode("5449000000996")
        log("barcode", r.fold({ "${it.name} ${it.kcal} kcal (${it.comment})" }, { "error: ${it.message}" }))
        assertTrue(r.exceptionOrNull()?.message ?: "", r.isSuccess)
        assertTrue(r.getOrThrow().kcal in 1..400)
        assertTrue(MealScanner.fromBarcode("12ab").isFailure)
    }

    @Test fun logMealFromDescription(): Unit = runBlocking {
        val before = MealStore.meals.value.map { it.id }.toSet()
        val r = LogMealTool.execute(JSONObject().put("description", "two slices of brown toast with peanut butter"))
        log("log_meal", r)
        try {
            assertTrue(r, r.startsWith("Logged") || r.contains("online AI key"))
        } finally { MealStore.meals.value.filter { it.id !in before }.forEach { MealStore.delete(it.id) } }
    }

    @Test fun explainDocumentFromCamera(): Unit = runBlocking {
        // A stand-in camera picture of a rates bill.
        val bill = Bitmap.createBitmap(1200, 900, Bitmap.Config.ARGB_8888).also { b ->
            val c = Canvas(b); c.drawColor(Color.WHITE)
            val p = Paint().apply { color = Color.BLACK; textSize = 44f; isAntiAlias = true }
            listOf(
                "CITY OF JOHANNESBURG", "Consolidated account: rates, water, electricity", "Account number: 551 234 7788",
                "Account date: 15 November 2026", "Amount due: R1 245.60", "Due date: 15 December 2026",
                "Pay at any Pick n Pay, or EFT. Late payment: interest charged.",
            ).forEachIndexed { i, line -> c.drawText(line, 60f, 110f + i * 100f, p) }
        }
        val old = CameraFrame.provider
        CameraFrame.provider = { bill }
        try {
            val r = ExplainDocumentTool.execute(JSONObject().put("language", "isiZulu"))
            log("explain_document", r)
            assertTrue(r, r.contains("1 245") || r.contains("1245") || r.contains("online AI key"))
        } finally { CameraFrame.provider = old }
    }

    @Test fun dailyBriefing(): Unit = runBlocking {
        val r = DailyBriefingTool.execute(JSONObject())
        log("daily_briefing", r)
        assertTrue(r, r.contains("Calendar"))
    }

    /** "How are the markets": real quotes with figures, and the "Your day" card gets its rows (owner, 28 Nov). */
    @Test fun dailyBriefingMarketsHaveFigures(): Unit = runBlocking {
        val r = DailyBriefingTool.execute(JSONObject().put("markets", true))
        log("daily_briefing markets", r)
        assertTrue(r, r.contains("Markets (change since the last close): JSE All Share"))
        assertTrue(r, Regex("JSE All Share [0-9]{2,3},[0-9]{3}").containsMatchIn(r))
        com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.ToolCards.post("daily_briefing", r)
        val rows = com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.ToolCards.card.value?.rows.orEmpty()
        log("daily_briefing rows", rows.joinToString(" | ") { "${it.label}=${it.value} ${it.change}" })
        assertTrue(rows.toString(), rows.any { it.label == "JSE All Share" && it.section != null })
        com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.ToolCards.dismiss()
    }

    @Test fun callControlWithoutCall(): Unit = runBlocking {
        val r = CallControlTool.execute(JSONObject().put("action", "answer"))
        log("call_control", r)
        assertTrue(r, r.contains("no call") || r.contains("notification access"))
    }

    @Test fun hearingBoostNeedsHeadphones(): Unit = runBlocking {
        val r = HearingBoostTool.execute(JSONObject().put("action", "on"))
        log("hearing_boost", r)
        if (HearingBoost.hasPrivateOutput(ctx)) { assertTrue(r, r.contains("on")); HearingBoost.stop() }
        else assertTrue(r, r.contains("headphones"))
    }

    @Test fun blurLeavesFacelessPhotoAlone() {
        val plain = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.GRAY) }
        val out = Privacy.blurFaces(plain)
        log("blur", "same=${out === plain}")
        assertTrue(out === plain)
    }
}
