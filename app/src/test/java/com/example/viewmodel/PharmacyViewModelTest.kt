package com.example.viewmodel

import com.example.BuildConfig
import com.example.data.catalog.PharmacyCatalog
import com.example.data.model.LiveAppConfig
import com.example.data.model.LiveCatalogProductOverride
import com.example.data.model.NotificationTarget
import com.example.data.model.PharmacyInventoryItem
import com.example.data.model.PharmacyStockStatus
import com.example.data.notifications.NotificationPreferencesReader
import com.example.data.repository.LocalAdminPharmacyRepository
import com.example.data.update.ApkDownloadController
import com.example.data.update.ApkInstallResult
import com.example.data.update.AppUpdateInfo
import com.example.data.update.AppUpdateState
import com.example.data.update.ReleaseCheckOutcome
import com.example.data.update.ReleaseLookup
import com.example.data.update.UpdatePreferencesReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PharmacyViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeUpdatePreferencesReader(
        initialRepo: String = ""
    ) : UpdatePreferencesReader {
        private val _repoSlug = MutableStateFlow(initialRepo)
        private val _dismissedTag = MutableStateFlow("")

        override val repoSlugFlow: Flow<String> = _repoSlug
        override val dismissedTagFlow: Flow<String> = _dismissedTag

        override suspend fun saveRepoSlug(rawInput: String) {
            _repoSlug.value = rawInput
        }

        override suspend fun dismissReleaseTag(tagName: String) {
            _dismissedTag.value = tagName
        }
    }

    private class FakeNotificationPreferencesReader : NotificationPreferencesReader {
        private val _readIds = MutableStateFlow<Set<String>>(emptySet())
        override val readIdsFlow: Flow<Set<String>> = _readIds

        override suspend fun markRead(notificationId: String) {
            _readIds.value = _readIds.value + notificationId
        }

        override suspend fun markAllRead(notificationIds: Collection<String>) {
            _readIds.value = _readIds.value + notificationIds
        }
    }

    @Test
    fun initialFlows_emitProfileAndSeededCart() = runTest(testDispatcher) {
        val viewModel = PharmacyViewModel(
            repository = LocalAdminPharmacyRepository(),
            currentUserId = "admin_session"
        )
        backgroundScope.launch { viewModel.profileState.collect {} }
        backgroundScope.launch { viewModel.cartState.collect {} }

        val profileState = viewModel.profileState.value
        val cartState = viewModel.cartState.value

        assertTrue(profileState is UiState.Success)
        assertEquals("ar", (profileState as UiState.Success).data?.language)
        assertTrue(cartState is UiState.Success)
        assertEquals(2, (cartState as UiState.Success).data.size)
    }

    @Test
    fun cartFavoriteAndLanguageActions_updateStateAndActionMessages() = runTest(testDispatcher) {
        val viewModel = PharmacyViewModel(
            repository = LocalAdminPharmacyRepository(),
            currentUserId = "admin_session"
        )
        backgroundScope.launch { viewModel.profileState.collect {} }
        backgroundScope.launch { viewModel.cartState.collect {} }
        backgroundScope.launch { viewModel.favoritesState.collect {} }

        val product = PharmacyCatalog.products.last()
        viewModel.toggleFavorite(product, currentlyFavorite = false)
        assertTrue((viewModel.favoritesState.value as UiState.Success).data.any { it.productId == product.id })
        assertTrue(viewModel.actionMessage.value?.isNotBlank() == true)

        viewModel.toggleLanguage("ar")
        assertEquals("en", (viewModel.profileState.value as UiState.Success).data?.language)

        viewModel.updateLocation("المعاريف - الدار البيضاء")
        assertEquals("المعاريف - الدار البيضاء", (viewModel.profileState.value as UiState.Success).data?.selectedLocation)
        assertTrue(viewModel.actionMessage.value?.contains("Maarif") == true)
    }

    @Test
    fun placeOrder_completesOrderAndClearsCart() = runTest(testDispatcher) {
        val viewModel = PharmacyViewModel(
            repository = LocalAdminPharmacyRepository(),
            currentUserId = "admin_session"
        )
        backgroundScope.launch { viewModel.cartState.collect {} }
        backgroundScope.launch { viewModel.ordersState.collect {} }

        val cart = (viewModel.cartState.value as UiState.Success).data
        var callbackInvoked = false
        viewModel.placeOrder(
            paymentMethod = "cash",
            cartItems = cart,
            deliveryLocation = "الموقع الحالي",
            cardLast4 = null,
            onSuccess = { callbackInvoked = true }
        )

        assertTrue(callbackInvoked)
        assertFalse(viewModel.isSubmittingOrder.value)
        assertEquals(1, (viewModel.ordersState.value as UiState.Success).data.size)
        assertTrue((viewModel.cartState.value as UiState.Success).data.isEmpty())
    }

    @Test
    fun updateChecks_handleValidationNoReleasesUpdateAvailableAndDismissal() = runTest(testDispatcher) {
        val prefs = FakeUpdatePreferencesReader(initialRepo = "")
        var nextOutcome: Result<ReleaseCheckOutcome> = Result.success(
            ReleaseCheckOutcome.NoReleasesYet("owner/app")
        )
        val releaseLookup = ReleaseLookup { _, _, _ -> nextOutcome }

        val viewModel = PharmacyViewModel(
            repository = LocalAdminPharmacyRepository(),
            currentUserId = "admin_session",
            updatePreferencesStore = prefs,
            releaseLookup = releaseLookup
        )

        viewModel.saveRepoAndCheckUpdates("bad_repo")
        assertTrue(viewModel.appUpdateState.value is AppUpdateState.Error)

        viewModel.saveRepoAndCheckUpdates("owner/app")
        assertEquals(AppUpdateState.NoReleasesYet("owner/app"), viewModel.appUpdateState.value)

        val updateInfo = AppUpdateInfo(
            tagName = "v9.9.9",
            versionName = "9.9.9",
            versionCode = 999,
            releaseNotes = "Release",
            apkDownloadUrl = "https://github.com/owner/app/releases/download/v9.9.9/app.apk",
            htmlReleaseUrl = "https://github.com/owner/app/releases/tag/v9.9.9"
        )
        nextOutcome = Result.success(ReleaseCheckOutcome.Found(info = updateInfo, isNewer = true))
        viewModel.checkForUpdates(manual = true)

        val available = viewModel.appUpdateState.value as AppUpdateState.UpdateAvailable
        assertEquals("v9.9.9", available.info.tagName)
        assertFalse(available.isDismissed)

        viewModel.dismissUpdateBanner("v9.9.9")
        assertTrue((viewModel.appUpdateState.value as AppUpdateState.UpdateAvailable).isDismissed)

        nextOutcome = Result.success(ReleaseCheckOutcome.Found(info = updateInfo, isNewer = false))
        viewModel.checkForUpdates(manual = true)
        assertEquals(
            AppUpdateState.UpToDate("v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"),
            viewModel.appUpdateState.value
        )
    }

    @Test
    fun notificationsOrdersAndSmartChat_updateUnreadOrderStageReorderAndReplies() = runTest(testDispatcher) {
        val notifStore = FakeNotificationPreferencesReader()
        val viewModel = PharmacyViewModel(
            repository = LocalAdminPharmacyRepository(),
            currentUserId = "admin_session",
            notificationPreferencesStore = notifStore
        )
        backgroundScope.launch { viewModel.notificationsState.collect {} }
        backgroundScope.launch { viewModel.unreadNotificationsCount.collect {} }
        backgroundScope.launch { viewModel.cartState.collect {} }
        backgroundScope.launch { viewModel.ordersState.collect {} }

        val initialUnread = viewModel.unreadNotificationsCount.value
        assertTrue(initialUnread >= 2)
        val firstUnreadId = viewModel.notificationsState.value.first { it.unread }.id
        viewModel.markNotificationRead(firstUnreadId)
        assertEquals(initialUnread - 1, viewModel.unreadNotificationsCount.value)

        viewModel.markAllNotificationsRead()
        assertEquals(0, viewModel.unreadNotificationsCount.value)

        val cart = (viewModel.cartState.value as UiState.Success).data
        var orderPlaced = false
        viewModel.placeOrder(
            paymentMethod = "cash",
            cartItems = cart,
            deliveryLocation = "الموقع الحالي",
            cardLast4 = null,
            deliveryAddress = "Rue Zero",
            contactPhone = "0600000001",
            onSuccess = { orderPlaced = true }
        )
        assertTrue(orderPlaced)
        assertTrue(viewModel.notificationsState.value.any { it.target == NotificationTarget.ORDERS && it.unread })

        val placedOrder = (viewModel.ordersState.value as UiState.Success).data.first()
        viewModel.updateOrderStatus(placedOrder.id, "preparing")
        assertEquals("preparing", (viewModel.ordersState.value as UiState.Success).data.first().status)

        var reorderDone = false
        viewModel.reorderOrder(placedOrder) { reorderDone = true }
        assertTrue(reorderDone)
        assertEquals(cart.size, (viewModel.cartState.value as UiState.Success).data.size)

        val pharmacyId = PharmacyCatalog.pharmacies.first().id
        backgroundScope.launch { viewModel.observePharmacyChat(pharmacyId).collect {} }
        viewModel.sendMessage(pharmacyId, "هل الدواء متوفر؟", "content://photo/1", "rx.jpg")
        assertTrue(viewModel.notificationsState.value.any { it.target == NotificationTarget.CHATS && it.unread })
    }

    @Test
    fun liveCatalogAndPharmacyInventory_guardRestockingAndReconcileOrderPrices() = runTest(testDispatcher) {
        val repo = LocalAdminPharmacyRepository()
        val viewModel = PharmacyViewModel(
            repository = repo,
            currentUserId = "admin_session"
        )
        backgroundScope.launch { viewModel.selectedPharmacy.collect {} }
        backgroundScope.launch { viewModel.resolvedOffersByProduct.collect {} }
        backgroundScope.launch { viewModel.cartState.collect {} }
        backgroundScope.launch { viewModel.ordersState.collect {} }
        runCurrent()

        viewModel.selectActivePharmacy("pharm_khouloud")
        runCurrent()
        assertEquals("pharm_khouloud", viewModel.selectedPharmacy.value.id)

        val vitac = PharmacyCatalog.products.first { it.id == "prod_vitac" }
        repo.setLocalInventoryOverride(
            PharmacyInventoryItem(
                pharmacyId = "pharm_khouloud",
                productId = vitac.id,
                stockStatus = "RESTOCKING",
                stockCount = 0
            )
        )
        assertEquals(PharmacyStockStatus.RESTOCKING, viewModel.offerFor(vitac.id).stockStatus)

        val initialCartSize = (viewModel.cartState.value as UiState.Success).data.size
        viewModel.addToCart(vitac, 1)
        advanceUntilIdle()
        assertEquals(initialCartSize, (viewModel.cartState.value as UiState.Success).data.size)
        assertTrue(viewModel.actionMessage.value?.isNotBlank() == true)

        val doliprane = PharmacyCatalog.products.first { it.id == "prod_doliprane" }
        repo.setLocalCatalogOverride(
            LiveCatalogProductOverride(
                productId = doliprane.id,
                priceMad = 15.00
            )
        )
        runCurrent()
        assertEquals(15.00, viewModel.offerFor(doliprane.id).effectivePriceMad, 0.01)

        val cartItems = (viewModel.cartState.value as UiState.Success).data
        val reconciled = viewModel.reconcileCartItems(cartItems)
        assertEquals(15.00, reconciled.first { it.productId == doliprane.id }.priceUsd, 0.01)

        var confirmed = false
        viewModel.placeOrder(
            paymentMethod = "cash",
            cartItems = cartItems,
            deliveryLocation = "الموقع الحالي",
            cardLast4 = null,
            onSuccess = { confirmed = true }
        )
        advanceUntilIdle()
        assertTrue(confirmed)
        val createdOrder = (viewModel.ordersState.value as UiState.Success).data.first()
        assertEquals("pharm_khouloud", createdOrder.pharmacyId)
    }

    @Test
    fun liveSyncAndInAppApkInstaller_transitionThroughDownloadPermissionAndInstall() = runTest(testDispatcher) {
        val repo = LocalAdminPharmacyRepository()
        var installOutcome: ApkInstallResult = ApkInstallResult.NeedsInstallPermission
        var settingsOpened = false
        val fakeApkController = object : ApkDownloadController {
            override suspend fun downloadApk(
                info: AppUpdateInfo,
                onProgress: (Int) -> Unit
            ): Result<String> {
                onProgress(50)
                onProgress(100)
                return Result.success("/cache/update.apk")
            }

            override fun installLocalApk(localApkPath: String): ApkInstallResult = installOutcome

            override fun openInstallPermissionSettings(): Boolean {
                settingsOpened = true
                return true
            }
        }

        val viewModel = PharmacyViewModel(
            repository = repo,
            currentUserId = "admin_session",
            apkDownloader = fakeApkController
        )
        backgroundScope.launch { viewModel.liveAppConfig.collect {} }
        runCurrent()

        repo.setLocalLiveAppConfig(
            LiveAppConfig(
                latestVersionCode = BuildConfig.VERSION_CODE + 10,
                latestVersionName = "9.0.0",
                apkDownloadUrl = "https://example.com/saydaliyati.apk",
                catalogVersion = 4L
            )
        )

        val available = viewModel.appUpdateState.value as AppUpdateState.UpdateAvailable
        assertEquals(BuildConfig.VERSION_CODE + 10, available.info.versionCode)

        viewModel.downloadAndInstallUpdate(available.info)
        assertTrue(viewModel.appUpdateState.value is AppUpdateState.InstallPermissionRequired)

        viewModel.openInstallPermissionSettings()
        assertTrue(settingsOpened)

        installOutcome = ApkInstallResult.LaunchedInstaller
        viewModel.retryPendingInstall()
        assertTrue(viewModel.appUpdateState.value is AppUpdateState.ReadyToInstall)

        viewModel.syncLiveCatalogNow()
        assertFalse(viewModel.isSyncingCatalog.value)
        assertTrue((viewModel.lastSyncTimestampMillis.value ?: 0L) > 0L)
        assertTrue(viewModel.actionMessage.value?.contains("v4") == true)
    }

    @Test
    fun userCoordinates_updatesAndSelectsClosestPharmacyForFasterDelivery() = runTest(testDispatcher) {
        val viewModel = PharmacyViewModel(
            repository = LocalAdminPharmacyRepository(),
            currentUserId = "admin_session"
        )
        backgroundScope.launch { viewModel.selectedPharmacy.collect {} }
        runCurrent()

        // Near Centre Ville (Pharmacie Univers Santé: 33.5898, -7.6145)
        viewModel.updateUserCoordinates(33.5897, -7.6144)
        assertEquals(33.5897 to -7.6144, viewModel.userCoordinates.value)

        val chosen = viewModel.selectClosestPharmacyForFasterDelivery()
        runCurrent()
        assertEquals("pharm_univers_sante", chosen.id)
        assertEquals("pharm_univers_sante", viewModel.selectedPharmacy.value.id)
        assertTrue(viewModel.actionMessage.value?.contains("15") == true)
    }
}

