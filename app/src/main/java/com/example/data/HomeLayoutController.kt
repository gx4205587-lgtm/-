package com.example.data

import com.example.model.AdminHomeLayoutPolicy
import com.example.model.AdminSection
import com.example.model.HomeColorPalettes
import com.example.model.HomeLayoutConfig
import com.example.model.HomeLayoutDefaults
import com.example.model.HomeLayoutJson
import com.example.model.HomeLayoutTemplateDoc
import com.example.model.HomeLayoutTemplateKey
import com.example.model.HomeTileKey
import com.example.model.HomeTileSize
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Unified controller for per-user & guest Home Layout customization, live draft preview,
 * undo/restore previous snapshot, guest-to-account upgrade import, optional Cloud Firestore sync,
 * and Admin layout policy management (`home_layout_policy/global`).
 */
class HomeLayoutController(
    private val prefsStore: AppPreferencesStore,
    private val scope: CoroutineScope,
    private val currentUserId: String,
    private val isGuest: Boolean,
    private val db: FirebaseFirestore? = null,
    private val auth: FirebaseAuth = Firebase.auth,
    private val onToast: (String) -> Unit = {}
) {
    private val _policy = MutableStateFlow(AdminHomeLayoutPolicy())
    val policy: StateFlow<AdminHomeLayoutPolicy> = _policy.asStateFlow()

    private val _savedConfig = MutableStateFlow(HomeLayoutDefaults.forTemplate(HomeLayoutTemplateKey.LUXURY_ISLAMIC))
    val savedConfig: StateFlow<HomeLayoutConfig> = _savedConfig.asStateFlow()

    private val _draftConfig = MutableStateFlow<HomeLayoutConfig?>(null)
    val draftConfig: StateFlow<HomeLayoutConfig?> = _draftConfig.asStateFlow()

    private val _activeConfig = MutableStateFlow(_savedConfig.value)
    val activeConfig: StateFlow<HomeLayoutConfig> = _activeConfig.asStateFlow()

    private val _previousConfig = MutableStateFlow<HomeLayoutConfig?>(null)
    val previousConfig: StateFlow<HomeLayoutConfig?> = _previousConfig.asStateFlow()

    private val _cloudSyncEnabled = MutableStateFlow(true)
    val cloudSyncEnabled: StateFlow<Boolean> = _cloudSyncEnabled.asStateFlow()

    private val _pendingGuestImport = MutableStateFlow<HomeLayoutConfig?>(null)
    val pendingGuestImport: StateFlow<HomeLayoutConfig?> = _pendingGuestImport.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private var listenerJobs = mutableListOf<Job>()

    init {
        loadInitialState()
    }

    private fun refreshEffectiveActive() {
        val base = _draftConfig.value ?: _savedConfig.value
        _activeConfig.value = _policy.value.enforcedOn(base)
    }

    private fun loadInitialState() {
        scope.launch {
            val cachedPolicy = HomeLayoutJson.decodePolicy(prefsStore.cachedHomeLayoutPolicyFlow.first())
            if (cachedPolicy != null) {
                _policy.value = cachedPolicy
            }

            if (isGuest) {
                val guestJson = prefsStore.guestHomeLayoutFlow().first()
                val prevJson = prefsStore.guestHomeLayoutPrevFlow().first()
                val decoded = HomeLayoutJson.decodeConfig(guestJson)
                    ?: _policy.value.defaultForNewVisitor()
                _savedConfig.value = _policy.value.enforcedOn(decoded)
                _previousConfig.value = HomeLayoutJson.decodeConfig(prevJson)
                _cloudSyncEnabled.value = false
                refreshEffectiveActive()
            } else {
                val syncOn = prefsStore.userHomeLayoutCloudSyncFlow(currentUserId).first()
                _cloudSyncEnabled.value = syncOn
                val userJson = prefsStore.userHomeLayoutFlow(currentUserId).first()
                val prevJson = prefsStore.userHomeLayoutPrevFlow(currentUserId).first()
                val localUserConfig = HomeLayoutJson.decodeConfig(userJson)
                _savedConfig.value = _policy.value.enforcedOn(
                    localUserConfig ?: _policy.value.defaultForNewVisitor()
                )
                _previousConfig.value = HomeLayoutJson.decodeConfig(prevJson)
                refreshEffectiveActive()

                // Offer to import guest customization if user has one and hasn't handled it yet
                val importHandled = prefsStore.guestLayoutImportHandledFlow(currentUserId).first()
                if (!importHandled) {
                    val guestCfg = HomeLayoutJson.decodeConfig(prefsStore.guestHomeLayoutFlow().first())
                    val defaultCfg = _policy.value.defaultForNewVisitor()
                    if (guestCfg != null && guestCfg.isMeaningfullyDifferentFrom(defaultCfg) && localUserConfig == null) {
                        _pendingGuestImport.value = guestCfg
                    }
                }

                startCloudListeners()
            }
        }
    }

    private fun startCloudListeners() {
        val firestore = db ?: return
        if (isGuest || currentUserId.isBlank()) return
        stopCloudListeners()

        // 1. Observe global Admin Home Layout policy
        listenerJobs += scope.launch {
            firestore.collection("home_layout_policy").document("global")
                .snapshots()
                .catch { e ->
                    if (e is CancellationException) throw e
                    if (e is FirebaseFirestoreException) {
                        handleFirestoreError(e, OperationType.GET, "home_layout_policy/global")
                    }
                }
                .collect { snap ->
                    val json = snap.getString("policyJson").orEmpty()
                    val remotePolicy = HomeLayoutJson.decodePolicy(json)
                    if (remotePolicy != null) {
                        _policy.value = remotePolicy
                        prefsStore.saveCachedHomeLayoutPolicyJson(json)
                        refreshEffectiveActive()
                    }
                }
        }

        // 2. Observe current user's own home layout doc (strictly isolated under users/{uid}/home_layout/current)
        listenerJobs += scope.launch {
            firestore.collection("users").document(currentUserId)
                .collection("home_layout").document("current")
                .snapshots()
                .catch { e ->
                    if (e is CancellationException) throw e
                    if (e is FirebaseFirestoreException) {
                        handleFirestoreError(e, OperationType.GET, "users/$currentUserId/home_layout/current")
                    }
                }
                .collect { snap ->
                    if (!_cloudSyncEnabled.value) return@collect
                    val remoteJson = snap.getString("configJson").orEmpty()
                    val remoteUpdatedAt = snap.getLong("clientUpdatedAtMs") ?: 0L
                    val remoteCfg = HomeLayoutJson.decodeConfig(remoteJson) ?: return@collect
                    if (remoteUpdatedAt > _savedConfig.value.updatedAtMs) {
                        val prevJson = HomeLayoutJson.encodeConfig(_savedConfig.value)
                        _previousConfig.value = _savedConfig.value
                        _savedConfig.value = _policy.value.enforcedOn(remoteCfg)
                        prefsStore.saveUserHomeLayoutJson(currentUserId, remoteJson, prevJson)
                        refreshEffectiveActive()
                    }
                }
        }
    }

    private fun stopCloudListeners() {
        listenerJobs.forEach { it.cancel() }
        listenerJobs.clear()
    }

    fun cleanup() {
        stopCloudListeners()
    }

    // ---- Draft & Live Preview Editing ----

    fun beginEditing() {
        if (_draftConfig.value == null) {
            _draftConfig.value = _savedConfig.value.sanitized()
            refreshEffectiveActive()
        }
    }

    fun updateDraft(transform: (HomeLayoutConfig) -> HomeLayoutConfig) {
        val current = _draftConfig.value ?: _savedConfig.value
        val updated = _policy.value.enforcedOn(transform(current))
        _draftConfig.value = updated
        refreshEffectiveActive()
    }

    fun applyTemplateToDraft(templateKey: HomeLayoutTemplateKey) {
        val base = HomeLayoutDefaults.forTemplate(templateKey)
        updateDraft { prev ->
            base.copy(
                colorPaletteKey = if (_policy.value.allowColorCustomization) base.colorPaletteKey else prev.colorPaletteKey,
                fontScale = if (_policy.value.allowFontCustomization) base.fontScale else prev.fontScale,
                backgroundStyle = if (_policy.value.allowBackgroundCustomization) base.backgroundStyle else prev.backgroundStyle,
                updatedAtMs = System.currentTimeMillis()
            )
        }
    }

    fun applyCustomTemplateToDraft(template: HomeLayoutTemplateDoc) {
        val parsed = HomeLayoutJson.decodeConfig(template.configJson) ?: return
        updateDraft {
            parsed.copy(
                templateKey = template.id.ifBlank { HomeLayoutTemplateKey.CUSTOM.id },
                updatedAtMs = System.currentTimeMillis()
            )
        }
    }

    fun toggleDraftTileVisibility(key: HomeTileKey) {
        if (key.id in _policy.value.mandatoryTileKeys) return
        if (key.id !in _policy.value.customizableTileKeys) return
        updateDraft { cfg ->
            cfg.copy(
                templateKey = HomeLayoutTemplateKey.CUSTOM.id,
                tiles = cfg.tiles.map { t ->
                    if (t.key == key.id) t.copy(visible = !t.visible) else t
                }
            )
        }
    }

    fun setDraftTileSize(key: HomeTileKey, size: HomeTileSize) {
        if (key.id !in _policy.value.customizableTileKeys) return
        updateDraft { cfg ->
            cfg.copy(
                templateKey = HomeLayoutTemplateKey.CUSTOM.id,
                tiles = cfg.tiles.map { t ->
                    if (t.key == key.id) t.copy(size = size.id) else t
                }
            )
        }
    }

    fun moveDraftTile(key: HomeTileKey, delta: Int) {
        if (!_policy.value.allowReorder) return
        updateDraft { cfg ->
            val mutable = cfg.tiles.sortedBy { it.order }.toMutableList()
            val idx = mutable.indexOfFirst { it.key == key.id }
            if (idx == -1) return@updateDraft cfg
            val targetIdx = (idx + delta).coerceIn(0, mutable.lastIndex)
            if (idx == targetIdx) return@updateDraft cfg
            val moved = mutable.removeAt(idx)
            mutable.add(targetIdx, moved)
            cfg.copy(
                templateKey = HomeLayoutTemplateKey.CUSTOM.id,
                tiles = mutable.mapIndexed { i, item -> item.copy(order = i) }
            )
        }
    }

    fun reorderDraftTile(fromKey: String, toKey: String) {
        if (!_policy.value.allowReorder || fromKey == toKey) return
        updateDraft { cfg ->
            val mutable = cfg.tiles.sortedBy { it.order }.toMutableList()
            val fromIdx = mutable.indexOfFirst { it.key == fromKey }
            val toIdx = mutable.indexOfFirst { it.key == toKey }
            if (fromIdx == -1 || toIdx == -1) return@updateDraft cfg
            val moved = mutable.removeAt(fromIdx)
            mutable.add(toIdx, moved)
            cfg.copy(
                templateKey = HomeLayoutTemplateKey.CUSTOM.id,
                tiles = mutable.mapIndexed { i, item -> item.copy(order = i) }
            )
        }
    }

    fun resetDraftTileOrderToDefault() {
        val defaultOrder = HomeLayoutDefaults.defaultTiles().mapIndexed { i, t -> t.key to i }.toMap()
        updateDraft { cfg ->
            val reordered = cfg.tiles
                .sortedBy { defaultOrder[it.key] ?: Int.MAX_VALUE }
                .mapIndexed { idx, t -> t.copy(order = idx) }
            cfg.copy(tiles = reordered)
        }
    }

    /**
     * Direct drag-and-drop reorder from the Home screen itself — persists immediately.
     */
    fun reorderTileAndSave(fromKey: String, toKey: String) {
        if (!_policy.value.allowReorder || fromKey == toKey) return
        val base = _savedConfig.value
        val mutable = base.tiles.sortedBy { it.order }.toMutableList()
        val fromIdx = mutable.indexOfFirst { it.key == fromKey }
        val toIdx = mutable.indexOfFirst { it.key == toKey }
        if (fromIdx == -1 || toIdx == -1) return
        val moved = mutable.removeAt(fromIdx)
        mutable.add(toIdx, moved)
        val updated = _policy.value.enforcedOn(
            base.copy(
                templateKey = HomeLayoutTemplateKey.CUSTOM.id,
                tiles = mutable.mapIndexed { i, item -> item.copy(order = i) },
                updatedAtMs = System.currentTimeMillis()
            )
        )
        persistConfig(updated, savePrevious = true, syncCloud = true, toastAr = null)
    }

    fun saveDraft(isArabic: Boolean = true) {
        val toSave = (_draftConfig.value ?: _savedConfig.value).copy(
            updatedAtMs = System.currentTimeMillis()
        )
        val enforced = _policy.value.enforcedOn(toSave)
        _draftConfig.value = null
        persistConfig(
            config = enforced,
            savePrevious = true,
            syncCloud = true,
            toastAr = if (isArabic) "تم حفظ تخصيص واجهتك وتطبيقه فوراً" else "Your interface layout was saved"
        )
    }

    fun cancelDraft() {
        _draftConfig.value = null
        refreshEffectiveActive()
    }

    fun restorePrevious(isArabic: Boolean = true) {
        val prev = _previousConfig.value ?: run {
            onToast(if (isArabic) "لا يوجد تصميم سابق محفوظ" else "No previous layout saved")
            return
        }
        val restored = _policy.value.enforcedOn(prev.copy(updatedAtMs = System.currentTimeMillis()))
        _draftConfig.value = null
        persistConfig(
            config = restored,
            savePrevious = true,
            syncCloud = true,
            toastAr = if (isArabic) "تمت استعادة التصميم السابق بنجاح" else "Previous layout restored"
        )
    }

    fun resetToDefault(isArabic: Boolean = true) {
        val def = _policy.value.defaultForNewVisitor().copy(updatedAtMs = System.currentTimeMillis())
        _draftConfig.value = null
        persistConfig(
            config = def,
            savePrevious = true,
            syncCloud = true,
            toastAr = if (isArabic) "تمت استعادة التصميم الافتراضي" else "Default layout restored"
        )
    }

    fun setCloudSyncEnabled(enabled: Boolean) {
        _cloudSyncEnabled.value = enabled
        if (isGuest || currentUserId.isBlank()) return
        scope.launch {
            prefsStore.setUserHomeLayoutCloudSync(currentUserId, enabled)
            if (enabled) {
                uploadToCloud(_savedConfig.value)
            }
        }
    }

    // ---- Guest -> Account Upgrade Prompt ----

    fun acceptGuestImport(isArabic: Boolean = true) {
        val guestCfg = _pendingGuestImport.value ?: return
        _pendingGuestImport.value = null
        scope.launch {
            prefsStore.setGuestLayoutImportHandled(currentUserId, true)
            persistConfig(
                config = _policy.value.enforcedOn(guestCfg.copy(updatedAtMs = System.currentTimeMillis())),
                savePrevious = true,
                syncCloud = true,
                toastAr = if (isArabic) "تم نقل تخصيص الزائر إلى حسابك بنجاح" else "Guest layout imported to your account"
            )
        }
    }

    fun declineGuestImport() {
        _pendingGuestImport.value = null
        if (!isGuest && currentUserId.isNotBlank()) {
            scope.launch {
                prefsStore.setGuestLayoutImportHandled(currentUserId, true)
            }
        }
    }

    private fun persistConfig(
        config: HomeLayoutConfig,
        savePrevious: Boolean,
        syncCloud: Boolean,
        toastAr: String?
    ) {
        val prevSnapshot = _savedConfig.value
        if (savePrevious) {
            _previousConfig.value = prevSnapshot
        }
        _savedConfig.value = config
        refreshEffectiveActive()
        scope.launch {
            _isSaving.value = true
            try {
                val json = HomeLayoutJson.encodeConfig(config)
                val prevJson = if (savePrevious) HomeLayoutJson.encodeConfig(prevSnapshot) else null
                if (isGuest) {
                    prefsStore.saveGuestHomeLayoutJson(json, prevJson)
                } else {
                    prefsStore.saveUserHomeLayoutJson(currentUserId, json, prevJson)
                    if (syncCloud && _cloudSyncEnabled.value) {
                        uploadToCloud(config)
                    }
                }
                if (!toastAr.isNullOrBlank()) onToast(toastAr)
            } finally {
                _isSaving.value = false
            }
        }
    }

    private suspend fun uploadToCloud(config: HomeLayoutConfig) {
        val firestore = db ?: return
        if (isGuest || currentUserId.isBlank()) return
        val uid = auth.currentUser?.uid ?: return
        if (uid != currentUserId) return
        val path = "users/$uid/home_layout/current"
        try {
            val json = HomeLayoutJson.encodeConfig(config)
            val ref = firestore.collection("users").document(uid)
                .collection("home_layout").document("current")
            val snap = ref.get().await()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "configJson" to json,
                "templateKey" to config.templateKey.take(60),
                "clientUpdatedAtMs" to config.updatedAtMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    // ---- Admin Policy Management ----

    suspend fun saveAdminPolicy(newPolicy: AdminHomeLayoutPolicy): Result<Unit> {
        val path = "home_layout_policy/global"
        return try {
            val uid = auth.currentUser?.uid
                ?: throw IllegalStateException("Admin must be signed in.")
            val email = auth.currentUser?.email.orEmpty().take(200)
            val updated = newPolicy.copy(
                policyVersion = _policy.value.policyVersion + 1L,
                updatedByEmail = email
            )
            val json = HomeLayoutJson.encodePolicy(updated)
            _policy.value = updated
            prefsStore.saveCachedHomeLayoutPolicyJson(json)
            refreshEffectiveActive()

            val firestore = db
            if (firestore != null) {
                val ref = firestore.collection("home_layout_policy").document("global")
                val snap = ref.get().await()
                val payload = mutableMapOf<String, Any>(
                    "policyJson" to json,
                    "policyVersion" to updated.policyVersion,
                    "updatedByEmail" to email,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!snap.exists()) {
                    payload["createdAt"] = FieldValue.serverTimestamp()
                    ref.set(payload).await()
                } else {
                    ref.update(payload).await()
                }

                runCatching {
                    firestore.collection("admin_logs").document().set(
                        mapOf(
                            "actorUid" to uid,
                            "actorEmail" to email,
                            "action" to "home_layout_policy_updated",
                            "target" to "v${updated.policyVersion} templates:${updated.enabledTemplateKeys.size}",
                            "section" to AdminSection.HOME_LAYOUT.key,
                            "targetCollection" to "home_layout_policy",
                            "targetDocId" to "global",
                            "canUndo" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
