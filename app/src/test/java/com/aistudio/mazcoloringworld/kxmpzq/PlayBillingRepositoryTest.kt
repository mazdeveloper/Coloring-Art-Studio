package com.aistudio.mazcoloringworld.kxmpzq

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.Purchase
import com.aistudio.mazcoloringworld.kxmpzq.data.local.SettingsDataStore
import com.aistudio.mazcoloringworld.kxmpzq.data.models.PurchaseFlowState
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.PlayBillingRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlayBillingRepositoryTest {

    @Test
    fun `verified non-consumable purchase acknowledges, unlocks pack, deduplicates token, and persists across restart`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = SettingsDataStore(context)
        dataStore.setUnlockedPackSkus(emptySet())

        val scope1 = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val repo1 = PlayBillingRepository(context, dataStore, scope1)

        var ackCount = 0
        // 1. First purchase processing -> acknowledges and unlocks
        repo1.processPurchaseRecord(
            products = listOf("pack_space_adventure"),
            purchaseState = Purchase.PurchaseState.PURCHASED,
            purchaseToken = "tok_space_001",
            isAcknowledged = false,
            fallbackPackId = "space_adventure",
            acknowledgeAction = {
                ackCount += 1
                true
            }
        )

        assertEquals(1, ackCount)
        assertTrue("pack_space_adventure" in repo1.purchasedSkus.value)
        assertTrue(repo1.storePacks.value.first { it.id == "space_adventure" }.isUnlocked)
        assertTrue(repo1.purchaseState.value is PurchaseFlowState.Purchased)

        // 2. Duplicate callback for same already-acknowledged token must NOT fail or re-acknowledge
        repo1.processPurchaseRecord(
            products = listOf("pack_space_adventure"),
            purchaseState = Purchase.PurchaseState.PURCHASED,
            purchaseToken = "tok_space_001",
            isAcknowledged = true,
            fallbackPackId = "space_adventure",
            acknowledgeAction = {
                ackCount += 1
                true
            }
        )
        assertEquals(1, ackCount)
        scope1.cancel()

        // 3. Simulate app restart with a fresh PlayBillingRepository instance reading persisted DataStore
        val scope2 = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val repo2 = PlayBillingRepository(context, dataStore, scope2)
        delay(100)
        assertTrue("pack_space_adventure" in repo2.purchasedSkus.value)
        assertTrue(repo2.storePacks.value.first { it.id == "space_adventure" }.isUnlocked)
        scope2.cancel()
    }

    @Test
    fun `pending, cancelled, and failed billing responses never unlock packs`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = SettingsDataStore(context)
        dataStore.setUnlockedPackSkus(emptySet())

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val repo = PlayBillingRepository(context, dataStore, scope)

        // Pending purchase must NOT acknowledge or unlock
        var acknowledged = false
        repo.processPurchaseRecord(
            products = listOf("pack_happy_dinosaurs"),
            purchaseState = Purchase.PurchaseState.PENDING,
            purchaseToken = "tok_pending",
            isAcknowledged = false,
            fallbackPackId = "happy_dinosaurs",
            acknowledgeAction = {
                acknowledged = true
                true
            }
        )
        assertFalse(acknowledged)
        assertFalse("pack_happy_dinosaurs" in repo.purchasedSkus.value)
        assertTrue(repo.purchaseState.value is PurchaseFlowState.Pending)

        // User cancelled
        repo.onPurchasesUpdatedResult(
            responseCode = BillingClient.BillingResponseCode.USER_CANCELED,
            debugMessage = "Cancelled",
            purchases = null,
            fallbackPackId = "ocean_friends"
        )
        assertFalse("pack_ocean_friends" in repo.purchasedSkus.value)
        assertTrue(repo.purchaseState.value is PurchaseFlowState.Cancelled)

        // Service error
        repo.onPurchasesUpdatedResult(
            responseCode = BillingClient.BillingResponseCode.BILLING_UNAVAILABLE,
            debugMessage = "Unavailable",
            purchases = null,
            fallbackPackId = "ocean_friends"
        )
        assertFalse("pack_ocean_friends" in repo.purchasedSkus.value)
        assertTrue(repo.purchaseState.value is PurchaseFlowState.Error)
        scope.cancel()
    }
}
