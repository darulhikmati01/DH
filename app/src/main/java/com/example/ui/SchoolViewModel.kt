package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.NotificationPrefs
import com.example.data.model.*
import com.example.data.remote.*
import com.example.data.repository.SchoolRepository
import com.example.data.sync.DarulSyncWorker
import com.example.data.sync.NetworkConnectivityMonitor
import com.example.ui.i18n.AppLanguage
import com.example.ui.sound.IslamicSoundCue
import com.example.ui.sound.IslamicSoundManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SchoolViewModel(
    private val repository: SchoolRepository,
    private val cloudRepository: CloudSyncRepository,
    val currentUserId: String,
    private val soundManager: IslamicSoundManager? = null,
    private val appContext: Context? = null
) : ViewModel() {

    private val connectivityMonitor: NetworkConnectivityMonitor? =
        appContext?.let { NetworkConnectivityMonitor(it) }
    private val supabaseClient = SupabaseBackendClient()

    val isOnline: StateFlow<Boolean> =
        connectivityMonitor?.isOnline ?: MutableStateFlow(true).asStateFlow()

    val supabaseConfigStatus: SupabaseConfigStatus = supabaseClient.getConfigStatus()

    private val _supabaseHealthStatus = MutableStateFlow(supabaseConfigStatus.statusSummary)
    val supabaseHealthStatus: StateFlow<String> = _supabaseHealthStatus.asStateFlow()

    val offlineSyncQueue: StateFlow<List<OfflineSyncOperationEntity>> = repository.offlineSyncQueue
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private inline fun <T> Flow<T>.toCloudUiState(errorFallback: String): StateFlow<CloudUiState<T>> =
        map<T, CloudUiState<T>> { CloudUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(CloudUiState.Error(rootError.message ?: errorFallback))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudUiState.Loading
            )

    val cloudProfileState: StateFlow<CloudUiState<CloudUserProfile?>> =
        cloudRepository.observeMyProfile().toCloudUiState("Failed to load cloud profile")

    val cloudStudentsState: StateFlow<CloudUiState<List<CloudStudentRecord>>> =
        cloudRepository.observeCloudStudents().toCloudUiState("Failed to sync cloud students")

    val cloudPaymentsState: StateFlow<CloudUiState<List<CloudFeePayment>>> =
        cloudRepository.observeCloudPayments().toCloudUiState("Failed to sync cloud payments")

    val cloudBackupsState: StateFlow<CloudUiState<List<CloudBackupSnapshot>>> =
        cloudRepository.observeCloudBackups().toCloudUiState("Failed to sync cloud backups")

    private val _startupInitialized = MutableStateFlow(false)
    val startupInitialized: StateFlow<Boolean> = _startupInitialized.asStateFlow()

    val lastRoute: StateFlow<String> = repository.lastRoute
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "home")

    val schoolConfig: StateFlow<SchoolConfigEntity> = repository.schoolConfig
        .map { it ?: SchoolConfigEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SchoolConfigEntity())

    val activeUser: StateFlow<UserAccountEntity?> = repository.activeUser
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _sessionCredentialsVerified = MutableStateFlow(false)
    val portalCredentialsVerified: StateFlow<Boolean> = _sessionCredentialsVerified.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val cloudUsers: StateFlow<List<CloudUserProfile>> = activeUser
        .flatMapLatest { user ->
            val isAdminRole = user?.role == UserRole.SUPER_ADMIN.name || user?.role == UserRole.ADMIN.name
            cloudRepository.observeUserProfilesScoped(isAdmin = isAdminRole)
                .catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val branches: StateFlow<List<BranchEntity>> = repository.branches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val users: StateFlow<List<UserAccountEntity>> = repository.users
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quranLevels: StateFlow<List<QuranLevelEntity>> = repository.quranLevels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val students: StateFlow<List<StudentEntity>> = repository.students
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val admissions: StateFlow<List<AdmissionApplicationEntity>> = repository.admissions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studentMovements: StateFlow<List<StudentMovementEntity>> = repository.studentMovements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val teachers: StateFlow<List<TeacherEntity>> = repository.teachers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val staffMembers: StateFlow<List<StaffEntity>> = repository.staffMembers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val classes: StateFlow<List<SchoolClassEntity>> = repository.classes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subjects: StateFlow<List<SubjectEntity>> = repository.subjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val timetable: StateFlow<List<TimetableSlotEntity>> = repository.timetable
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val readingLogs: StateFlow<List<QuranReadingLogEntity>> = repository.readingLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hifzRecords: StateFlow<List<HifzRecordEntity>> = repository.hifzRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val murajaahLogs: StateFlow<List<MurajaahLogEntity>> = repository.murajaahLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val khatmulRecords: StateFlow<List<KhatmulRecordEntity>> = repository.khatmulRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val attendanceRecords: StateFlow<List<AttendanceRecordEntity>> = repository.attendanceRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val payments: StateFlow<List<FeePaymentEntity>> = repository.payments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val feeCorrections: StateFlow<List<FeeCorrectionEntity>> = repository.feeCorrections
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val invoices: StateFlow<List<FeeInvoiceEntity>> = repository.invoices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val approvedDevices: StateFlow<List<ApprovedDeviceEntity>> = repository.approvedDevices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exams: StateFlow<List<ExamEntity>> = repository.exams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gradeScales: StateFlow<List<GradeScaleEntity>> = repository.gradeScales
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val examResults: StateFlow<List<ExamResultEntity>> = repository.examResults
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val certificates: StateFlow<List<CertificateEntity>> = repository.certificates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val announcements: StateFlow<List<AnnouncementEntity>> = repository.announcements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = repository.notifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val messages: StateFlow<List<SchoolMessageEntity>> = repository.messages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val galleryItems: StateFlow<List<GalleryItemEntity>> = repository.galleryItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calendarEvents: StateFlow<List<CalendarEventEntity>> = repository.calendarEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = repository.auditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val communityPosts: StateFlow<List<CommunityPostEntity>> = repository.communityPosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val postComments: StateFlow<List<PostCommentEntity>> = repository.postComments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val follows: StateFlow<List<UserFollowEntity>> = repository.follows
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val eventRsvps: StateFlow<List<EventRsvpEntity>> = repository.eventRsvps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val classLessons: StateFlow<List<ClassLessonEntity>> = repository.classLessons
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studySubmissions: StateFlow<List<StudySubmissionEntity>> = repository.studySubmissions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val documents: StateFlow<List<SchoolDocumentEntity>> = repository.documents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notificationPrefs: StateFlow<NotificationPrefs> = repository.notificationPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotificationPrefs())

    val extendedSettingsPrefs: StateFlow<com.example.data.local.ExtendedSettingsPrefs> = repository.extendedSettingsPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), com.example.data.local.ExtendedSettingsPrefs())

    val appLanguage: StateFlow<AppLanguage> = repository.appLanguageCode
        .map { AppLanguage.fromCode(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppLanguage.HAUSA)

    val islamicSoundsEnabled: StateFlow<Boolean> = repository.islamicSoundsEnabled
        .onEach { soundManager?.setEnabled(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val selectedVoiceIndex: StateFlow<Int> = repository.selectedVoiceIndex
        .onEach { soundManager?.setSelectedVoiceIndex(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val videoAutoPlay: StateFlow<Boolean> = repository.videoAutoPlay
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val videoAutoScroll: StateFlow<Boolean> = repository.videoAutoScroll
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val ttsSpeechRate: StateFlow<Float> = repository.ttsSpeechRate
        .onEach { rate -> soundManager?.setDhTtsTuning(rate, ttsPitch.value) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.94f)

    val ttsPitch: StateFlow<Float> = repository.ttsPitch
        .onEach { pitch -> soundManager?.setDhTtsTuning(ttsSpeechRate.value, pitch) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1.0f)

    val ttsAutoSpeak: StateFlow<Boolean> = repository.ttsAutoSpeak
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val confirmBeforeActions: StateFlow<Boolean> = repository.confirmBeforeActions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val hijriOffsetDays: StateFlow<Int> = repository.hijriOffsetDays
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val savedCollections: StateFlow<List<SavedCollectionEntity>> = repository.savedCollections
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedCollectionItems: StateFlow<List<SavedCollectionItemEntity>> = repository.savedCollectionItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val assistantLibraryItems: StateFlow<List<AssistantLibraryItemEntity>> = repository.allAssistantLibraryItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun schoolRepository(): SchoolRepository = repository

    val lastKnownMemberName: StateFlow<String> = repository.lastKnownMemberName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val loginChallenges: StateFlow<List<LoginChallengeEntity>> = repository.loginChallenges
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestPendingChallenge: StateFlow<LoginChallengeEntity?> = repository.latestPendingChallenge
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val emailSignInCaptures: StateFlow<List<EmailSignInCaptureEntity>> = repository.emailSignInCaptures
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeLoginChallenge = MutableStateFlow<LoginChallengeEntity?>(null)
    val activeLoginChallenge: StateFlow<LoginChallengeEntity?> = _activeLoginChallenge.asStateFlow()

    // In-memory only on Device 1 (raw 6-digit code is never stored plaintext on disk or cloud)
    private val _activeTransferCode = MutableStateFlow<String?>(null)
    val activeTransferCode: StateFlow<String?> = _activeTransferCode.asStateFlow()

    private val _activeTransferExpiresAtMillis = MutableStateFlow(0L)
    val activeTransferExpiresAtMillis: StateFlow<Long> = _activeTransferExpiresAtMillis.asStateFlow()

    private var transferListenerRegistration: com.google.firebase.firestore.ListenerRegistration? = null
    private var appReleaseListenerRegistration: com.google.firebase.firestore.ListenerRegistration? = null
    private var revokedRegistryListenerRegistration: com.google.firebase.firestore.ListenerRegistration? = null
    private var remoteScreenshotPolicyListenerRegistration: com.google.firebase.firestore.ListenerRegistration? = null
    private var deviceChangeRequestsListenerRegistration: com.google.firebase.firestore.ListenerRegistration? = null
    private var portalAccountListenerRegistration: com.google.firebase.firestore.ListenerRegistration? = null
    private var communityPostsListenerRegistration: com.google.firebase.firestore.ListenerRegistration? = null
    private var myFollowsListenerRegistration: com.google.firebase.firestore.ListenerRegistration? = null

    private val _remoteScreenshotPolicy = MutableStateFlow(com.example.data.remote.RemoteScreenshotPolicy())
    val remoteScreenshotPolicy: StateFlow<com.example.data.remote.RemoteScreenshotPolicy> = _remoteScreenshotPolicy.asStateFlow()

    private val _syncStatusBanner = MutableStateFlow<String?>(null)
    val syncStatusBanner: StateFlow<String?> = _syncStatusBanner.asStateFlow()

    private val _liveFollowTargetIds = MutableStateFlow<Set<String>>(emptySet())
    val liveFollowTargetIds: StateFlow<Set<String>> = _liveFollowTargetIds.asStateFlow()

    private val _lastUserRemovalFeedback = MutableStateFlow<String?>(null)
    val lastUserRemovalFeedback: StateFlow<String?> = _lastUserRemovalFeedback.asStateFlow()

    private val _deletingUserId = MutableStateFlow<Long?>(null)
    val deletingUserId: StateFlow<Long?> = _deletingUserId.asStateFlow()

    val revokedRegistryState: StateFlow<com.example.data.repository.RevokedSessionRegistry> =
        repository.revokedRegistryJson
            .map { com.example.data.repository.RevokedSessionRegistry.fromJson(it) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, com.example.data.repository.RevokedSessionRegistry())

    val removalBlockMessage: StateFlow<String> = repository.removalBlockMessage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val deviceChangeRequests: StateFlow<List<com.example.data.repository.DeviceChangeRequestRecord>> =
        repository.deviceChangeRequestsJson
            .map { com.example.data.repository.DeviceChangeRequestRecord.listFromJson(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userAvatarsMap: StateFlow<Map<String, String>> =
        repository.userAvatarsJson
            .map { com.example.data.repository.UserAvatarCodec.mapFromJson(it) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val deviceMetadataMap: StateFlow<Map<String, com.example.data.repository.DeviceMetadataRecord>> =
        repository.deviceMetadataJson
            .map { com.example.data.repository.DeviceMetadataRecord.mapFromJson(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val ownerTrashRecords: StateFlow<List<com.example.data.repository.OwnerTrashRecord>> =
        repository.ownerTrashJson
            .map { com.example.data.repository.OwnerTrashRecord.listFromJson(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ownerArchiveRecords: StateFlow<List<com.example.data.repository.OwnerArchiveRecord>> =
        repository.ownerArchiveJson
            .map { com.example.data.repository.OwnerArchiveRecord.listFromJson(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ownerUserLifecycleMap: StateFlow<Map<String, com.example.data.repository.OwnerUserLifecycle>> =
        repository.ownerUserLifecycleJson
            .map { com.example.data.repository.OwnerUserLifecycleCodec.mapFromJson(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun saveMandatoryUserAvatar(
        avatarDataUrl: String,
        targetUser: UserAccountEntity? = null,
        onResult: (Result<String>) -> Unit = {}
    ) {
        val actor = activeUser.value ?: run {
            onResult(Result.failure(IllegalStateException("No active account.")))
            return
        }
        val subject = targetUser ?: actor
        viewModelScope.launch {
            val res = repository.saveUserAvatar(subject, avatarDataUrl, actor)
            if (res.isSuccess) {
                flushLiveWorkspaceNow()
                emitMessage(
                    when (appLanguage.value) {
                        AppLanguage.HAUSA -> "An adana hoton profile cikin nasara ✓"
                        AppLanguage.ARABIC -> "تم حفظ صورة الملف الشخصي بنجاح ✓"
                        AppLanguage.ENGLISH -> "Profile photo saved and verified ✓"
                    }
                )
            } else {
                emitMessage(res.exceptionOrNull()?.message ?: com.example.data.repository.MANDATORY_PHOTO_ERROR_MESSAGE)
            }
            onResult(res)
        }
    }

    fun saveAvatarForNewlyRegisteredUser(
        schoolIdNo: String,
        email: String,
        avatarDataUrl: String
    ) {
        if (avatarDataUrl.isBlank()) return
        viewModelScope.launch {
            repository.saveUserAvatarByKeys(schoolIdNo, email, avatarDataUrl)
            flushLiveWorkspaceNow()
        }
    }

    fun updateOwnProfileDetails(
        fullName: String,
        phone: String,
        avatarDataUrl: String,
        onResult: (Result<UserAccountEntity>) -> Unit = {}
    ) {
        val current = activeUser.value ?: run {
            onResult(Result.failure(IllegalStateException("No active account.")))
            return
        }
        viewModelScope.launch {
            val res = repository.updateOwnProfileDetails(current, fullName, phone, avatarDataUrl)
            if (res.isSuccess) {
                flushLiveWorkspaceNow()
                emitMessage(
                    when (appLanguage.value) {
                        AppLanguage.HAUSA -> "An sabunta bayanan profile da hoto ✓"
                        AppLanguage.ARABIC -> "تم تحديث الملف الشخصي والصورة ✓"
                        AppLanguage.ENGLISH -> "Profile details and photo updated ✓"
                    }
                )
            } else {
                emitMessage(res.exceptionOrNull()?.message ?: "Failed to update profile.")
            }
            onResult(res)
        }
    }

    fun submitAccountDeactivationRequest(
        reason: String,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        val current = activeUser.value ?: run {
            onResult(Result.failure(IllegalStateException("No active account.")))
            return
        }
        viewModelScope.launch {
            val res = repository.submitAccountDeactivationRequest(current, reason)
            if (res.isSuccess) {
                flushLiveWorkspaceNow()
                emitMessage(
                    when (appLanguage.value) {
                        AppLanguage.HAUSA -> "An tura buƙatar rufe asusu zuwa ga @Darul Hikam 01 ✓"
                        AppLanguage.ARABIC -> "تم إرسال طلب تعطيل الحساب إلى @Darul Hikam 01 ✓"
                        AppLanguage.ENGLISH -> "Deactivation request sent to @Darul Hikam 01 for review ✓"
                    }
                )
            } else {
                emitMessage(res.exceptionOrNull()?.message ?: "Unable to submit request.")
            }
            onResult(res)
        }
    }

    fun resolveAccountDeactivationRequest(
        userKey: String,
        approve: Boolean
    ) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.resolveAccountDeactivationRequest(userKey, approve, actor)
                .onSuccess {
                    flushLiveWorkspaceNow()
                    emitMessage(
                        if (approve) "Account $userKey deactivated per request."
                        else "Deactivation request for $userKey dismissed."
                    )
                }
                .onFailure { err ->
                    emitMessage(err.message ?: "Unable to resolve deactivation request.")
                }
        }
    }

    private val _appReleaseNotice = MutableStateFlow<com.example.data.remote.AppReleaseNotice?>(null)
    val appReleaseNotice: StateFlow<com.example.data.remote.AppReleaseNotice?> = _appReleaseNotice.asStateFlow()

    val hiddenSocialItemKeys: StateFlow<Set<String>> = repository.observeHiddenSocialItemKeys()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val interestingSocialItemKeys: StateFlow<Set<String>> = repository.observeInterestingSocialItemKeys()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val savedSocialItemKeys: StateFlow<Set<String>> = repository.observeSavedSocialItemKeys()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    fun activeDownloadUrl(): String =
        _appReleaseNotice.value?.downloadUrl?.trim()?.takeIf { it.isNotBlank() }
            ?: com.example.ui.social.DH01_DEFAULT_APP_URL

    private val _isPreUpdateSyncing = MutableStateFlow(false)
    val isPreUpdateSyncing: StateFlow<Boolean> = _isPreUpdateSyncing.asStateFlow()

    private val _isPullRefreshing = MutableStateFlow(false)
    val isPullRefreshing: StateFlow<Boolean> = _isPullRefreshing.asStateFlow()

    private val _pageRefreshTick = MutableStateFlow(0)
    val pageRefreshTick: StateFlow<Int> = _pageRefreshTick.asStateFlow()

    val preUpdateSyncLabel: StateFlow<String> = repository.lastPreUpdateSyncLabel
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val preUpdateSyncVersion: StateFlow<Int> = repository.lastPreUpdateSyncVersion
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val lastBackupLabel: StateFlow<String> = repository.lastBackupLabel
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "No backup exported yet")

    private val liveSyncRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 16)

    @OptIn(FlowPreview::class)
    private fun observeAndSyncLiveWorkspace() {
        viewModelScope.launch {
            _startupInitialized.first { it }
            merge(
                liveSyncRequests,
                combine(
                    students,
                    payments,
                    teachers,
                    staffMembers,
                    classes
                ) { _, _, _, _, _ -> Unit },
                combine(
                    schoolConfig,
                    users,
                    announcements,
                    attendanceRecords,
                    hifzRecords
                ) { _, _, _, _, _ -> Unit },
                combine(
                    examResults,
                    studySubmissions,
                    communityPosts,
                    admissions,
                    documents
                ) { _, _, _, _, _ -> Unit }
            )
                .debounce(1500L)
                .collect {
                    pushLiveWorkspaceToCloud(portalActiveOverride = null)
                }
        }
    }

    private fun flushLiveWorkspaceNow() {
        liveSyncRequests.tryEmit(Unit)
        viewModelScope.launch {
            pushLiveWorkspaceToCloud(portalActiveOverride = _sessionCredentialsVerified.value)
        }
    }

    private suspend fun pushLiveWorkspaceToCloud(portalActiveOverride: Boolean? = null) {
        val verified = portalActiveOverride ?: _sessionCredentialsVerified.value
        if (!verified) return
        val active = activeUser.value ?: return
        if (!active.isActive) return
        val json = repository.exportLiveSyncSnapshotJson()
        val route = repository.getLastRouteOnce()
        cloudRepository.saveLiveAppState(
            payloadJson = json,
            portalSessionActive = true,
            lastRoute = route,
            version = 5L
        )
    }

    init {
        viewModelScope.launch {
            try {
                // 1. Seed structural defaults only — automatic update purges/resets are permanently disabled.
                repository.initializeDefaults()

                // 2. Ensure authenticated Google profile exists locally + Item #11 private metadata capture
                val cloudProfile = cloudRepository.ensureCloudUserProfile().getOrNull()
                if (cloudProfile != null) {
                    val resolvedRole = enumValues<UserRole>().firstOrNull { it.name == cloudProfile.role } ?: UserRole.PARENT
                    repository.syncSignedInGoogleUser(
                        fullName = cloudProfile.fullName,
                        email = cloudProfile.email,
                        phone = cloudProfile.phone,
                        role = resolvedRole,
                        branchId = cloudProfile.branchId,
                        linkedStudentCodesCsv = cloudProfile.linkedStudentCodesCsv,
                        optionalExternalId = cloudProfile.optionalExternalId,
                        schoolIdNo = cloudProfile.schoolIdNo,
                        connectedFacebookId = cloudProfile.connectedFacebookId,
                        delegatedPermissionsCsv = cloudProfile.delegatedPermissionsCsv,
                        canViewReports = cloudProfile.canViewReports,
                        canEditRecords = cloudProfile.canEditRecords,
                        canApproveRecords = cloudProfile.canApproveRecords,
                        canDeleteRecords = cloudProfile.canDeleteRecords,
                        isActive = cloudProfile.activeStatus,
                        ownerApproved = cloudProfile.ownerApproved
                    )
                    appContext?.let { ctx ->
                        val info = com.example.ui.security.SecurityNotificationHelper.captureDeviceInfo(ctx)
                        val devId = repository.getOrCreateDeviceFingerprintId()
                        val fbUser = com.google.firebase.Firebase.auth.currentUser
                        repository.captureEmailSignInMetadata(
                            email = cloudProfile.email,
                            displayName = fbUser?.displayName ?: cloudProfile.fullName,
                            photoUrl = fbUser?.photoUrl?.toString().orEmpty(),
                            deviceId = devId,
                            deviceModel = info.manufacturerModel,
                            osVersion = info.osVersion,
                            locationLabel = info.locationLabel,
                            timeZoneId = info.timeZoneId,
                            linkedSchoolIdNo = cloudProfile.schoolIdNo
                        )
                        repository.markInitialGoogleEmailVerified(cloudProfile.email)
                    }
                }

                // 3. Across app updates: safely merge saved school data, users, and approvals from Cloud live_state
                // preserving salted PBKDF2 password verifiers without ever downgrading existing hashes or approvals.
                val liveState = cloudRepository.loadLiveAppState().getOrNull()
                if (liveState != null) {
                    if (liveState.payloadJson.length > 2) {
                        repository.restoreLiveSyncSnapshotJson(liveState.payloadJson)
                    }
                    if (liveState.lastRoute.isNotBlank()) {
                        repository.saveLastRoute(liveState.lastRoute)
                    }
                }

                // 3b. One-time immediate restoration of DH-D001 (DIRECTOR) if previously revoked/removed
                repository.ensureDirectorRestoredOnStartupOnce()?.let { restored ->
                    runCatching { cloudRepository.publishRevokedRegistry(restored.updatedRegistryJson) }
                    runCatching { flushLiveWorkspaceNow() }
                }

                // 4. Mandatory re-authentication: NEVER auto-restore a previously saved session.
                // Clear any stale session flags/routes so every app launch requires School ID & Password.
                clearSensitiveInMemoryState()
                repository.signOut()
                cloudRepository.setCloudPortalSessionActive(active = false, lastRoute = "home")
            } finally {
                _startupInitialized.value = true
            }
        }
        viewModelScope.launch {
            _startupInitialized.first { it }
            cloudUsers.collect { profiles ->
                val revoked = repository.getRevokedRegistry()
                profiles.forEach { profile ->
                    val isOwnerProfile = profile.email.trim().equals(SchoolRepository.OWNER_EMAIL, ignoreCase = true) ||
                        profile.schoolIdNo.trim().equals(SchoolRepository.OWNER_ID, ignoreCase = true)
                    if (!isOwnerProfile && revoked.isUserRevoked(
                            schoolIdNo = profile.schoolIdNo,
                            email = profile.email,
                            connectedGoogleEmail = profile.email,
                            userId = profile.userId
                        )
                    ) {
                        return@forEach
                    }
                    val resolvedRole = enumValues<UserRole>().firstOrNull { it.name == profile.role } ?: UserRole.PARENT
                    repository.syncSignedInGoogleUser(
                        fullName = profile.fullName,
                        email = profile.email,
                        phone = profile.phone,
                        role = resolvedRole,
                        branchId = profile.branchId,
                        linkedStudentCodesCsv = profile.linkedStudentCodesCsv,
                        optionalExternalId = profile.optionalExternalId,
                        schoolIdNo = profile.schoolIdNo,
                        connectedFacebookId = profile.connectedFacebookId,
                        delegatedPermissionsCsv = profile.delegatedPermissionsCsv,
                        canViewReports = profile.canViewReports,
                        canEditRecords = profile.canEditRecords,
                        canApproveRecords = profile.canApproveRecords,
                        canDeleteRecords = profile.canDeleteRecords,
                        isActive = profile.activeStatus,
                        ownerApproved = profile.ownerApproved
                    )
                }
            }
        }
        observeAndSyncLiveWorkspace()
        observeOwnerDeviceTransferSignal()
        observeAppReleaseUpdates()
        observeRevokedRegistryUpdates()
        observeRemoteScreenshotPolicyUpdates()
        observeDeviceChangeRequestsUpdates()
        observeActivePortalAccountRevocation()
        observeActiveCloudProfileRevocation()
        observeLiveCommunityFeed()
        observeReconnectAndAutoFlush()
    }

    private fun observeOwnerDeviceTransferSignal() {
        viewModelScope.launch {
            _startupInitialized.first { it }
            transferListenerRegistration?.remove()
            transferListenerRegistration = cloudRepository.observeOwnerDeviceTransfer { json ->
                if (json.isNullOrBlank()) return@observeOwnerDeviceTransfer
                viewModelScope.launch {
                    val record = com.example.data.repository.DeviceTransferHelper.fromJson(json) ?: return@launch
                    val myDeviceId = repository.getOrCreateDeviceFingerprintId()
                    if (record.status == com.example.data.repository.DeviceTransferHelper.STATUS_USED &&
                        record.sourceDeviceId == myDeviceId &&
                        record.targetDeviceId.isNotBlank() &&
                        record.targetDeviceId != myDeviceId
                    ) {
                        val isOwnerHere = activeUser.value?.isSingleOwnerAccount() == true && _sessionCredentialsVerified.value
                        if (isOwnerHere) {
                            repository.revokeThisDeviceAfterTransfer(record.targetDeviceName)
                            _activeTransferCode.value = null
                            _activeTransferExpiresAtMillis.value = 0L
                            _sessionCredentialsVerified.value = false
                            val msg = when (appLanguage.value) {
                                AppLanguage.HAUSA -> "An kammala transfer zuwa ${record.targetDeviceName}. An fita da wannan na'urar (Device 1) ta atomatik."
                                AppLanguage.ARABIC -> "تم نقل حساب المالك إلى ${record.targetDeviceName}. تم تسجيل الخروج من هذا الجهاز تلقائياً."
                                AppLanguage.ENGLISH -> "Owner account transferred to ${record.targetDeviceName}. This device (Device 1) was signed out automatically."
                            }
                            speakGuidedText(msg, forceSpeak = true)
                            emitMessage(msg)
                        }
                    } else if (record.status != com.example.data.repository.DeviceTransferHelper.STATUS_PENDING ||
                        com.example.data.repository.DeviceTransferHelper.isExpired(record)
                    ) {
                        if (record.sourceDeviceId == myDeviceId) {
                            _activeTransferCode.value = null
                            _activeTransferExpiresAtMillis.value = 0L
                        }
                    }
                }
            }
        }
    }

    override fun onCleared() {
        transferListenerRegistration?.remove()
        transferListenerRegistration = null
        appReleaseListenerRegistration?.remove()
        appReleaseListenerRegistration = null
        revokedRegistryListenerRegistration?.remove()
        revokedRegistryListenerRegistration = null
        remoteScreenshotPolicyListenerRegistration?.remove()
        remoteScreenshotPolicyListenerRegistration = null
        deviceChangeRequestsListenerRegistration?.remove()
        deviceChangeRequestsListenerRegistration = null
        portalAccountListenerRegistration?.remove()
        portalAccountListenerRegistration = null
        communityPostsListenerRegistration?.remove()
        communityPostsListenerRegistration = null
        myFollowsListenerRegistration?.remove()
        myFollowsListenerRegistration = null
        super.onCleared()
    }

    private fun observeActivePortalAccountRevocation() {
        viewModelScope.launch {
            _startupInitialized.first { it }
            activeUser.collect { user ->
                portalAccountListenerRegistration?.remove()
                portalAccountListenerRegistration = null
                if (user == null || user.isSingleOwnerAccount() || user.schoolIdNo.isBlank()) return@collect
                portalAccountListenerRegistration = cloudRepository.observePortalAccountDoc(user.schoolIdNo) { remote, exists ->
                    viewModelScope.launch {
                        if (!_sessionCredentialsVerified.value) return@launch
                        val current = activeUser.value ?: return@launch
                        if (current.isSingleOwnerAccount()) return@launch
                        if (!exists || (remote != null && (!remote.activeStatus || !remote.ownerApproved))) {
                            triggerInstantOwnerKick(
                                "An cire wannan asusu ko na'ura daga DH01. (This account or device has been removed by the owner.)"
                            )
                        } else if (remote != null) {
                            repository.upsertPortalAccountFromCloud(remote)
                        }
                    }
                }
            }
        }
    }

    private fun observeActiveCloudProfileRevocation() {
        viewModelScope.launch {
            _startupInitialized.first { it }
            cloudProfileState.collect { state ->
                val profile = (state as? CloudUiState.Success)?.data ?: return@collect
                val current = activeUser.value ?: return@collect
                if (!_sessionCredentialsVerified.value || current.isSingleOwnerAccount()) return@collect
                if (!profile.activeStatus) {
                    triggerInstantOwnerKick(
                        "An cire wannan asusu ko na'ura daga DH01. (This account or device has been removed by the owner.)"
                    )
                }
            }
        }
    }

    private suspend fun triggerInstantOwnerKick(reasonMessage: String) {
        clearSensitiveInMemoryState()
        _sessionCredentialsVerified.value = false
        repository.forceClearSessionForRemoval(reasonMessage)
        runCatching { cloudRepository.setCloudPortalSessionActive(active = false, lastRoute = "home") }
        emitMessage(reasonMessage)
    }

    private fun observeLiveCommunityFeed() {
        viewModelScope.launch {
            _startupInitialized.first { it }
            communityPostsListenerRegistration?.remove()
            communityPostsListenerRegistration = cloudRepository.observeCommunityPostsLive { cloudPosts ->
                if (cloudPosts.isEmpty()) return@observeCommunityPostsLive
                viewModelScope.launch {
                    runCatching { repository.mergeCloudCommunityPosts(cloudPosts) }
                }
            }
            myFollowsListenerRegistration?.remove()
            myFollowsListenerRegistration = cloudRepository.observeMyFollowTargetIds { targetIds ->
                _liveFollowTargetIds.value = targetIds
            }
        }
    }

    private fun observeReconnectAndAutoFlush() {
        var wasOffline = !isOnline.value
        viewModelScope.launch {
            isOnline.collect { online ->
                if (!online) {
                    wasOffline = true
                    _syncStatusBanner.value = when (appLanguage.value) {
                        AppLanguage.HAUSA -> "Babu yanar gizo • Canje-canje za su tafi idan an dawo online."
                        AppLanguage.ARABIC -> "غير متصل • ستُرسل التغييرات تلقائياً عند عودة الاتصال."
                        AppLanguage.ENGLISH -> "Offline • Changes are queued and will sync automatically on reconnect."
                    }
                } else if (wasOffline) {
                    wasOffline = false
                    _syncStatusBanner.value = when (appLanguage.value) {
                        AppLanguage.HAUSA -> "An dawo online • Ana sync da Cloud..."
                        AppLanguage.ARABIC -> "تمت إعادة الاتصال • جارٍ المزامنة..."
                        AppLanguage.ENGLISH -> "Back online • Syncing latest DH 01 updates..."
                    }
                    triggerBackgroundSync()
                    verifyActiveSessionOrForceSignOut(fetchCloudFirst = true)
                    flushLiveWorkspaceNow()
                    kotlinx.coroutines.delay(2500L)
                    if (isOnline.value) _syncStatusBanner.value = null
                }
            }
        }
    }

    fun dismissSyncStatusBanner() {
        _syncStatusBanner.value = null
    }

    private fun observeDeviceChangeRequestsUpdates() {
        viewModelScope.launch {
            _startupInitialized.first { it }
            activeUser.collect { user ->
                deviceChangeRequestsListenerRegistration?.remove()
                deviceChangeRequestsListenerRegistration = null
                if (user != null && user.isSingleOwnerAccount()) {
                    deviceChangeRequestsListenerRegistration = cloudRepository.observeDeviceChangeRequestsForAdmin { cloudRecords ->
                        if (cloudRecords.isEmpty()) return@observeDeviceChangeRequestsForAdmin
                        viewModelScope.launch {
                            val json = com.example.data.repository.DeviceChangeRequestRecord.listToJson(cloudRecords)
                            repository.mergeCloudDeviceChangeRequests(json)
                        }
                    }
                }
            }
        }
    }

    private fun observeRevokedRegistryUpdates() {
        viewModelScope.launch {
            _startupInitialized.first { it }
            revokedRegistryListenerRegistration?.remove()
            revokedRegistryListenerRegistration = cloudRepository.observeRevokedRegistry { cloudJson ->
                if (cloudJson.isNullOrBlank()) return@observeRevokedRegistry
                viewModelScope.launch {
                    repository.mergeCloudRevokedRegistry(cloudJson)
                    verifyActiveSessionOrForceSignOut(fetchCloudFirst = false)
                }
            }
        }
    }

    fun clearRemovalBlockMessage() {
        viewModelScope.launch { repository.clearRemovalBlockMessage() }
    }

    fun clearLastUserRemovalFeedback() {
        _lastUserRemovalFeedback.value = null
    }

    fun verifyActiveSessionOrForceSignOut(fetchCloudFirst: Boolean = true) {
        viewModelScope.launch {
            if (fetchCloudFirst) {
                runCatching {
                    val cloudJson = cloudRepository.fetchRevokedRegistry().getOrNull()
                    if (!cloudJson.isNullOrBlank()) {
                        repository.mergeCloudRevokedRegistry(cloudJson)
                    }
                }
            }
            val currentUser = activeUser.value ?: return@launch
            if (!_sessionCredentialsVerified.value) return@launch
            val result = repository.validateActiveSessionAndDevice(
                userId = currentUser.id,
                currentDeviceId = repository.getOrCreateDeviceFingerprintId()
            )
            if (result is SchoolRepository.SessionValidationResult.RemovedByOwner) {
                clearSensitiveInMemoryState()
                repository.forceClearSessionForRemoval(result.message)
                runCatching { cloudRepository.setCloudPortalSessionActive(active = false, lastRoute = "home") }
                emitMessage(result.message)
            }
        }
    }

    private fun observeRemoteScreenshotPolicyUpdates() {
        viewModelScope.launch {
            _startupInitialized.first { it }
            remoteScreenshotPolicyListenerRegistration?.remove()
            remoteScreenshotPolicyListenerRegistration = cloudRepository.observeRemoteScreenshotPolicy { policy ->
                _remoteScreenshotPolicy.value = policy
            }
        }
    }

    private fun observeAppReleaseUpdates() {
        viewModelScope.launch {
            _startupInitialized.first { it }
            appReleaseListenerRegistration?.remove()
            appReleaseListenerRegistration = cloudRepository.observeAppReleaseNotice { notice ->
                _appReleaseNotice.value = notice
                if (notice != null && notice.latestVersionCode > com.example.BuildConfig.VERSION_CODE) {
                    viewModelScope.launch {
                        // 1. Always sync latest cloud updates onto this device BEFORE asking user to update
                        syncAllUpdatesBeforeAppUpdate(targetVersionCode = notice.latestVersionCode, silent = true)
                        // 2. Notify each user once per new version (in-app + Android notification)
                        val alreadyNotified = repository.getLastNotifiedUpdateVersionOnce()
                        if (alreadyNotified < notice.latestVersionCode) {
                            repository.markAppUpdateNotified(
                                versionCode = notice.latestVersionCode,
                                versionName = notice.latestVersionName,
                                releaseNotes = notice.releaseNotes
                            )
                            appContext?.let { ctx ->
                                com.example.ui.security.SecurityNotificationHelper.postAppUpdateNotification(
                                    context = ctx,
                                    versionName = notice.latestVersionName,
                                    releaseNotes = notice.releaseNotes,
                                    language = appLanguage.value,
                                    quietHoursEnabled = extendedSettingsPrefs.value.quietHoursEnabled,
                                    quietHoursLabel = extendedSettingsPrefs.value.quietHoursLabel
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun syncAllUpdatesBeforeAppUpdate(
        targetVersionCode: Int = _appReleaseNotice.value?.latestVersionCode ?: com.example.BuildConfig.VERSION_CODE,
        silent: Boolean = false,
        onComplete: ((Result<String>) -> Unit)? = null
    ) {
        viewModelScope.launch {
            if (_isPreUpdateSyncing.value) return@launch
            _isPreUpdateSyncing.value = true
            val result = try {
                val liveState = cloudRepository.loadLiveAppState().getOrNull()
                if (liveState != null && liveState.payloadJson.length > 2) {
                    repository.restoreLiveSyncSnapshotJson(liveState.payloadJson)
                }
                val label = repository.markPreUpdateSyncCompleted(targetVersionCode)
                if (!silent) {
                    emitMessage(
                        when (appLanguage.value) {
                            AppLanguage.HAUSA -> "An ɗauki dukkan sabbin bayanai lafiya ($label) ✓"
                            AppLanguage.ARABIC -> "تمت مزامنة جميع التحديثات بنجاح ($label) ✓"
                            AppLanguage.ENGLISH -> "All latest updates synced to this device ($label) ✓"
                        }
                    )
                }
                Result.success(label)
            } catch (e: Exception) {
                if (!silent) {
                    emitMessage("Sync failed: ${e.message ?: "offline"}")
                }
                Result.failure(e)
            } finally {
                _isPreUpdateSyncing.value = false
            }
            onComplete?.invoke(result)
        }
    }

    fun refreshCurrentPage() {
        viewModelScope.launch {
            if (_isPullRefreshing.value) return@launch
            _isPullRefreshing.value = true
            val startedAt = System.currentTimeMillis()
            var syncedCloud = false
            try {
                // 1. Refresh live workspace snapshot safely (never deletes or downgrades approved users)
                val liveState = cloudRepository.loadLiveAppState().getOrNull()
                if (liveState != null && liveState.payloadJson.length > 2) {
                    repository.restoreLiveSyncSnapshotJson(liveState.payloadJson)
                    syncedCloud = true
                }
                // 2. Check latest app release notice
                cloudRepository.fetchAppReleaseNotice().getOrNull()?.let { notice ->
                    _appReleaseNotice.value = notice
                }
                // 3. Trigger immediate background queue sync
                triggerBackgroundSync()
                _pageRefreshTick.value += 1
            } catch (_: Exception) {
                // Gracefully degrade when offline
            } finally {
                // Keep indicator visible briefly for crisp tactile feedback
                val elapsed = System.currentTimeMillis() - startedAt
                if (elapsed < 600L) {
                    kotlinx.coroutines.delay(600L - elapsed)
                }
                _isPullRefreshing.value = false
            }
            emitMessage(
                if (syncedCloud) {
                    when (appLanguage.value) {
                        AppLanguage.HAUSA -> "An sabunta shafin lafiya ✓"
                        AppLanguage.ARABIC -> "تم تحديث الصفحة بنجاح ✓"
                        AppLanguage.ENGLISH -> "Page refreshed ✓"
                    }
                } else {
                    when (appLanguage.value) {
                        AppLanguage.HAUSA -> "An sabunta bayanan cikin waya ✓"
                        AppLanguage.ARABIC -> "تم تحديث البيانات المحلية ✓"
                        AppLanguage.ENGLISH -> "Local data refreshed ✓"
                    }
                }
            )
        }
    }

    fun ownerPublishAppUpdateNotice(
        versionCode: Int,
        versionName: String,
        releaseNotes: String,
        isMandatory: Boolean = false,
        minSupportedVersionCode: Int = if (isMandatory) versionCode else 0,
        onResult: ((Result<com.example.data.remote.AppReleaseNotice>) -> Unit)? = null
    ) {
        val actor = activeUser.value ?: return
        if (!actor.isSingleOwnerAccount()) {
            val err = SecurityException("Owner-only command.")
            emitMessage(err.message!!)
            onResult?.invoke(Result.failure(err))
            return
        }
        val cleanName = versionName.trim().ifBlank { "$versionCode.0" }
        val notice = com.example.data.remote.AppReleaseNotice(
            latestVersionCode = versionCode,
            latestVersionName = cleanName,
            minSupportedVersionCode = minSupportedVersionCode,
            releaseNotes = releaseNotes.trim(),
            isMandatory = isMandatory,
            preUpdateSyncRequired = true,
            publishedBy = actor.fullName,
            publishedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            val res = cloudRepository.publishAppReleaseNotice(notice)
            res.onSuccess {
                _appReleaseNotice.value = notice
                repository.markAppUpdateNotified(versionCode, cleanName, releaseNotes.trim())
                flushLiveWorkspaceNow()
                emitMessage("Update notice v$cleanName sent to all users ✓")
                onResult?.invoke(Result.success(notice))
            }.onFailure { err ->
                emitMessage("Failed to publish update notice: ${err.message ?: "offline"}")
                onResult?.invoke(Result.failure(err))
            }
        }
    }

    fun submitUserDeviceOptionRequest(
        schoolIdOrEmail: String,
        password: String,
        option: SchoolRepository.UserDeviceOption,
        requestedMaxDevices: Int = 2,
        userNote: String = "",
        onResult: (Result<SchoolRepository.UserDeviceOptionResult>) -> Unit
    ) {
        viewModelScope.launch {
            val telemetry = appContext?.let { com.example.ui.security.SecurityNotificationHelper.captureDeviceInfo(it) }
            val devId = repository.getOrCreateDeviceFingerprintId()
            val res = repository.submitUserDeviceOptionRequest(
                schoolIdOrEmail = schoolIdOrEmail,
                password = password,
                option = option,
                requestedMaxDevices = requestedMaxDevices,
                userNote = userNote,
                deviceId = devId,
                deviceModel = telemetry?.manufacturerModel.orEmpty(),
                locationLabel = telemetry?.locationLabel.orEmpty()
            )
            res.onSuccess { info ->
                flushLiveWorkspaceNow()
                emitMessage(info.statusMessage)
            }.onFailure { err ->
                emitMessage(err.message ?: "Request failed.")
            }
            onResult(res)
        }
    }

    fun requestDeviceChangeWithOtp(
        identifier: String,
        currentDeviceLabel: String,
        newDeviceLabel: String,
        reason: String,
        onResult: (Result<SchoolRepository.DeviceChangeOtpIssued>) -> Unit
    ) {
        viewModelScope.launch {
            val telemetry = appContext?.let { com.example.ui.security.SecurityNotificationHelper.captureDeviceInfo(it) }
            val devId = repository.getOrCreateDeviceFingerprintId()
            val resolvedNewLabel = newDeviceLabel.trim().ifBlank { telemetry?.manufacturerModel.orEmpty().ifBlank { "New Android Device" } }
            val res = repository.requestDeviceChangeWithOtp(
                identifier = identifier,
                currentDeviceLabel = currentDeviceLabel,
                newDeviceLabel = resolvedNewLabel,
                reason = reason,
                newDeviceId = devId,
                locationLabel = telemetry?.locationLabel.orEmpty()
            )
            res.onSuccess { issued ->
                runCatching { cloudRepository.upsertDeviceChangeRequest(issued.request) }
                flushLiveWorkspaceNow()
                emitMessage("6-digit verification code generated. Expires in 10 minutes.")
            }.onFailure { err ->
                emitMessage(err.message ?: "Unable to request device change.")
            }
            onResult(res)
        }
    }

    fun verifyDeviceChangeOtpAndRebind(
        requestId: String,
        identifier: String,
        otpCode: String,
        newDeviceLabel: String,
        onResult: (Result<UserAccountEntity>) -> Unit
    ) {
        viewModelScope.launch {
            val devId = repository.getOrCreateDeviceFingerprintId()
            val res = repository.verifyDeviceChangeOtpAndRebind(
                requestId = requestId,
                identifier = identifier,
                rawOtpCode = otpCode,
                newDeviceId = devId,
                newDeviceLabel = newDeviceLabel
            )
            res.onSuccess { user ->
                runCatching {
                    val regJson = repository.getRevokedRegistry().toJson()
                    cloudRepository.publishRevokedRegistry(regJson)
                }
                flushLiveWorkspaceNow()
                emitMessage("Verified! Old device revoked and this device is now bound to ${user.fullName}.")
            }.onFailure { err ->
                emitMessage(err.message ?: "Verification failed.")
            }
            onResult(res)
        }
    }

    fun approveDeviceChangeRequestByOwner(requestId: String) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.approveDeviceChangeRequestByOwner(requestId, actor)
                .onSuccess { user ->
                    runCatching {
                        cloudRepository.updateDeviceChangeRequestStatus(
                            requestId = requestId,
                            status = com.example.data.repository.DeviceChangeRequestRecord.STATUS_APPROVED,
                            resolvedBy = actor.fullName
                        )
                    }
                    runCatching {
                        val regJson = repository.getRevokedRegistry().toJson()
                        cloudRepository.publishRevokedRegistry(regJson)
                    }
                    flushLiveWorkspaceNow()
                    emitMessage("Approved device change for ${user.fullName}. Old device revoked.")
                }
                .onFailure { emitMessage(it.message ?: "Failed to approve device change.") }
        }
    }

    fun rejectDeviceChangeRequestByOwner(requestId: String) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.rejectDeviceChangeRequestByOwner(requestId, actor)
                .onSuccess {
                    runCatching {
                        cloudRepository.updateDeviceChangeRequestStatus(
                            requestId = requestId,
                            status = com.example.data.repository.DeviceChangeRequestRecord.STATUS_REJECTED,
                            resolvedBy = actor.fullName
                        )
                    }
                    flushLiveWorkspaceNow()
                    emitMessage("Device-change request rejected.")
                }
                .onFailure { emitMessage(it.message ?: "Failed to reject device change.") }
        }
    }

    fun onRouteVisited(route: String) {
        if (route.isBlank() || route.contains("{") || route == "auth") return
        verifyActiveSessionOrForceSignOut(fetchCloudFirst = false)
        viewModelScope.launch {
            repository.saveLastRoute(route)
            liveSyncRequests.tryEmit(Unit)
        }
    }

    fun todayDate(): String = repository.todayDate()
    fun currentRole(): UserRole? = activeUser.value?.let { raw ->
        enumValues<UserRole>().firstOrNull { it.name == raw.role }
    }
    fun isSingleOwner(): Boolean {
        val u = activeUser.value ?: return false
        return u.isSingleOwnerAccount()
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.setAppLanguageCode(language.code)
            // Item #13: Do NOT play "SubhanAllah" on language switch; speak the language confirmation in that language!
            val confirmation = when (language) {
                AppLanguage.HAUSA -> "An canza yaren manhaja zuwa Hausa."
                AppLanguage.ARABIC -> "تم تغيير لغة التطبيق إلى العربية."
                AppLanguage.ENGLISH -> "App language switched to English."
            }
            soundManager?.speakText(
                text = confirmation,
                language = language,
                voiceIndex = selectedVoiceIndex.value
            )
            emitMessage(confirmation)
        }
    }

    fun setSelectedVoiceIndex(index: Int, preview: Boolean = true) {
        viewModelScope.launch {
            val safeIdx = index.coerceIn(0, 9)
            repository.setSelectedVoiceIndex(safeIdx)
            soundManager?.setSelectedVoiceIndex(safeIdx)
            if (preview) {
                val lang = appLanguage.value
                val profile = com.example.ui.sound.DhVoiceCatalog.byIndex(safeIdx)
                val sample = when (lang) {
                    AppLanguage.HAUSA -> "Assalamu Alaikum. An zaɓi muryar ${profile.nameHa}."
                    AppLanguage.ARABIC -> "السلام عليكم. تم اختيار ${profile.nameAr}."
                    AppLanguage.ENGLISH -> "Assalamu Alaikum. Selected ${profile.nameEn}."
                }
                soundManager?.speakText(sample, lang, safeIdx, forceSpeak = true)
            }
        }
    }

    fun speakGuidedText(text: String, forceSpeak: Boolean = false) {
        soundManager?.speakText(
            text = text,
            language = appLanguage.value,
            voiceIndex = selectedVoiceIndex.value,
            forceSpeak = forceSpeak
        )
    }

    fun stopSpeaking() {
        soundManager?.stopSpeaking()
    }

    fun speakWelcomeSequence(
        arabicOpening: String,
        welcomeLine: String,
        arabicDua: String,
        duaTranslation: String
    ) {
        soundManager?.speakWelcomeAndDua(
            arabicOpening = arabicOpening,
            welcomeLine = welcomeLine,
            arabicDua = arabicDua,
            duaTranslation = duaTranslation,
            language = appLanguage.value,
            voiceIndex = selectedVoiceIndex.value
        )
    }

    fun setIslamicSoundsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setIslamicSoundsEnabled(enabled)
            soundManager?.setEnabled(enabled)
        }
    }

    fun previewIslamicSound(cue: IslamicSoundCue) {
        soundManager?.play(cue, forcePreview = true)
    }

    fun playIslamicSound(cue: IslamicSoundCue) {
        soundManager?.play(cue)
    }

    fun canPerform(permission: DelegatedPermission): Boolean {
        return activeUser.value?.hasPermission(permission) == true
    }

    private fun requirePermission(permission: DelegatedPermission): UserAccountEntity? {
        val actor = activeUser.value ?: return null
        val reg = revokedRegistryState.value
        val deviceRevoked = actor.boundDeviceId.isNotBlank() &&
            !com.example.data.repository.UserDevicePolicyHelper.isMultiDevicePolicy(actor.boundDeviceId) &&
            reg.isDeviceRevoked(actor.boundDeviceId)
        if (!actor.isSingleOwnerAccount() && (
                deviceRevoked || reg.isUserRevoked(
                    schoolIdNo = actor.schoolIdNo,
                    email = actor.email,
                    connectedGoogleEmail = actor.connectedGoogleEmail,
                    userId = actor.id.toString()
                )
                )
        ) {
            clearSensitiveInMemoryState()
            viewModelScope.launch {
                repository.forceClearSessionForRemoval(com.example.data.repository.ACCOUNT_OR_DEVICE_REMOVED_MESSAGE)
                runCatching { cloudRepository.setCloudPortalSessionActive(active = false, lastRoute = "home") }
            }
            emitMessage(com.example.data.repository.ACCOUNT_OR_DEVICE_REMOVED_MESSAGE)
            return null
        }
        verifyActiveSessionOrForceSignOut(fetchCloudFirst = false)
        if (!actor.hasPermission(permission)) {
            soundManager?.play(IslamicSoundCue.WARNING_ALERT)
            emitMessage("Owner permission required for: ${permission.label} (Izinin Owner kaɗai).")
            return null
        }
        return actor
    }

    fun emitMessage(msg: String) {
        _toastMessage.tryEmit(msg)
    }

    // ID-Based Portal Auth (Owner-registered accounts only)
    fun signIn(
        schoolIdOrOwnerIdentifier: String,
        password: String,
        verifiedGoogleEmail: String = "",
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {},
        onChallenge: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val deviceId = repository.getOrCreateDeviceFingerprintId()
            val telemetry = appContext?.let { ctx ->
                runCatching {
                    com.example.ui.security.SecurityNotificationHelper.captureDeviceInfo(ctx)
                }.getOrNull()
            }
            val cleanIdInput = schoolIdOrOwnerIdentifier.trim()
            val isOwnerLoginInput = cleanIdInput.equals(SchoolRepository.OWNER_EMAIL, ignoreCase = true) ||
                cleanIdInput.equals(SchoolRepository.OWNER_ID, ignoreCase = true) ||
                cleanIdInput.equals(SchoolRepository.LEGACY_OWNER_ID, ignoreCase = true)

            // Cross-device account sync: ALWAYS fetch the latest protected record from Firestore
            // /portal_accounts/{schoolIdNo} for non-Owner School IDs so password resets, reactivations,
            // role updates, and Owner device-lock clears propagate immediately across devices.
            val cleanGoogleEmail = verifiedGoogleEmail.trim().lowercase(java.util.Locale.US)
            if (!isOwnerLoginInput && !cleanIdInput.contains("@") && cleanIdInput.isNotBlank()) {
                val localCandidate = repository.findLocalUserBySchoolId(cleanIdInput)
                val cloudLookup = cloudRepository.fetchPortalAccountBySchoolId(cleanIdInput)
                cloudLookup.onSuccess { remoteAccount ->
                    if (remoteAccount != null) {
                        repository.upsertPortalAccountFromCloud(remoteAccount)
                    }
                }.onFailure { err ->
                    val fsCode = (err as? com.google.firebase.firestore.FirebaseFirestoreException)?.code
                    val isPermissionDenied = fsCode == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED
                    val isNetworkIssue = fsCode == com.google.firebase.firestore.FirebaseFirestoreException.Code.UNAVAILABLE ||
                        fsCode == com.google.firebase.firestore.FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ||
                        err is java.io.IOException
                    if (isPermissionDenied) {
                        val localMatchesGoogle = localCandidate != null &&
                            localCandidate.isOwnerApproved &&
                            SchoolRepository.isRealPasswordHash(localCandidate.passwordHash, localCandidate.salt) &&
                            (localCandidate.connectedGoogleEmail.isBlank() ||
                                localCandidate.connectedGoogleEmail.equals(cleanGoogleEmail, ignoreCase = true))
                        if (!localMatchesGoogle) {
                            val msg = when (appLanguage.value) {
                                AppLanguage.HAUSA -> "Wannan School ID an riga an kunna shi a wani asusun Google ko wata waya. Tuntuɓi Mai Makaranta (Owner) don buɗe kulle."
                                AppLanguage.ARABIC -> "تم تفعيل هذا المعرف بالفعل على حساب Google أو جهاز آخر. تواصل مع المالك لإعادة الربط."
                                AppLanguage.ENGLISH -> "This School ID is already activated on another Google account or device. Contact the School Owner to clear the device lock."
                            }
                            speakGuidedText(msg)
                            emitMessage(msg)
                            onError(msg)
                            return@launch
                        }
                    } else if (isNetworkIssue && localCandidate == null) {
                        val msg = when (appLanguage.value) {
                            AppLanguage.HAUSA -> "Ba a iya haɗuwa da database ba. Duba intanet ɗinka ka sake gwadawa."
                            AppLanguage.ARABIC -> "تعذر الاتصال بقاعدة البيانات. تحقق من اتصال الإنترنت وحاول مرة أخرى."
                            AppLanguage.ENGLISH -> "Database connection failed. Please check your internet connection and try again."
                        }
                        speakGuidedText(msg)
                        emitMessage(msg)
                        onError(msg)
                        return@launch
                    }
                }
            }

            val result = repository.signIn(
                schoolIdOrOwnerIdentifier = cleanIdInput,
                password = password,
                verifiedGoogleEmail = cleanGoogleEmail,
                deviceId = deviceId,
                deviceModel = telemetry?.manufacturerModel.orEmpty(),
                osVersion = telemetry?.osVersion.orEmpty(),
                locationLabel = telemetry?.locationLabel.orEmpty()
            )
            result.onSuccess {
                _activeLoginChallenge.value = null
                _sessionCredentialsVerified.value = true
                if (telemetry != null) {
                    repository.saveDeviceMetadata(
                        com.example.data.repository.DeviceMetadataRecord(
                            deviceId = deviceId,
                            deviceName = telemetry.deviceName.ifBlank { telemetry.manufacturerModel },
                            manufacturer = telemetry.manufacturer,
                            model = telemetry.model,
                            boardHardware = telemetry.boardHardware,
                            platform = telemetry.platformLabel,
                            osVersion = telemetry.osVersion,
                            viewportInfo = telemetry.viewportInfo,
                            timeZoneId = telemetry.timeZoneId,
                            languageTag = telemetry.languageTag,
                            capturedAt = System.currentTimeMillis(),
                            lastSeenLabel = telemetry.locationLabel
                        )
                    )
                }
                if (!it.isSingleOwnerAccount() && it.schoolIdNo.isNotBlank()) {
                    val bindRes = cloudRepository.claimPortalAccountBinding(it.schoolIdNo, deviceId)
                    if (bindRes.isFailure) {
                        emitMessage("Signed in locally. Could not finish cloud device binding — please retry online.")
                    }
                } else if (it.isSingleOwnerAccount()) {
                    cloudRepository.syncAllLocalPortalAccounts(repository.getAllUsersSync())
                }
                val lang = appLanguage.value
                val msg = if (it.isOwnerApproved || it.isSingleOwnerAccount()) {
                    when (lang) {
                        AppLanguage.HAUSA -> "Assalamu Alaikum, ${it.fullName}"
                        AppLanguage.ARABIC -> "السلام عليكم، ${it.fullName}"
                        AppLanguage.ENGLISH -> "Assalamu Alaikum, ${it.fullName}"
                    }
                } else {
                    when (lang) {
                        AppLanguage.HAUSA -> "An karɓi buƙatar ku. Ana jiran amincewar Owner."
                        AppLanguage.ARABIC -> "تم تسجيل الدخول. بانتظار موافقة المالك."
                        AppLanguage.ENGLISH -> "Signed in. Awaiting Owner approval."
                    }
                }
                emitMessage(msg)
                flushLiveWorkspaceNow()
                cloudRepository.setCloudPortalSessionActive(
                    active = true,
                    lastRoute = repository.getLastRouteOnce()
                )
                onSuccess()
            }.onFailure { err ->
                if (err is SchoolRepository.OwnerDeviceChallengeRequiredException) {
                    val challenge = repository.createOwnerDeviceChallenge(
                        requestingDeviceId = err.requestingDeviceId,
                        requestingDeviceName = err.requestingDeviceName,
                        requestingOsVersion = telemetry?.osVersion.orEmpty(),
                        locationLabel = telemetry?.locationLabel.orEmpty()
                    )
                    _activeLoginChallenge.value = challenge
                    appContext?.let { ctx ->
                        runCatching {
                            com.example.ui.security.SecurityNotificationHelper.postOwnerDeviceChallengeNotification(
                                context = ctx,
                                requestingDeviceName = challenge.requestingDeviceName,
                                matchingCode = challenge.expectedCode
                            )
                        }
                    }
                    emitMessage(
                        when (appLanguage.value) {
                            AppLanguage.HAUSA -> "An tura lambar tabbatarwa ta lambobi 2 zuwa wayar Owner ta farko."
                            AppLanguage.ARABIC -> "تم إرسال رمز التحقق المكون من رقمين إلى جهاز المالك الأول."
                            AppLanguage.ENGLISH -> "2-digit verification code sent to your primary Owner device."
                        }
                    )
                    onChallenge()
                } else {
                    val isNetworkError = err.message.orEmpty().contains("connection failed", ignoreCase = true) ||
                        err.message.orEmpty().contains("check your internet", ignoreCase = true)
                    if (!isNetworkError) {
                        appContext?.let { ctx ->
                            runCatching {
                                val failureType = com.example.ui.security.SecurityNotificationHelper.classifyLoginFailure(err.message)
                                com.example.ui.security.SecurityNotificationHelper.postIntrusionAlertNotification(
                                    context = ctx,
                                    failureType = failureType,
                                    deviceModel = telemetry?.manufacturerModel ?: "Device",
                                    language = appLanguage.value
                                )
                            }
                        }
                    }
                    val message = err.message ?: when (appLanguage.value) {
                        AppLanguage.HAUSA -> "Shiga bai yi nasara ba. Duba lambar shiga da kalmar sirri."
                        AppLanguage.ARABIC -> "فشل تسجيل الدخول. تحقق من المعرف وكلمة المرور."
                        AppLanguage.ENGLISH -> "Sign in failed. Please check your School ID and Password."
                    }
                    speakGuidedText(message)
                    emitMessage(message)
                    onError(message)
                }
            }
        }
    }

    fun respondToOwnerDeviceChallenge(challenge: LoginChallengeEntity, selectedCode: String, onApproved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.respondToOwnerDeviceChallenge(challenge, selectedCode).onSuccess { approved ->
                _activeLoginChallenge.value = null
                if (approved) {
                    emitMessage(
                        when (appLanguage.value) {
                            AppLanguage.HAUSA -> "An amince da wannan na'urar Owner lafiya."
                            AppLanguage.ARABIC -> "تمت الموافقة على جهاز المالك بنجاح."
                            AppLanguage.ENGLISH -> "Owner device approved successfully."
                        }
                    )
                    onApproved()
                } else {
                    emitMessage(
                        when (appLanguage.value) {
                            AppLanguage.HAUSA -> "Lambar ba ta yi daidai ba. An soke shiga."
                            AppLanguage.ARABIC -> "الرمز غير مطابق. تم رفض الدخول."
                            AppLanguage.ENGLISH -> "Code did not match. Sign-in denied."
                        }
                    )
                }
            }
        }
    }

    fun dismissActiveChallenge() {
        _activeLoginChallenge.value = null
    }

    fun approvePendingMemberWithCredentials(
        target: UserAccountEntity,
        assignedId: String,
        assignedPassword: String,
        onSuccess: () -> Unit = {}
    ) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.approvePendingRegistrationWithCredentials(actor, target, assignedId, assignedPassword)
                .onSuccess { updated ->
                    val cloudMatch = findCloudUserMatch(updated)
                    if (cloudMatch != null) {
                        val targetCloudId = cloudMatch.userId.ifBlank { cloudMatch.id }
                        val resolvedRole = enumValues<UserRole>().firstOrNull { it.name == updated.role } ?: UserRole.STUDENT
                        cloudRepository.updateUserRoleAsAdmin(
                            targetUserId = targetCloudId,
                            role = resolvedRole,
                            linkedStudentCodesCsv = updated.linkedStudentCodesCsv,
                            schoolIdNo = updated.schoolIdNo,
                            delegatedPermissionsCsv = updated.delegatedPermissionsCsv,
                            canViewReports = updated.canViewReports,
                            canEditRecords = updated.canEditRecords,
                            canApproveRecords = updated.canApproveRecords,
                            canDeleteRecords = updated.canDeleteRecords,
                            activeStatus = true,
                            ownerApproved = true
                        )
                        cloudRepository.approveUserAsOwner(
                            targetUserId = targetCloudId,
                            approved = true
                        )
                    }
                    val cloudSyncRes = cloudRepository.upsertPortalAccount(updated, clearBinding = false)
                    flushLiveWorkspaceNow()
                    val msg = if (cloudSyncRes.isSuccess) {
                        when (appLanguage.value) {
                            AppLanguage.HAUSA -> "An amince da ${updated.fullName}. ID: ${updated.schoolIdNo} (An tura zuwa Cloud ✓)"
                            AppLanguage.ARABIC -> "تمت الموافقة على ${updated.fullName}. المعرف: ${updated.schoolIdNo} ✓"
                            AppLanguage.ENGLISH -> "Activated ${updated.fullName} (ID: ${updated.schoolIdNo}). Ready to log in across devices ✓"
                        }
                    } else {
                        "Activated locally (${updated.schoolIdNo}), but cloud sync failed (${cloudSyncRes.exceptionOrNull()?.message ?: "offline"}). Re-sync when online."
                    }
                    speakGuidedText(msg)
                    emitMessage(msg)
                    onSuccess()
                }.onFailure {
                    val err = it.message ?: "Approval failed"
                    speakGuidedText(err)
                    emitMessage(err)
                }
        }
    }

    fun changeOwnerPassword(newPassword: String, onSuccess: () -> Unit = {}) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.changeOwnerPassword(actor, newPassword)
                .onSuccess {
                    flushLiveWorkspaceNow()
                    val msg = when (appLanguage.value) {
                        AppLanguage.HAUSA -> "An sabunta kalmar sirrin Owner lafiya."
                        AppLanguage.ARABIC -> "تم تغيير كلمة مرور المالك بنجاح."
                        AppLanguage.ENGLISH -> "Owner password changed successfully."
                    }
                    speakGuidedText(msg)
                    emitMessage(msg)
                    onSuccess()
                }.onFailure { emitMessage(it.message ?: "Failed to update Owner password") }
        }
    }

    fun recoverOwnerAccess(
        recoveryInput: String,
        verifiedGoogleEmail: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val devId = repository.getOrCreateDeviceFingerprintId()
            val devModel = appContext?.let { ctx ->
                runCatching {
                    com.example.ui.security.SecurityNotificationHelper.captureDeviceInfo(ctx).manufacturerModel
                }.getOrNull()
            } ?: "Recovered Device"
            repository.recoverOwnerPasswordAndTrustCurrentDevice(
                recoveryInput = recoveryInput,
                deviceId = devId,
                deviceModel = devModel,
                verifiedGoogleEmail = verifiedGoogleEmail
            )
                .onSuccess {
                    _sessionCredentialsVerified.value = true
                    flushLiveWorkspaceNow()
                    emitMessage(
                        when (appLanguage.value) {
                            AppLanguage.HAUSA -> "An dawo da na'urar Mai Makaranta (ID da kalmar sirri suna nan a tsaye)."
                            AppLanguage.ARABIC -> "تمت استعادة جهاز المالك الأساسي مع بقاء بيانات الدخول الثابتة."
                            AppLanguage.ENGLISH -> "Owner primary device recovered (fixed Owner ID and password unchanged)."
                        }
                    )
                    onSuccess()
                }.onFailure {
                    val err = it.message ?: "Recovery failed"
                    speakGuidedText(err)
                    emitMessage(err)
                    onError(err)
                }
        }
    }

    fun generateOwnerTransferCode(
        onGenerated: (String) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            val devId = repository.getOrCreateDeviceFingerprintId()
            val telemetry = appContext?.let { ctx ->
                runCatching {
                    com.example.ui.security.SecurityNotificationHelper.captureDeviceInfo(ctx)
                }.getOrNull()
            }
            repository.generateOwnerDeviceTransferCode(
                actor = actor,
                deviceId = devId,
                deviceModel = telemetry?.manufacturerModel.orEmpty(),
                osVersion = telemetry?.osVersion.orEmpty()
            ).onSuccess { bundle ->
                _activeTransferCode.value = bundle.rawCode
                _activeTransferExpiresAtMillis.value = bundle.record.expiresAtMillis
                val cloudRes = cloudRepository.saveOwnerDeviceTransfer(bundle.recordJson)
                val msg = when {
                    cloudRes.isSuccess -> when (appLanguage.value) {
                        AppLanguage.HAUSA -> "An ƙirƙiri lambar transfer (tana aiki na minti 10)."
                        AppLanguage.ARABIC -> "تم إنشاء رمز النقل (صالح لمدة ١٠ دقائق)."
                        AppLanguage.ENGLISH -> "Transfer code ready (valid for 10 minutes)."
                    }
                    else -> when (appLanguage.value) {
                        AppLanguage.HAUSA -> "An ƙirƙiri code a na'ura amma babu internet don tura wa Device 2."
                        AppLanguage.ARABIC -> "تم إنشاء الرمز محلياً ولكن يلزم الاتصال بالإنترنت لنقل الجهاز."
                        AppLanguage.ENGLISH -> "Code generated locally, but internet is required to sync to Device 2."
                    }
                }
                emitMessage(msg)
                onGenerated(bundle.rawCode)
            }.onFailure { err ->
                val msg = err.message ?: "Unable to generate transfer code"
                emitMessage(msg)
                onError(msg)
            }
        }
    }

    fun cancelOwnerTransferCode() {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.cancelOwnerDeviceTransfer(actor).onSuccess { cancelledJson ->
                _activeTransferCode.value = null
                _activeTransferExpiresAtMillis.value = 0L
                if (!cancelledJson.isNullOrBlank()) {
                    cloudRepository.saveOwnerDeviceTransfer(cancelledJson)
                }
                emitMessage(
                    when (appLanguage.value) {
                        AppLanguage.HAUSA -> "An soke lambar transfer."
                        AppLanguage.ARABIC -> "تم إلغاء رمز النقل."
                        AppLanguage.ENGLISH -> "Device transfer code cancelled."
                    }
                )
            }.onFailure { err ->
                val msg = err.message ?: "Unable to cancel transfer"
                emitMessage(msg)
            }
        }
    }

    fun resetAllUsersFromAllDevices(onDone: () -> Unit = {}) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.resetAllUsersFromAllDevicesByOwner(actor).onSuccess {
                _activeTransferCode.value = null
                _activeTransferExpiresAtMillis.value = 0L
                _sessionCredentialsVerified.value = false
                runCatching {
                    val clearedJson = repository.exportLiveSyncSnapshotJson()
                    cloudRepository.saveLiveAppState(
                        payloadJson = clearedJson,
                        portalSessionActive = false,
                        lastRoute = "home",
                        version = 5L
                    )
                    cloudRepository.saveOwnerDeviceTransfer("")
                }
                val msg = when (appLanguage.value) {
                    AppLanguage.HAUSA -> "An cire dukkan users (har da Owner) daga dukkan devices. Kowa zai sake yin rijista a waya 1 ta farko."
                    AppLanguage.ARABIC -> "تم فك ارتباط جميع المستخدمين (بما في ذلك المالك) من جميع الأجهزة لإعادة التسجيل على جهاز واحد فقط."
                    AppLanguage.ENGLISH -> "All users (including Owner) removed from all devices. Everyone will register on their 1st device at next login."
                }
                speakGuidedText(msg, forceSpeak = true)
                emitMessage(msg)
                onDone()
            }.onFailure { err ->
                emitMessage(err.message ?: "Unable to reset devices")
            }
        }
    }

    fun transferOwnerFromDevice1ToDevice2(
        ownerIdInput: String,
        password: String,
        transferCode: String,
        verifiedGoogleEmail: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val newDevId = repository.getOrCreateDeviceFingerprintId()
            val telemetry = appContext?.let { ctx ->
                runCatching {
                    com.example.ui.security.SecurityNotificationHelper.captureDeviceInfo(ctx)
                }.getOrNull()
            }
            val remoteJson = runCatching {
                cloudRepository.loadOwnerDeviceTransfer().getOrNull()
            }.getOrNull()

            repository.completeOwnerDeviceTransfer(
                ownerIdInput = ownerIdInput,
                password = password,
                transferCode = transferCode,
                verifiedGoogleEmail = verifiedGoogleEmail,
                newDeviceId = newDevId,
                newDeviceModel = telemetry?.manufacturerModel.orEmpty(),
                newOsVersion = telemetry?.osVersion.orEmpty(),
                locationLabel = telemetry?.locationLabel.orEmpty(),
                remoteRecordJson = remoteJson
            ).onSuccess { bundle ->
                _sessionCredentialsVerified.value = true
                // Push USED status immediately so Device 1 auto-signs out!
                cloudRepository.saveOwnerDeviceTransfer(bundle.updatedRecordJson)
                flushLiveWorkspaceNow()
                cloudRepository.setCloudPortalSessionActive(
                    active = true,
                    lastRoute = repository.getLastRouteOnce()
                )
                val msg = when (appLanguage.value) {
                    AppLanguage.HAUSA -> "An kammala transfer! Wannan na'urar (Device 2) ita ce wayar Owner ta farko yanzu."
                    AppLanguage.ARABIC -> "تم نقل الحساب بنجاح! هذا الجهاز هو جهاز المالك الأساسي الآن."
                    AppLanguage.ENGLISH -> "Transfer complete! This device (Device 2) is now your single Owner device."
                }
                speakGuidedText(msg, forceSpeak = true)
                emitMessage(msg)
                onSuccess()
            }.onFailure { err ->
                val msg = err.message ?: "Device transfer failed"
                speakGuidedText(msg)
                emitMessage(msg)
                onError(msg)
            }
        }
    }

    fun registerUserByOwner(
        fullName: String,
        role: UserRole,
        requestedSchoolIdNo: String = "",
        phone: String = "",
        email: String = "",
        gender: String = "",
        dateOfBirth: String = "",
        homeAddress: String = "",
        classOrDepartment: String = "",
        linkedStudentCodesCsv: String = "",
        password: String,
        branchId: Long = 1L,
        delegatedPermissions: Set<DelegatedPermission> = emptySet(),
        onSuccess: (UserAccountEntity) -> Unit = {}
    ) {
        val actor = activeUser.value ?: return
        val allowed = actor.isSingleOwnerAccount() ||
            (role == UserRole.STUDENT && actor.hasPermission(DelegatedPermission.MANAGE_STUDENTS))
        if (!allowed) {
            val msg = when (appLanguage.value) {
                AppLanguage.HAUSA -> "Izinin Owner kaɗai ake buƙata don yin wannan rijista."
                AppLanguage.ARABIC -> "موافقة المالك مطلوبة لتسجيل هذا الحساب."
                AppLanguage.ENGLISH -> "Owner authorization is required to register this account."
            }
            speakGuidedText(msg)
            emitMessage(msg)
            return
        }
        viewModelScope.launch {
            repository.registerUserByOwner(
                actor = actor,
                fullName = fullName,
                role = role,
                requestedSchoolIdNo = requestedSchoolIdNo,
                phone = phone,
                email = email,
                gender = gender,
                dateOfBirth = dateOfBirth,
                homeAddress = homeAddress,
                classOrDepartment = classOrDepartment,
                linkedStudentCodesCsv = linkedStudentCodesCsv,
                password = password,
                branchId = branchId,
                delegatedPermissions = delegatedPermissions
            ).onSuccess { saved ->
                val cloudSyncRes = if (actor.isSingleOwnerAccount()) {
                    cloudRepository.upsertPortalAccount(saved, clearBinding = false)
                } else {
                    Result.success(Unit)
                }
                flushLiveWorkspaceNow()
                val msg = if (actor.isSingleOwnerAccount()) {
                    if (cloudSyncRes.isSuccess) {
                        when (appLanguage.value) {
                            AppLanguage.HAUSA -> "An gama rijistar ${saved.fullName}. ID: ${saved.schoolIdNo} (An tura zuwa Cloud ✓)."
                            AppLanguage.ARABIC -> "تم تسجيل ${saved.fullName}. المعرف: ${saved.schoolIdNo} (مزامنة السحابة تمت ✓)."
                            AppLanguage.ENGLISH -> "Account activated for ${saved.fullName} (ID: ${saved.schoolIdNo}). Ready to log in across devices ✓"
                        }
                    } else {
                        "Registered locally (${saved.schoolIdNo}), but cloud sync failed (${cloudSyncRes.exceptionOrNull()?.message ?: "offline"}). Sync when online so they can log in on another phone."
                    }
                } else {
                    when (appLanguage.value) {
                        AppLanguage.HAUSA -> "An aika rijistar ${saved.fullName}. Ba zai iya shiga ba har sai Owner ya tabbatar kuma ya ba shi ID da Password."
                        AppLanguage.ARABIC -> "تم إرسال طلب تسجيل ${saved.fullName}. لا يمكن تسجيل الدخول قبل اعتماد المالك وإصدار البيانات."
                        AppLanguage.ENGLISH -> "Submitted ${saved.fullName}. Login stays disabled until the Owner approves and issues ID & Password."
                    }
                }
                speakGuidedText(msg)
                emitMessage(msg)
                onSuccess(saved)
            }.onFailure {
                val err = it.message ?: "Registration failed"
                speakGuidedText(err)
                emitMessage(err)
            }
        }
    }

    fun resetUserPasswordByOwner(target: UserAccountEntity, newPassword: String, onSuccess: () -> Unit = {}) {
        val actor = activeUser.value ?: return
        if (!actor.isSingleOwnerAccount()) {
            emitMessage("Only the School Owner can reset member passwords.")
            return
        }
        viewModelScope.launch {
            repository.resetUserPasswordByOwner(target, newPassword, actor)
                .onSuccess {
                    val refreshed = repository.findLocalUserById(target.id)
                        ?: repository.findLocalUserBySchoolId(target.schoolIdNo)
                    val cloudSyncRes = if (refreshed != null) {
                        cloudRepository.upsertPortalAccount(refreshed, clearBinding = false)
                    } else {
                        Result.failure(IllegalStateException("Account record not found for cloud sync."))
                    }
                    flushLiveWorkspaceNow()
                    if (cloudSyncRes.isSuccess) {
                        emitMessage("Password updated & synced to cloud for ${target.fullName} (${target.schoolIdNo}) ✓")
                    } else {
                        emitMessage("Password updated locally for ${target.fullName}, but cloud sync failed (${cloudSyncRes.exceptionOrNull()?.message ?: "offline"}). Re-sync online.")
                    }
                    onSuccess()
                }
                .onFailure { emitMessage(it.message ?: "Password update failed") }
        }
    }

    fun revealUserPasswordForOwner(
        target: UserAccountEntity,
        onResult: (decryptedPassword: String?, error: String?) -> Unit
    ) {
        val actor = activeUser.value ?: return
        if (!actor.isSingleOwnerAccount()) {
            onResult(null, "Only the School Owner may view member passwords.")
            return
        }
        viewModelScope.launch {
            repository.revealUserPasswordForOwner(target, actor)
                .onSuccess { plain -> onResult(plain, null) }
                .onFailure { err -> onResult(null, err.message ?: "Unable to decrypt password.") }
        }
    }

    /**
     * Generates ONLY the role-prefixed School ID suggestion for Owner convenience.
     * Passwords are NEVER auto-generated and must always be typed & confirmed 3x manually.
     */
    fun generateSuggestedSchoolIdForOwner(role: UserRole, onResult: (String) -> Unit) {
        if (!isSingleOwner()) return
        viewModelScope.launch {
            val id = repository.generateNextSchoolIdNo(role)
            onResult(id)
        }
    }

    fun setVideoAutoPlay(enabled: Boolean) {
        viewModelScope.launch { repository.setVideoAutoPlay(enabled) }
    }

    fun setVideoAutoScroll(enabled: Boolean) {
        viewModelScope.launch { repository.setVideoAutoScroll(enabled) }
    }

    fun setTtsSpeechRate(rate: Float) {
        viewModelScope.launch { repository.setTtsSpeechRate(rate) }
    }

    fun setTtsPitch(pitch: Float) {
        viewModelScope.launch { repository.setTtsPitch(pitch) }
    }

    fun setTtsAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { repository.setTtsAutoSpeak(enabled) }
    }

    fun setConfirmBeforeActions(enabled: Boolean) {
        viewModelScope.launch { repository.setConfirmBeforeActions(enabled) }
    }

    fun updateExtendedSettings(updated: com.example.data.local.ExtendedSettingsPrefs) {
        soundManager?.setQuietHoursSuppressed(
            com.example.ui.security.SecurityNotificationHelper.isWithinQuietHours(
                updated.quietHoursEnabled,
                updated.quietHoursLabel
            )
        )
        viewModelScope.launch { repository.updateExtendedSettings(updated) }
    }

    fun isTtsEngineReady(): Boolean = soundManager?.isTtsInitialized() == true

    fun isArabicTtsAvailable(): Boolean = soundManager?.isArabicSupported() == true

    fun sendTestNotification() {
        val ctx = appContext ?: return
        val ext = extendedSettingsPrefs.value
        val sent = com.example.ui.security.SecurityNotificationHelper.postTestNotification(
            context = ctx,
            language = appLanguage.value,
            quietHoursEnabled = ext.quietHoursEnabled,
            quietHoursLabel = ext.quietHoursLabel
        )
        emitMessage(
            if (sent) {
                when (appLanguage.value) {
                    AppLanguage.HAUSA -> "An tura gwajin sanarwa lafiya ✓"
                    AppLanguage.ARABIC -> "تم إرسال إشعار الاختبار بنجاح ✓"
                    AppLanguage.ENGLISH -> "Test notification sent ✓"
                }
            } else {
                when (appLanguage.value) {
                    AppLanguage.HAUSA -> "Sanarwa tana rufe a saitunan waya. Danna 'Allow' ko 'Fix' a sashin Izini."
                    AppLanguage.ARABIC -> "الإشعارات معطلة في إعدادات الجهاز. افتح الصلاحيات لتفعيلها."
                    AppLanguage.ENGLISH -> "Notifications are disabled in system settings. Enable them in Permissions."
                }
            }
        )
    }

    fun repairSoundAndNotifications() {
        soundManager?.reinitializeTts()
        soundManager?.play(IslamicSoundCue.SUCCESS_ACTION, forcePreview = true)
        val ctx = appContext
        val ext = extendedSettingsPrefs.value
        val notifOk = if (ctx != null) {
            com.example.ui.security.SecurityNotificationHelper.ensureChannels(ctx)
            com.example.ui.security.SecurityNotificationHelper.postTestNotification(
                context = ctx,
                language = appLanguage.value,
                quietHoursEnabled = ext.quietHoursEnabled,
                quietHoursLabel = ext.quietHoursLabel
            )
        } else false
        emitMessage(
            when (appLanguage.value) {
                AppLanguage.HAUSA -> if (notifOk) "An gyara sauti (TTS) da sanarwa ✓" else "An gyara sauti (TTS). Kunna izinin sanarwa a saitunan waya."
                AppLanguage.ARABIC -> if (notifOk) "تم إصلاح الصوت والإشعارات ✓" else "تم إعادة تشغيل الصوت. يرجى تفعيل إذن الإشعارات."
                AppLanguage.ENGLISH -> if (notifOk) "Sound engine & notifications repaired ✓" else "Sound engine restarted. Enable notification permission in settings."
            }
        )
    }

    fun pushWorkspaceToCloudByOwner() {
        val actor = activeUser.value ?: return
        if (!actor.isSingleOwnerAccount()) {
            emitMessage("Only the School Owner can run cloud repair sync.")
            return
        }
        viewModelScope.launch {
            runCatching {
                val json = repository.exportLiveSyncSnapshotJson()
                val route = repository.getLastRouteOnce()
                val syncedPortalCount = cloudRepository.syncAllLocalPortalAccounts(repository.getAllUsersSync()).getOrDefault(0)
                cloudRepository.saveLiveAppState(
                    payloadJson = json,
                    portalSessionActive = _sessionCredentialsVerified.value,
                    lastRoute = route,
                    version = 5L
                ).getOrThrow()
                syncedPortalCount
            }.onSuccess { syncedPortalCount ->
                emitMessage(
                    when (appLanguage.value) {
                        AppLanguage.HAUSA -> "An tura duka bayanai zuwa Cloud lafiya ✓ (Asusun shiga: $syncedPortalCount)"
                        AppLanguage.ARABIC -> "تم رفع جميع البيانات إلى السحابة بنجاح ✓ (الحسابات: $syncedPortalCount)"
                        AppLanguage.ENGLISH -> "All local records pushed to Cloud ✓ (Portal accounts synced: $syncedPortalCount)"
                    }
                )
            }.onFailure { err ->
                emitMessage(err.message ?: "Cloud push failed")
            }
        }
    }

    fun pullAndMergeCloudWorkspaceByOwner() {
        val actor = activeUser.value ?: return
        if (!actor.isSingleOwnerAccount()) {
            emitMessage("Only the School Owner can merge cloud data.")
            return
        }
        viewModelScope.launch {
            runCatching {
                val liveState = cloudRepository.loadLiveAppState().getOrNull()
                if (liveState != null && liveState.payloadJson.length > 2) {
                    repository.restoreLiveSyncSnapshotJson(liveState.payloadJson)
                    true
                } else false
            }.onSuccess { merged ->
                emitMessage(
                    if (merged) {
                        when (appLanguage.value) {
                            AppLanguage.HAUSA -> "An haɗa sabbin bayanai daga Cloud lafiya (ba a goge komai ba) ✓"
                            AppLanguage.ARABIC -> "تم دمج بيانات السحابة بأمان ✓"
                            AppLanguage.ENGLISH -> "Cloud data merged safely (nothing deleted or downgraded) ✓"
                        }
                    } else {
                        when (appLanguage.value) {
                            AppLanguage.HAUSA -> "Babu sabon snapshot a Cloud tukuna."
                            AppLanguage.ARABIC -> "لا توجد نسخة سحابية متاحة حالياً."
                            AppLanguage.ENGLISH -> "No Cloud snapshot found yet."
                        }
                    }
                )
            }.onFailure { err ->
                emitMessage(err.message ?: "Cloud merge failed")
            }
        }
    }

    fun repairOfficialDefaultsByOwner() {
        val actor = activeUser.value ?: return
        if (!actor.isSingleOwnerAccount()) return
        viewModelScope.launch {
            runCatching {
                repository.initializeDefaults()
                repository.ensureMissingDefaultTimetableSlots()
            }.onSuccess {
                emitMessage(
                    when (appLanguage.value) {
                        AppLanguage.HAUSA -> "An duba tare da gyara tsarin makaranta na asali (ba a goge bayanai ba) ✓"
                        AppLanguage.ARABIC -> "تم فحص وإصلاح الإعدادات الأساسية للمدرسة بأمان ✓"
                        AppLanguage.ENGLISH -> "Official school defaults verified and repaired safely ✓"
                    }
                )
            }.onFailure { err -> emitMessage(err.message ?: "Repair failed") }
        }
    }

    fun clearPendingLoginChallengesByOwner() {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.clearPendingLoginChallengesOnly(actor)
                .onSuccess {
                    emitMessage(
                        when (appLanguage.value) {
                            AppLanguage.HAUSA -> "An share tsoffin buƙatun shiga lafiya ✓"
                            AppLanguage.ARABIC -> "تم مسح طلبات الدخول المعلقة بنجاح ✓"
                            AppLanguage.ENGLISH -> "Stale pending login challenges cleared ✓"
                        }
                    )
                }
                .onFailure { emitMessage(it.message ?: "Action failed") }
        }
    }

    fun testDhSpeech(language: AppLanguage) {
        soundManager?.testDhSpeech(language, selectedVoiceIndex.value)
    }

    fun incrementPostShare(post: CommunityPostEntity) {
        viewModelScope.launch {
            repository.incrementPostShareCount(post)
            flushLiveWorkspaceNow()
        }
    }

    fun setPostFeedback(post: CommunityPostEntity, feedback: String) {
        viewModelScope.launch {
            repository.setPostFeedbackState(post, feedback)
            flushLiveWorkspaceNow()
            emitMessage(
                when (feedback) {
                    "INTERESTED" -> when (appLanguage.value) {
                        AppLanguage.HAUSA -> "Za mu nuna muku ƙarin abubuwa irin wannan."
                        AppLanguage.ARABIC -> "سنعرض لك المزيد من هذا النوع."
                        AppLanguage.ENGLISH -> "Marked Interested — we'll show more like this."
                    }
                    "NOT_INTERESTED" -> when (appLanguage.value) {
                        AppLanguage.HAUSA -> "An rage nuna irin wannan."
                        AppLanguage.ARABIC -> "تم تقليل عرض هذا النوع."
                        AppLanguage.ENGLISH -> "Marked Not Interested — hidden from your feed."
                    }
                    else -> "Feedback updated."
                }
            )
        }
    }

    fun createCollectionAndSave(
        collectionName: String,
        postId: Long,
        itemType: String,
        title: String,
        refKey: String
    ) {
        val user = activeUser.value ?: return
        val uid = user.schoolIdNo.ifBlank { user.email }
        if (collectionName.isBlank()) return
        viewModelScope.launch {
            val col = repository.createSavedCollection(uid, user.fullName, collectionName)
            repository.toggleSaveItemInCollection(col.id, postId, itemType, title, refKey)
            emitMessage("Saved to '${col.name}'")
        }
    }

    fun saveItemToCollection(
        collection: SavedCollectionEntity,
        postId: Long,
        itemType: String,
        title: String,
        refKey: String
    ) {
        viewModelScope.launch {
            repository.toggleSaveItemInCollection(collection.id, postId, itemType, title, refKey)
            emitMessage("Saved to '${collection.name}'")
        }
    }

    /**
     * Post-registration Google & Facebook linking allowed for any Owner-registered user
     * without permitting edits to their name, role, or school records.
     */
    fun connectSocialAccounts(googleEmail: String, facebookId: String) {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            repository.connectGoogleAndFacebook(user, googleEmail, facebookId)
                .onSuccess {
                    cloudRepository.connectSocialAccountsCloud(facebookId)
                    flushLiveWorkspaceNow()
                    emitMessage("Google & Facebook accounts linked to ID ${user.schoolIdNo.ifBlank { user.email }}.")
                }
                .onFailure { emitMessage(it.message ?: "Failed to link accounts.") }
        }
    }

    private fun clearSensitiveInMemoryState() {
        _sessionCredentialsVerified.value = false
        _activeLoginChallenge.value = null
        _activeTransferCode.value = null
        _activeTransferExpiresAtMillis.value = 0L
        soundManager?.stopSpeaking()
    }

    /**
     * Immediately locks the active session when the user leaves or backgrounds the app,
     * requiring a fresh School ID and Password login upon re-entry.
     */
    fun lockSessionOnAppLeave() {
        if (!_sessionCredentialsVerified.value && _activeLoginChallenge.value == null && _activeTransferCode.value == null) {
            return
        }
        clearSensitiveInMemoryState()
        viewModelScope.launch {
            runCatching { repository.signOut() }
            runCatching { cloudRepository.setCloudPortalSessionActive(active = false, lastRoute = "home") }
        }
    }

    /**
     * Securely terminates the active session before exiting the application.
     */
    fun terminateSessionForExit(onTerminated: () -> Unit = {}) {
        clearSensitiveInMemoryState()
        viewModelScope.launch {
            runCatching { repository.signOut() }
            runCatching { cloudRepository.setCloudPortalSessionActive(active = false, lastRoute = "home") }
            onTerminated()
        }
    }

    suspend fun prepareSignOut() {
        clearSensitiveInMemoryState()
        runCatching { cloudRepository.setCloudPortalSessionActive(active = false, lastRoute = "home") }
        repository.signOut()
    }

    fun signOut() {
        clearSensitiveInMemoryState()
        viewModelScope.launch {
            runCatching { cloudRepository.setCloudPortalSessionActive(active = false, lastRoute = "home") }
            repository.signOut()
            emitMessage("Signed out safely.")
        }
    }

    fun updateCloudProfile(
        fullName: String,
        phone: String,
        linkedStudentCodesCsv: String,
        optionalExternalId: String = ""
    ) {
        val actor = requirePermission(DelegatedPermission.EDIT_PROFILES) ?: return
        viewModelScope.launch {
            cloudRepository.updateOwnProfile(fullName, phone, linkedStudentCodesCsv, optionalExternalId)
            val updated = actor.copy(
                fullName = fullName.trim().ifBlank { actor.fullName },
                phone = phone.trim(),
                linkedStudentCodesCsv = linkedStudentCodesCsv.trim().uppercase(),
                optionalExternalId = optionalExternalId.trim()
            )
            repository.updateUserPermissions(updated, actor)
            flushLiveWorkspaceNow()
            emitMessage("Owner profile updated.")
        }
    }

    private fun findCloudUserMatch(target: UserAccountEntity) =
        cloudUsers.value.firstOrNull { profile ->
            (target.email.isNotBlank() && profile.email.equals(target.email, ignoreCase = true)) ||
                (target.connectedGoogleEmail.isNotBlank() && profile.email.equals(target.connectedGoogleEmail, ignoreCase = true)) ||
                (target.schoolIdNo.isNotBlank() && profile.schoolIdNo.equals(target.schoolIdNo, ignoreCase = true))
        }

    fun updateUserPermissions(user: UserAccountEntity) {
        val actor = requirePermission(DelegatedPermission.MANAGE_USERS) ?: return
        viewModelScope.launch {
            repository.updateUserPermissions(user, actor)
                .onSuccess {
                    val cloudMatch = findCloudUserMatch(user)
                    if (cloudMatch != null) {
                        val resolvedRole = enumValues<UserRole>().firstOrNull { it.name == user.role } ?: UserRole.STUDENT
                        cloudRepository.updateUserRoleAsAdmin(
                            targetUserId = cloudMatch.userId.ifBlank { cloudMatch.id },
                            role = resolvedRole,
                            linkedStudentCodesCsv = user.linkedStudentCodesCsv,
                            schoolIdNo = user.schoolIdNo,
                            delegatedPermissionsCsv = user.delegatedPermissionsCsv,
                            canViewReports = user.canViewReports,
                            canEditRecords = user.canEditRecords,
                            canApproveRecords = user.canApproveRecords,
                            canDeleteRecords = user.canDeleteRecords,
                            activeStatus = user.isActive,
                            ownerApproved = if (isSingleOwner()) user.isOwnerApproved else null
                        )
                    }
                    val cloudSyncRes = cloudRepository.upsertPortalAccount(user, clearBinding = false)
                    flushLiveWorkspaceNow()
                    emitMessage(
                        if (cloudSyncRes.isSuccess) {
                            "Permissions & details saved for ${user.fullName}"
                        } else {
                            "Saved locally for ${user.fullName}, but cloud sync failed (${cloudSyncRes.exceptionOrNull()?.message ?: "offline"})."
                        }
                    )
                }
                .onFailure { emitMessage(it.message ?: "Update failed") }
        }
    }

    fun approveUserByOwner(target: UserAccountEntity, approved: Boolean = true) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.approveUserByOwner(target, approved, actor)
                .onSuccess {
                    val cloudMatch = findCloudUserMatch(target)
                    if (cloudMatch != null) {
                        val targetCloudId = cloudMatch.userId.ifBlank { cloudMatch.id }
                        val resolvedRole = enumValues<UserRole>().firstOrNull { it.name == target.role } ?: UserRole.STUDENT
                        cloudRepository.updateUserRoleAsAdmin(
                            targetUserId = targetCloudId,
                            role = resolvedRole,
                            linkedStudentCodesCsv = target.linkedStudentCodesCsv,
                            schoolIdNo = target.schoolIdNo,
                            delegatedPermissionsCsv = target.delegatedPermissionsCsv,
                            canViewReports = target.canViewReports,
                            canEditRecords = target.canEditRecords,
                            canApproveRecords = target.canApproveRecords,
                            canDeleteRecords = target.canDeleteRecords,
                            activeStatus = approved,
                            ownerApproved = approved
                        )
                        cloudRepository.approveUserAsOwner(
                            targetUserId = targetCloudId,
                            approved = approved
                        )
                    }
                    val cloudSyncRes = cloudRepository.upsertPortalAccount(
                        target.copy(isOwnerApproved = approved, isActive = if (approved) true else target.isActive),
                        clearBinding = false
                    )
                    flushLiveWorkspaceNow()
                    emitMessage(
                        if (cloudSyncRes.isSuccess) {
                            if (approved) "Approved & synced ${target.fullName} for app access ✓"
                            else "Suspended ${target.fullName}'s approval ✓"
                        } else {
                            "Updated locally, but cloud sync failed (${cloudSyncRes.exceptionOrNull()?.message ?: "offline"})."
                        }
                    )
                }
                .onFailure { emitMessage(it.message ?: "Owner approval failed") }
        }
    }

    fun removeUserByOwner(target: UserAccountEntity) {
        val actor = activeUser.value ?: return
        if (_deletingUserId.value != null) return
        viewModelScope.launch {
            _deletingUserId.value = target.id
            try {
                repository.removeUserByOwner(target, actor)
                    .onSuccess { removal ->
                        val cloudIssues = mutableListOf<String>()
                        val cloudMatch = findCloudUserMatch(target)
                        if (cloudMatch != null) {
                            val delRes = cloudRepository.deleteUserAsOwner(cloudMatch.userId.ifBlank { cloudMatch.id })
                            if (delRes.isFailure) {
                                cloudIssues.add("cloud profile delete failed")
                            }
                        }
                        if (target.schoolIdNo.isNotBlank()) {
                            val portalRes = cloudRepository.deletePortalAccount(target.schoolIdNo)
                            if (portalRes.isFailure) {
                                cloudIssues.add("portal account delete failed")
                            }
                        }
                        val regRes = cloudRepository.publishRevokedRegistry(removal.updatedRegistryJson)
                        if (regRes.isFailure) {
                            cloudIssues.add("revocation list sync failed (offline)")
                        }
                        flushLiveWorkspaceNow()
                        // Immediately re-fetch cloud revoked registry & reconcile so deleted entries never reappear
                        runCatching {
                            val latestCloudReg = cloudRepository.fetchRevokedRegistry().getOrNull()
                            if (!latestCloudReg.isNullOrBlank()) {
                                repository.mergeCloudRevokedRegistry(latestCloudReg)
                            }
                        }
                        val summary = buildString {
                            append("Removed ${target.fullName} (${target.schoolIdNo.ifBlank { target.email }}): ")
                            append("${removal.removedDevicesCount} device(s), ")
                            append("${removal.removedEmailCapturesCount} email lookup(s) deleted & revoked.")
                            if (cloudIssues.isEmpty()) {
                                append(" Cloud revocation synced ✓")
                            } else {
                                append(" Note: ${cloudIssues.joinToString(", ")}.")
                            }
                        }
                        _lastUserRemovalFeedback.value = summary
                        emitMessage(summary)
                    }
                    .onFailure { err ->
                        val msg = "Removal failed for ${target.fullName}: ${err.message ?: "Unauthorized or database error"}"
                        _lastUserRemovalFeedback.value = msg
                        emitMessage(msg)
                    }
            } finally {
                _deletingUserId.value = null
            }
        }
    }

    // Immediate DH-D001 (DIRECTOR) restoration & Owner Full Access Control actions
    fun restoreDirectorAccountByOwner(
        newPassword: String = "",
        onResult: (Result<com.example.data.repository.DirectorRestoreResult>) -> Unit = {}
    ) {
        val actor = activeUser.value ?: run {
            val err = IllegalStateException("Sign in as @Darul Hikam 01 to restore DH-D001.")
            emitMessage(err.message.orEmpty())
            onResult(Result.failure(err))
            return
        }
        viewModelScope.launch {
            val res = repository.restoreDirectorAccountByOwner(actor, newPassword)
            res.onSuccess { restored ->
                val cloudOk = cloudRepository.publishRevokedRegistry(restored.updatedRegistryJson).isSuccess
                flushLiveWorkspaceNow()
                val msg = buildString {
                    append("Restored DH-D001 (DIRECTOR) — Active & Approved, device lock cleared")
                    if (restored.passwordReissued) append(", new password issued")
                    append(if (cloudOk) ". Cloud synced ✓" else " (offline — will sync next online).")
                }
                _lastUserRemovalFeedback.value = msg
                emitMessage(msg)
            }.onFailure { err ->
                val msg = err.message ?: "Failed to restore DH-D001."
                _lastUserRemovalFeedback.value = "Removal failed: $msg"
                emitMessage(msg)
            }
            onResult(res)
        }
    }

    fun blockUserByOwner(target: UserAccountEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.blockUserByOwner(target, actor)
                .onSuccess { sync ->
                    cloudRepository.publishRevokedRegistry(sync.updatedRegistryJson)
                    flushLiveWorkspaceNow()
                    _lastUserRemovalFeedback.value = sync.message
                    emitMessage(sync.message)
                }
                .onFailure { emitMessage(it.message ?: "Block failed.") }
        }
    }

    fun unblockUserByOwner(target: UserAccountEntity, clearDeviceLock: Boolean = false) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.unblockUserByOwner(target, actor, clearDeviceLock)
                .onSuccess { sync ->
                    cloudRepository.publishRevokedRegistry(sync.updatedRegistryJson)
                    flushLiveWorkspaceNow()
                    _lastUserRemovalFeedback.value = sync.message
                    emitMessage(sync.message)
                }
                .onFailure { emitMessage(it.message ?: "Unblock failed.") }
        }
    }

    fun blockDeviceByOwner(deviceId: String, targetUser: UserAccountEntity?, onDone: (String) -> Unit = {}) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.blockDeviceByOwner(deviceId, targetUser, actor)
                .onSuccess { sync ->
                    cloudRepository.publishRevokedRegistry(sync.updatedRegistryJson)
                    flushLiveWorkspaceNow()
                    emitMessage(sync.message)
                    onDone(sync.message)
                }
                .onFailure {
                    val m = it.message ?: "Device block failed."
                    emitMessage(m)
                    onDone(m)
                }
        }
    }

    fun unblockDeviceByOwner(deviceId: String, onDone: (String) -> Unit = {}) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.unblockDeviceByOwner(deviceId, actor)
                .onSuccess { sync ->
                    cloudRepository.publishRevokedRegistry(sync.updatedRegistryJson)
                    flushLiveWorkspaceNow()
                    emitMessage(sync.message)
                    onDone(sync.message)
                }
                .onFailure {
                    val m = it.message ?: "Device unblock failed."
                    emitMessage(m)
                    onDone(m)
                }
        }
    }

    fun ownerReleaseSchoolIdForReassignment(
        target: UserAccountEntity,
        onResult: ((Result<String>) -> Unit)? = null
    ) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.releaseSchoolIdForReassignmentByOwner(target, actor)
                .onSuccess { sync ->
                    cloudRepository.publishRevokedRegistry(sync.updatedRegistryJson)
                    flushLiveWorkspaceNow()
                    emitMessage(sync.message)
                    onResult?.invoke(Result.success(sync.message))
                }
                .onFailure { err ->
                    val m = err.message ?: "Failed to release School ID."
                    emitMessage(m)
                    onResult?.invoke(Result.failure(err))
                }
        }
    }

    fun archiveUserByOwner(target: UserAccountEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.archiveUserByOwner(target, actor)
                .onSuccess {
                    flushLiveWorkspaceNow()
                    _lastUserRemovalFeedback.value = it.message
                    emitMessage(it.message)
                }
                .onFailure { emitMessage(it.message ?: "Archive failed.") }
        }
    }

    fun archiveStudentByOwner(s: StudentEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.archiveStudentByOwner(s, actor)
                .onSuccess { flushLiveWorkspaceNow(); emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Archive failed.") }
        }
    }

    fun archiveTeacherByOwner(t: TeacherEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.archiveTeacherByOwner(t, actor)
                .onSuccess { flushLiveWorkspaceNow(); emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Archive failed.") }
        }
    }

    fun archiveStaffByOwner(st: StaffEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.archiveStaffByOwner(st, actor)
                .onSuccess { flushLiveWorkspaceNow(); emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Archive failed.") }
        }
    }

    fun archiveClassByOwner(c: SchoolClassEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.archiveClassByOwner(c, actor)
                .onSuccess { flushLiveWorkspaceNow(); emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Archive failed.") }
        }
    }

    fun archivePostByOwner(p: CommunityPostEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.archivePostByOwner(p, actor)
                .onSuccess { flushLiveWorkspaceNow(); emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Archive failed.") }
        }
    }

    fun archiveAnnouncementByOwner(a: AnnouncementEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.archiveAnnouncementByOwner(a, actor)
                .onSuccess { flushLiveWorkspaceNow(); emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Archive failed.") }
        }
    }

    fun unarchiveRecordByOwner(archiveId: String) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.unarchiveRecordByOwner(archiveId, actor)
                .onSuccess { sync ->
                    cloudRepository.publishRevokedRegistry(sync.updatedRegistryJson)
                    flushLiveWorkspaceNow()
                    emitMessage(sync.message)
                }
                .onFailure { emitMessage(it.message ?: "Unarchive failed.") }
        }
    }

    fun moveArchiveToTrashByOwner(archiveId: String) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.moveArchiveToTrashByOwner(archiveId, actor)
                .onSuccess { flushLiveWorkspaceNow(); emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Failed to move to trash.") }
        }
    }

    fun editArchiveRecordByOwner(archiveId: String, title: String, subtitle: String) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.editArchiveRecordByOwner(archiveId, title, subtitle, actor)
                .onSuccess { emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Edit failed.") }
        }
    }

    fun trashStudentByOwner(s: StudentEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.trashStudentByOwner(s, actor)
                .onSuccess { flushLiveWorkspaceNow(); emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Failed to trash student.") }
        }
    }

    fun trashTeacherByOwner(t: TeacherEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.trashTeacherByOwner(t, actor)
                .onSuccess { flushLiveWorkspaceNow(); emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Failed to trash teacher.") }
        }
    }

    fun trashStaffByOwner(st: StaffEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.trashStaffByOwner(st, actor)
                .onSuccess { flushLiveWorkspaceNow(); emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Failed to trash staff.") }
        }
    }

    fun trashClassByOwner(c: SchoolClassEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.trashClassByOwner(c, actor)
                .onSuccess { flushLiveWorkspaceNow(); emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Failed to trash class.") }
        }
    }

    fun trashPostByOwner(p: CommunityPostEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.trashPostByOwner(p, actor)
                .onSuccess { flushLiveWorkspaceNow(); emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Failed to trash post.") }
        }
    }

    fun trashAnnouncementByOwner(a: AnnouncementEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.trashAnnouncementByOwner(a, actor)
                .onSuccess { flushLiveWorkspaceNow(); emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Failed to trash announcement.") }
        }
    }

    fun restoreTrashRecordByOwner(trashId: String) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.restoreTrashRecordByOwner(trashId, actor)
                .onSuccess { sync ->
                    cloudRepository.publishRevokedRegistry(sync.updatedRegistryJson)
                    flushLiveWorkspaceNow()
                    _lastUserRemovalFeedback.value = sync.message
                    emitMessage(sync.message)
                }
                .onFailure { emitMessage(it.message ?: "Restore failed.") }
        }
    }

    fun permanentDeleteTrashRecordByOwner(trashId: String) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.permanentDeleteTrashRecordByOwner(trashId, actor)
                .onSuccess { emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Permanent delete failed.") }
        }
    }

    fun emptyTrashByOwner(onDone: (Int) -> Unit = {}) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.emptyTrashByOwner(actor)
                .onSuccess { count ->
                    emitMessage("Emptied $count record(s) from Trash ✓")
                    onDone(count)
                }
                .onFailure { emitMessage(it.message ?: "Empty trash failed.") }
        }
    }

    fun editUserByOwner(
        target: UserAccountEntity,
        fullName: String,
        email: String,
        phone: String,
        role: UserRole,
        department: String,
        newPassword: String = "",
        clearDeviceLock: Boolean = false
    ) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.editUserByOwner(target, actor, fullName, email, phone, role, department, newPassword, clearDeviceLock)
                .onSuccess { sync ->
                    if (clearDeviceLock) cloudRepository.publishRevokedRegistry(sync.updatedRegistryJson)
                    flushLiveWorkspaceNow()
                    emitMessage(sync.message)
                }
                .onFailure { emitMessage(it.message ?: "User edit failed.") }
        }
    }

    fun editStudentByOwner(s: StudentEntity, fullName: String, parentName: String, parentPhone: String, className: String, status: String) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.editStudentByOwner(s, actor, fullName, parentName, parentPhone, className, status)
                .onSuccess { flushLiveWorkspaceNow(); emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Edit failed.") }
        }
    }

    fun editTeacherByOwner(t: TeacherEntity, fullName: String, phone: String, email: String, qualifications: String) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.editTeacherByOwner(t, actor, fullName, phone, email, qualifications)
                .onSuccess { flushLiveWorkspaceNow(); emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Edit failed.") }
        }
    }

    fun editStaffByOwner(st: StaffEntity, fullName: String, jobTitle: String, department: String, phone: String) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.editStaffByOwner(st, actor, fullName, jobTitle, department, phone)
                .onSuccess { flushLiveWorkspaceNow(); emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Edit failed.") }
        }
    }

    fun editClassByOwner(c: SchoolClassEntity, name: String, levelName: String, teacherName: String) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.editClassByOwner(c, actor, name, levelName, teacherName)
                .onSuccess { flushLiveWorkspaceNow(); emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Edit failed.") }
        }
    }

    fun editPostByOwner(p: CommunityPostEntity, title: String, caption: String) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.editPostByOwner(p, actor, title, caption)
                .onSuccess { flushLiveWorkspaceNow(); emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Edit failed.") }
        }
    }

    fun editAnnouncementByOwner(a: AnnouncementEntity, title: String, body: String, category: String) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.editAnnouncementByOwner(a, actor, title, body, category)
                .onSuccess { flushLiveWorkspaceNow(); emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Edit failed.") }
        }
    }

    // Documents Library
    fun addSchoolDocument(
        title: String,
        category: DocumentCategory,
        summary: String,
        contentBody: String,
        arabicExcerpt: String,
        shadeTheme: ReaderShade
    ) {
        val actor = requirePermission(DelegatedPermission.MANAGE_DOCUMENTS) ?: return
        if (title.isBlank() || contentBody.isBlank()) {
            emitMessage("Document title and content are required.")
            return
        }
        viewModelScope.launch {
            repository.addSchoolDocument(
                SchoolDocumentEntity(
                    title = title.trim(),
                    category = category.name,
                    summary = summary.trim().ifBlank { contentBody.trim().take(120) },
                    contentBody = contentBody.trim(),
                    arabicExcerpt = arabicExcerpt.trim(),
                    shadeTheme = shadeTheme.name
                ),
                actor
            ).onSuccess {
                liveSyncRequests.tryEmit(Unit)
                emitMessage("Document '${title.trim()}' added to DARUL HIKAM01 Library.")
            }.onFailure { emitMessage(it.message ?: "Failed to add document") }
        }
    }

    fun deleteSchoolDocument(doc: SchoolDocumentEntity) {
        val actor = requirePermission(DelegatedPermission.MANAGE_DOCUMENTS) ?: return
        viewModelScope.launch {
            repository.deleteSchoolDocument(doc, actor)
                .onSuccess {
                    liveSyncRequests.tryEmit(Unit)
                    emitMessage("Removed document '${doc.title}'.")
                }
                .onFailure { emitMessage(it.message ?: "Failed to remove document") }
        }
    }

    // Settings & Branches
    fun saveSchoolConfig(config: SchoolConfigEntity) {
        val actor = requirePermission(DelegatedPermission.MANAGE_SETTINGS) ?: return
        viewModelScope.launch {
            repository.updateSchoolConfig(config, actor)
            liveSyncRequests.tryEmit(Unit)
            soundManager?.play(IslamicSoundCue.SUCCESS_ACTION)
            emitMessage("School settings updated.")
        }
    }

    fun addBranch(code: String, name: String, address: String, phone: String, manager: String) {
        val actor = requirePermission(DelegatedPermission.MANAGE_BRANCHES) ?: return
        if (code.isBlank() || name.isBlank()) {
            emitMessage("Branch code and name are required.")
            return
        }
        viewModelScope.launch {
            repository.addBranch(
                BranchEntity(
                    code = code.trim().uppercase(),
                    name = name.trim(),
                    address = address.trim(),
                    phone = phone.trim(),
                    managerName = manager.trim()
                ),
                actor
            )
            emitMessage("Branch $name created.")
        }
    }

    fun deleteSecondaryBranch(branch: BranchEntity) {
        val actor = requirePermission(DelegatedPermission.MANAGE_BRANCHES) ?: return
        viewModelScope.launch {
            repository.deleteSecondaryBranch(branch, actor)
            emitMessage("Removed branch ${branch.name}")
        }
    }

    // Admissions & Students
    fun submitAdmission(app: AdmissionApplicationEntity, onDone: () -> Unit) {
        if (!canPerform(DelegatedPermission.MANAGE_STUDENTS)) {
            emitMessage("Only the DARUL HIKAM01 Owner (or delegated staff) can register new students.")
            return
        }
        viewModelScope.launch {
            repository.submitAdmissionApplication(app)
            emitMessage("Application submitted for ${app.fullName}. Pending Owner review.")
            onDone()
        }
    }

    fun approveAdmission(
        application: AdmissionApplicationEntity,
        assignedClass: SchoolClassEntity?,
        branch: BranchEntity
    ) {
        val actor = requirePermission(DelegatedPermission.MANAGE_STUDENTS) ?: return
        viewModelScope.launch {
            repository.approveAdmission(application, assignedClass, branch, actor)
                .onSuccess { student ->
                    cloudRepository.upsertCloudStudent(student)
                    emitMessage("Approved! Assigned Permanent ID: ${student.studentCode}")
                }
                .onFailure { emitMessage(it.message ?: "Approval failed") }
        }
    }

    fun rejectAdmission(application: AdmissionApplicationEntity, reason: String) {
        val actor = requirePermission(DelegatedPermission.MANAGE_STUDENTS) ?: return
        viewModelScope.launch {
            repository.rejectAdmission(application, reason, actor)
            emitMessage("Application marked rejected.")
        }
    }

    fun registerStudentDirectly(
        fullName: String,
        dateOfBirth: String,
        gender: String,
        photoUri: String,
        homeAddress: String,
        parentName: String,
        parentPhone: String,
        parentEmail: String,
        emergencyContact: String,
        previousExperience: String,
        level: QuranLevelEntity,
        schoolClass: SchoolClassEntity?,
        branch: BranchEntity,
        admissionDate: String,
        arrearsNgn: Int,
        initialPortalPassword: String = "",
        registrationNumber: String = "",
        onDone: (StudentEntity) -> Unit
    ) {
        val actor = requirePermission(DelegatedPermission.MANAGE_STUDENTS) ?: return
        viewModelScope.launch {
            runCatching {
                val saved = repository.registerStudentDirectly(
                    fullName, dateOfBirth, gender, photoUri, homeAddress,
                    parentName, parentPhone, parentEmail, emergencyContact,
                    previousExperience, level, schoolClass, branch, admissionDate, arrearsNgn, actor,
                    initialPortalPassword, registrationNumber
                )
                cloudRepository.upsertCloudStudent(saved)
                val cloudPortalRes = if (initialPortalPassword.length >= 6 && actor.isSingleOwnerAccount()) {
                    repository.findLocalUserBySchoolId(saved.studentCode)?.let { portalUser ->
                        cloudRepository.upsertPortalAccount(portalUser, clearBinding = false)
                    } ?: Result.failure(IllegalStateException("Portal login row not found for sync."))
                } else {
                    Result.success(Unit)
                }
                flushLiveWorkspaceNow()
                soundManager?.play(IslamicSoundCue.SUCCESS_ACTION)
                val portalNote = when {
                    initialPortalPassword.length < 6 -> ""
                    actor.isSingleOwnerAccount() && cloudPortalRes.isSuccess -> " + Login ID synced ✓"
                    actor.isSingleOwnerAccount() -> " + Login ID local only (cloud sync failed: ${cloudPortalRes.exceptionOrNull()?.message ?: "offline"})"
                    else -> " + Awaiting Owner activation"
                }
                emitMessage("Registered ${saved.fullName} with ID ${saved.studentCode}$portalNote")
                onDone(saved)
            }.onFailure { err ->
                emitMessage(err.message ?: "Failed to register student.")
            }
        }
    }

    fun registerStudentWithFullProfile(
        studentDraft: StudentEntity,
        manualStudentId: String,
        manualPassword: String,
        onDone: (StudentEntity) -> Unit
    ) {
        val actor = requirePermission(DelegatedPermission.MANAGE_STUDENTS) ?: return
        viewModelScope.launch {
            repository.registerStudentWithFullProfile(
                studentDraft = studentDraft,
                manualStudentId = manualStudentId,
                manualPassword = manualPassword,
                actor = actor
            ).onSuccess { saved ->
                cloudRepository.upsertCloudStudent(saved)
                val cloudPortalRes = if (actor.isSingleOwnerAccount()) {
                    repository.findLocalUserBySchoolId(saved.studentCode)?.let { portalUser ->
                        cloudRepository.upsertPortalAccount(portalUser, clearBinding = false)
                    } ?: Result.success(Unit)
                } else {
                    Result.success(Unit)
                }
                flushLiveWorkspaceNow()
                soundManager?.play(IslamicSoundCue.SUCCESS_ACTION)
                val msg = if (actor.isSingleOwnerAccount()) {
                    if (cloudPortalRes.isSuccess) {
                        when (appLanguage.value) {
                            AppLanguage.HAUSA -> "An yi rijistar ${saved.fullName} lafiya (${saved.studentCode})."
                            AppLanguage.ARABIC -> "تم تسجيل الطالب ${saved.fullName} بنجاح (${saved.studentCode})."
                            AppLanguage.ENGLISH -> "Registered ${saved.fullName} (${saved.studentCode}) for immediate login."
                        }
                    } else {
                        "Registered ${saved.fullName} (${saved.studentCode}) locally, but cloud sync failed (${cloudPortalRes.exceptionOrNull()?.message ?: "offline"})."
                    }
                } else {
                    when (appLanguage.value) {
                        AppLanguage.HAUSA -> "An tura rijistar ${saved.fullName} zuwa ga Mai Makaranta domin bada ID da kalmar sirri."
                        AppLanguage.ARABIC -> "تم إرسال طلب تسجيل ${saved.fullName} بانتظار اعتماد المالك وإصدار البيانات."
                        AppLanguage.ENGLISH -> "Submitted ${saved.fullName}. Awaiting Owner approval and ID/Password issuance."
                    }
                }
                emitMessage(msg)
                onDone(saved)
            }.onFailure { err ->
                emitMessage(err.message ?: "Failed to save student profile.")
            }
        }
    }

    fun updateStudent(student: StudentEntity) {
        val actor = activeUser.value ?: return
        if (!actor.isSingleOwnerAccount()) {
            emitMessage(
                when (appLanguage.value) {
                    AppLanguage.HAUSA -> "Mai Makaranta kaɗai ke iya canza bayanan ɗalibi bayan rijista."
                    AppLanguage.ARABIC -> "المالك فقط يمكنه تعديل بيانات الطالب بعد التسجيل."
                    AppLanguage.ENGLISH -> "Only the School Owner can edit student details after registration."
                }
            )
            return
        }
        viewModelScope.launch {
            repository.updateStudent(student, actor)
            cloudRepository.upsertCloudStudent(student)
            flushLiveWorkspaceNow()
            emitMessage(
                when (appLanguage.value) {
                    AppLanguage.HAUSA -> "An sabunta bayanan ${student.studentCode}."
                    AppLanguage.ARABIC -> "تم تحديث سجل ${student.studentCode}."
                    AppLanguage.ENGLISH -> "Updated record for ${student.studentCode}."
                }
            )
        }
    }

    private fun isOwnerOrDirector(actor: UserAccountEntity?): Boolean {
        if (actor == null) return false
        return actor.isSingleOwnerAccount() ||
            actor.role == UserRole.SUPER_ADMIN.name ||
            actor.role == UserRole.DIRECTOR.name
    }

    fun promoteStudent(student: StudentEntity, targetLevel: QuranLevelEntity, notes: String) {
        val actor = activeUser.value ?: return
        if (!isOwnerOrDirector(actor) && requirePermission(DelegatedPermission.MANAGE_STUDENTS) == null) return
        viewModelScope.launch {
            val prevLevel = student.learningLevelName
            val updated = student.copy(learningLevelId = targetLevel.id, learningLevelName = targetLevel.name)
            repository.promoteStudent(student, targetLevel, notes, actor)
            cloudRepository.updateCloudStudentEverywhere(updated)
            cloudRepository.writeAuditLog(
                actorRole = actor.role,
                action = "PROMOTE_STUDENT",
                studentId = student.studentCode,
                details = "$prevLevel -> ${targetLevel.name} • ${notes.ifBlank { "Promoted" }}"
            )
            flushLiveWorkspaceNow()
            emitMessage("${student.studentCode} promoted to ${targetLevel.name}")
        }
    }

    fun transferStudent(student: StudentEntity, targetBranch: BranchEntity, notes: String) {
        val actor = activeUser.value ?: return
        if (!isOwnerOrDirector(actor) && requirePermission(DelegatedPermission.MANAGE_STUDENTS) == null) return
        viewModelScope.launch {
            val prevBranch = student.branchName
            val updated = student.copy(
                branchId = targetBranch.id,
                branchName = targetBranch.name,
                status = StudentStatus.TRANSFERRED.name
            )
            repository.transferStudentBranch(student, targetBranch, notes, actor)
            cloudRepository.updateCloudStudentEverywhere(updated)
            cloudRepository.writeAuditLog(
                actorRole = actor.role,
                action = "TRANSFER_STUDENT",
                studentId = student.studentCode,
                details = "$prevBranch -> ${targetBranch.name} • ${notes.ifBlank { "Transferred" }}"
            )
            flushLiveWorkspaceNow()
            emitMessage("${student.studentCode} transferred to ${targetBranch.name}")
        }
    }

    // Teachers & Staff
    fun saveTeacher(teacher: TeacherEntity) {
        val actor = requirePermission(DelegatedPermission.MANAGE_STAFF) ?: return
        viewModelScope.launch {
            repository.saveTeacher(teacher, actor)
            flushLiveWorkspaceNow()
            emitMessage("Saved teacher ${teacher.fullName}")
        }
    }

    fun deleteTeacher(teacher: TeacherEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.deleteTeacher(teacher, actor)
                .onSuccess {
                    flushLiveWorkspaceNow()
                    emitMessage(
                        when (appLanguage.value) {
                            AppLanguage.HAUSA -> "An cire malam ${teacher.fullName}."
                            AppLanguage.ARABIC -> "تم حذف المعلم ${teacher.fullName}."
                            AppLanguage.ENGLISH -> "Deleted teacher ${teacher.fullName}."
                        }
                    )
                }
                .onFailure { emitMessage(it.message ?: "Delete failed") }
        }
    }

    fun saveStaff(staff: StaffEntity) {
        val actor = requirePermission(DelegatedPermission.MANAGE_STAFF) ?: return
        viewModelScope.launch {
            repository.saveStaff(staff, actor)
            flushLiveWorkspaceNow()
            emitMessage("Saved staff record for ${staff.fullName}")
        }
    }

    fun deleteStaff(staff: StaffEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.deleteStaff(staff, actor)
                .onSuccess {
                    flushLiveWorkspaceNow()
                    emitMessage(
                        when (appLanguage.value) {
                            AppLanguage.HAUSA -> "An cire ma'aikaci ${staff.fullName}."
                            AppLanguage.ARABIC -> "تم حذف الموظف ${staff.fullName}."
                            AppLanguage.ENGLISH -> "Deleted staff record for ${staff.fullName}."
                        }
                    )
                }
                .onFailure { emitMessage(it.message ?: "Delete failed") }
        }
    }

    // Classes, Subjects & Timetable
    fun saveClass(schoolClass: SchoolClassEntity) {
        val actor = requirePermission(DelegatedPermission.MANAGE_CLASSES) ?: return
        viewModelScope.launch {
            repository.saveClass(schoolClass, actor)
            emitMessage("Class ${schoolClass.name} saved.")
        }
    }

    fun saveSubject(subject: SubjectEntity) {
        val actor = requirePermission(DelegatedPermission.MANAGE_CLASSES) ?: return
        viewModelScope.launch {
            repository.saveSubject(subject, actor)
            emitMessage("Subject ${subject.name} saved.")
        }
    }

    fun addTimetableSlot(slot: TimetableSlotEntity, allowOwnerOverride: Boolean = false) {
        val actor = requirePermission(DelegatedPermission.MANAGE_CLASSES) ?: return
        viewModelScope.launch {
            repository.addTimetableSlot(slot, actor, allowOwnerOverride = allowOwnerOverride)
                .onSuccess {
                    liveSyncRequests.tryEmit(Unit)
                    flushLiveWorkspaceNow()
                    emitMessage("Timetable session added.")
                }
                .onFailure {
                    soundManager?.play(IslamicSoundCue.WARNING_ALERT)
                    emitMessage(it.message ?: "Timetable rule violation.")
                }
        }
    }

    fun updateTimetableSlot(slot: TimetableSlotEntity, allowOwnerOverride: Boolean = false) {
        val actor = requirePermission(DelegatedPermission.MANAGE_CLASSES) ?: return
        viewModelScope.launch {
            repository.updateTimetableSlot(slot, actor, allowOwnerOverride = allowOwnerOverride)
                .onSuccess {
                    liveSyncRequests.tryEmit(Unit)
                    flushLiveWorkspaceNow()
                    emitMessage("Timetable updated (Africa/Lagos).")
                }
                .onFailure {
                    soundManager?.play(IslamicSoundCue.WARNING_ALERT)
                    emitMessage(it.message ?: "Timetable rule violation.")
                }
        }
    }

    fun deleteTimetableSlot(slot: TimetableSlotEntity) {
        val actor = requirePermission(DelegatedPermission.MANAGE_CLASSES) ?: return
        viewModelScope.launch {
            repository.deleteTimetableSlot(slot, actor)
                .onSuccess {
                    liveSyncRequests.tryEmit(Unit)
                    flushLiveWorkspaceNow()
                    emitMessage("Timetable session deleted.")
                }
                .onFailure {
                    emitMessage(it.message ?: "Failed to delete slot.")
                }
        }
    }

    fun setHijriOffsetDays(offsetDays: Int) {
        viewModelScope.launch {
            repository.setHijriOffsetDays(offsetDays.coerceIn(-2, 2))
            emitMessage("Hijri adjustment set to ${if (offsetDays >= 0) "+$offsetDays" else offsetDays} day(s).")
        }
    }

    fun updateQuranLevelMilestone(
        level: QuranLevelEntity,
        milestoneValue: Int,
        milestoneUnit: String,
        isUnitConfirmed: Boolean,
        description: String,
        objectives: String
    ) {
        val actor = requirePermission(DelegatedPermission.MANAGE_SETTINGS) ?: return
        viewModelScope.launch {
            repository.updateQuranLevelMilestone(
                level, milestoneValue, milestoneUnit, isUnitConfirmed, description, objectives, actor
            ).onSuccess {
                liveSyncRequests.tryEmit(Unit)
                soundManager?.play(IslamicSoundCue.SUCCESS_ACTION)
                emitMessage("Updated ${level.name} milestone configuration.")
            }.onFailure {
                soundManager?.play(IslamicSoundCue.WARNING_ALERT)
                emitMessage(it.message ?: "Failed to update learning level.")
            }
        }
    }

    // Qur'an Learning
    fun recordReadingLog(log: QuranReadingLogEntity) {
        if (!canPerform(DelegatedPermission.MANAGE_QURAN_LOGS)) {
            emitMessage("Owner permission required to edit Qur'an reading logs.")
            return
        }
        viewModelScope.launch {
            repository.recordReadingLog(log)
                .onSuccess {
                    triggerBackgroundSync()
                    emitMessage("Reading progress logged for ${log.studentCode} (Juz ${log.juzNumber})")
                }
                .onFailure {
                    soundManager?.play(IslamicSoundCue.WARNING_ALERT)
                    emitMessage(it.message ?: "Invalid reading log.")
                }
        }
    }

    fun recordHifz(record: HifzRecordEntity) {
        if (!canPerform(DelegatedPermission.MANAGE_QURAN_LOGS)) {
            emitMessage("Owner permission required to edit Hifz records.")
            return
        }
        viewModelScope.launch {
            repository.recordHifz(record)
                .onSuccess {
                    triggerBackgroundSync()
                    emitMessage("Hifz record saved for ${record.studentCode}")
                }
                .onFailure {
                    soundManager?.play(IslamicSoundCue.WARNING_ALERT)
                    emitMessage(it.message ?: "Invalid Hifz record.")
                }
        }
    }

    fun recordMurajaah(log: MurajaahLogEntity) {
        if (!canPerform(DelegatedPermission.MANAGE_QURAN_LOGS)) {
            emitMessage("Owner permission required to edit Muraja'ah logs.")
            return
        }
        viewModelScope.launch {
            repository.recordMurajaah(log)
                .onSuccess {
                    triggerBackgroundSync()
                    emitMessage("Muraja'ah revision logged for ${log.studentCode}")
                }
                .onFailure { emitMessage(it.message ?: "Failed to save Muraja'ah.") }
        }
    }

    fun recordKhatmulQuran(student: StudentEntity, date: String, teacher: String, notes: String) {
        val actor = requirePermission(DelegatedPermission.MANAGE_QURAN_LOGS) ?: return
        viewModelScope.launch {
            val k = repository.recordKhatmulQuran(student, date, teacher, notes, actor)
            soundManager?.play(IslamicSoundCue.STUDY_VERIFIED)
            emitMessage("Khatmul Qur'an verified! Certificate ${k.certificateNumber} issued.")
        }
    }

    // Attendance
    fun markAttendance(
        student: StudentEntity,
        dateLabel: String,
        status: AttendanceStatus,
        remarks: String,
        sessionSlot: String = "MORNING",
        correctionReason: String = ""
    ) {
        val actor = requirePermission(DelegatedPermission.MANAGE_ATTENDANCE) ?: return
        viewModelScope.launch {
            repository.markStudentAttendance(
                student = student,
                dateLabel = dateLabel,
                status = status,
                remarks = remarks,
                actor = actor,
                sessionSlot = sessionSlot,
                correctionReason = correctionReason
            ).onSuccess {
                triggerBackgroundSync()
                soundManager?.play(IslamicSoundCue.SUCCESS_ACTION)
                emitMessage("Marked ${student.fullName}: ${status.label} ($sessionSlot)")
            }.onFailure {
                soundManager?.play(IslamicSoundCue.WARNING_ALERT)
                emitMessage(it.message ?: "Attendance update blocked.")
            }
        }
    }

    fun triggerBackgroundSync() {
        appContext?.let { DarulSyncWorker.enqueueImmediateSync(it) }
    }

    fun checkSupabaseHealth() {
        viewModelScope.launch {
            if (!supabaseClient.isConfigured()) {
                _supabaseHealthStatus.value = "Awaiting Supabase Configuration (set SUPABASE_URL & SUPABASE_PUBLISHABLE_KEY in AI Studio Secrets)"
                emitMessage(_supabaseHealthStatus.value)
                return@launch
            }
            supabaseClient.pingHealth()
                .onSuccess {
                    _supabaseHealthStatus.value = it
                    emitMessage(it)
                }
                .onFailure {
                    _supabaseHealthStatus.value = it.message ?: "Supabase health check failed"
                    emitMessage(_supabaseHealthStatus.value)
                }
        }
    }

    fun resolveSyncConflict(op: OfflineSyncOperationEntity, keepServerRecord: Boolean) {
        val actor = requirePermission(DelegatedPermission.MANAGE_SETTINGS) ?: return
        viewModelScope.launch {
            repository.resolveSyncConflict(op, keepServerRecord, actor)
            if (!keepServerRecord) triggerBackgroundSync()
            emitMessage(
                if (keepServerRecord) "Conflict resolved: server record preserved."
                else "Conflict resolved: local update re-queued for sync."
            )
        }
    }

    // Finance (Strictly Online-Only + Khatmul Policy Guard + Immutable Adjustments)
    fun collectPayment(
        student: StudentEntity,
        feeType: FeeType,
        periodKey: String,
        amountNgn: Int,
        onReceipt: (FeePaymentEntity) -> Unit = {}
    ) {
        val actor = requirePermission(DelegatedPermission.MANAGE_FEES) ?: return
        viewModelScope.launch {
            repository.collectFeePayment(
                student = student,
                feeType = feeType,
                periodKey = periodKey,
                amountNgn = amountNgn,
                academicYear = schoolConfig.value.academicYear,
                actor = actor,
                isOnline = isOnline.value
            ).onSuccess { payment ->
                cloudRepository.upsertCloudPayment(payment)
                soundManager?.play(IslamicSoundCue.PAYMENT_RECEIPT)
                emitMessage("Receipt ${payment.receiptNumber} generated (₦${payment.amountNgn})")
                onReceipt(payment)
            }.onFailure {
                soundManager?.play(IslamicSoundCue.WARNING_ALERT)
                emitMessage(it.message ?: "Payment failed")
            }
        }
    }

    fun correctPayment(
        payment: FeePaymentEntity,
        correctedAmount: Int,
        reason: String,
        adjustmentType: String = "ADJUSTMENT",
        requestedBy: String = ""
    ) {
        val actor = requirePermission(DelegatedPermission.MANAGE_FEES) ?: return
        viewModelScope.launch {
            repository.correctPayment(
                payment = payment,
                correctedAmountNgn = correctedAmount,
                reason = reason,
                actor = actor,
                adjustmentType = adjustmentType,
                requestedBy = requestedBy.ifBlank { actor.fullName },
                isOnline = isOnline.value
            ).onSuccess {
                cloudRepository.upsertCloudPayment(
                    payment.copy(
                        isCorrected = true,
                        adjustedAmountNgn = correctedAmount,
                        correctionSummary = "[$adjustmentType] Original ₦${payment.amountNgn} → Net ₦$correctedAmount by ${actor.fullName}: $reason"
                    )
                )
                emitMessage("Immutable $adjustmentType recorded in audit trail (original payment retained).")
            }.onFailure {
                soundManager?.play(IslamicSoundCue.WARNING_ALERT)
                emitMessage(it.message ?: "Correction failed")
            }
        }
    }

    fun updateArrears(student: StudentEntity, arrearsNgn: Int, reason: String) {
        val actor = requirePermission(DelegatedPermission.MANAGE_FEES) ?: return
        viewModelScope.launch {
            repository.updateStudentArrears(student, arrearsNgn, reason, actor)
            cloudRepository.upsertCloudStudent(student.copy(arrearsBalanceNgn = arrearsNgn.coerceAtLeast(0)))
            emitMessage("Arrears updated for ${student.studentCode}")
        }
    }

    // Exams & Certificates
    fun createExam(exam: ExamEntity) {
        val actor = requirePermission(DelegatedPermission.MANAGE_EXAMS) ?: return
        viewModelScope.launch {
            repository.createExam(exam, actor)
            emitMessage("Examination '${exam.title}' created.")
        }
    }

    fun updateGradeScale(scale: GradeScaleEntity) {
        val actor = requirePermission(DelegatedPermission.MANAGE_EXAMS) ?: return
        viewModelScope.launch {
            repository.updateGradeScale(scale, actor)
            emitMessage("Grade ${scale.gradeLetter} scale updated.")
        }
    }

    fun submitExamResult(exam: ExamEntity, student: StudentEntity, score: Int, comment: String) {
        val actor = requirePermission(DelegatedPermission.MANAGE_EXAMS) ?: return
        viewModelScope.launch {
            repository.submitExamResult(exam, student, score, comment, gradeScales.value, actor)
            emitMessage("Score recorded for ${student.studentCode}")
        }
    }

    fun approveExamResult(result: ExamResultEntity, remark: String) {
        val actor = requirePermission(DelegatedPermission.MANAGE_EXAMS) ?: return
        viewModelScope.launch {
            repository.approveExamResult(result, remark, actor)
            emitMessage("Result approved for ${result.studentCode}")
        }
    }

    fun issueCertificate(
        student: StudentEntity,
        title: String,
        achievement: String,
        courseName: String = "",
        grade: String = "Distinction (Mumtaz)",
        hijriDate: String = "",
        signedByLeft: String = "Director",
        signedByRight: String = "@Darul Hikam 01"
    ) {
        val actor = activeUser.value ?: return
        if (!isOwnerOrDirector(actor)) {
            emitMessage("Only Owner (SUPER_ADMIN) and Director (DIRECTOR) can create official certificates.")
            return
        }
        viewModelScope.launch {
            val cert = repository.issueCertificate(student, title, achievement, actor)
            cloudRepository.upsertCloudCertificate(
                certificateNumber = cert.certificateNumber,
                studentName = cert.studentName,
                studentCode = cert.studentCode,
                title = cert.title,
                achievement = cert.achievement,
                courseName = courseName,
                grade = grade,
                branchName = student.branchName,
                completionDate = cert.completionDate,
                hijriDate = hijriDate,
                signedByLeft = signedByLeft,
                signedByRight = signedByRight,
                issuerRole = actor.role
            )
            cloudRepository.writeAuditLog(
                actorRole = actor.role,
                action = "CREATE_CERTIFICATE",
                studentId = student.studentCode,
                details = "${cert.certificateNumber}: ${cert.title}"
            )
            flushLiveWorkspaceNow()
            emitMessage("Certificate ${cert.certificateNumber} issued.")
        }
    }

    // Comms, Gallery, Calendar, Backup
    fun publishAnnouncement(title: String, body: String, category: String, imageUri: String, isPinned: Boolean) {
        val actor = requirePermission(DelegatedPermission.MANAGE_COMMS) ?: return
        viewModelScope.launch {
            repository.publishAnnouncement(title, body, category, imageUri, isPinned, actor)
            soundManager?.play(IslamicSoundCue.NOTIFICATION)
            emitMessage("Announcement published.")
        }
    }

    fun markNotificationRead(id: Long) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
            soundManager?.play(IslamicSoundCue.MESSAGE_RECEIVED)
        }
    }

    fun sendMessage(recipientRole: String, subject: String, body: String, studentCodeRef: String) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.sendMessage(actor.fullName, actor.role, recipientRole, subject, body, studentCodeRef)
            soundManager?.play(IslamicSoundCue.MESSAGE_SENT)
            emitMessage("Message sent to $recipientRole • Masha Allah")
        }
    }

    /**
     * Direct 1-to-1 Chat (Hira) between any two DH members (Teachers, Students, Parents, Guardians, Admins, Owner).
     */
    fun sendDirectChatMessage(targetMember: UserAccountEntity, body: String) {
        val actor = activeUser.value ?: return
        val cleanBody = body.trim()
        if (cleanBody.isBlank()) return
        val senderId = actor.schoolIdNo.ifBlank { actor.email }.uppercase()
        val targetId = targetMember.schoolIdNo.ifBlank { targetMember.email }.uppercase()
        val threadKey = listOf(senderId, targetId).sorted().joinToString("|")
        viewModelScope.launch {
            repository.sendMessage(
                senderName = "${actor.fullName} ($senderId)",
                senderRole = actor.role,
                recipientRole = "${targetMember.fullName} ($targetId)",
                subject = "CHAT:$threadKey",
                body = cleanBody,
                studentCodeRef = targetId
            )
            soundManager?.play(IslamicSoundCue.MESSAGE_SENT)
            liveSyncRequests.tryEmit(Unit)
        }
    }

    fun hideSocialItemLocally(key: String) {
        viewModelScope.launch {
            repository.setSocialItemHidden(key, true)
        }
    }

    fun unhideSocialItemLocally(key: String) {
        viewModelScope.launch {
            repository.setSocialItemHidden(key, false)
        }
    }

    fun toggleInterestingSocialItem(key: String, post: CommunityPostEntity? = null) {
        viewModelScope.launch {
            val isNowOn = repository.toggleInterestingSocialItem(key)
            if (post != null) {
                repository.setPostFeedbackState(post, if (isNowOn) "INTERESTED" else "")
                flushLiveWorkspaceNow()
            }
            soundManager?.play(IslamicSoundCue.SUCCESS_ACTION)
            emitMessage(
                com.example.ui.social.socialFeedbackLabel(
                    if (isNowOn) "interesting_on" else "interesting_off",
                    appLanguage.value
                )
            )
        }
    }

    fun toggleBookmarkSocialItem(key: String) {
        viewModelScope.launch {
            val isNowSaved = repository.toggleSavedSocialItem(key)
            soundManager?.play(IslamicSoundCue.SUCCESS_ACTION)
            emitMessage(
                com.example.ui.social.socialFeedbackLabel(
                    if (isNowSaved) "saved_item" else "removed_saved",
                    appLanguage.value
                )
            )
        }
    }

    fun forwardItemInsideDh01(
        item: com.example.ui.social.ForwardableItem,
        recipient: UserAccountEntity,
        onResult: ((Result<Unit>) -> Unit)? = null
    ) {
        val actor = activeUser.value ?: return
        val lang = appLanguage.value
        val formattedBody = com.example.ui.social.buildForwardedMessageBody(
            title = item.title,
            body = item.body,
            originalAuthor = item.author,
            itemType = item.itemType,
            language = lang
        )
        viewModelScope.launch {
            val res = repository.forwardSocialItem(
                sender = actor,
                recipient = recipient,
                forwardedBody = formattedBody,
                languageCode = lang.code
            )
            res.onSuccess {
                soundManager?.play(IslamicSoundCue.MESSAGE_SENT)
                liveSyncRequests.tryEmit(Unit)
                emitMessage(
                    when (lang) {
                        AppLanguage.HAUSA -> "An tura wa ${recipient.fullName} ✓"
                        AppLanguage.ARABIC -> "تمت إعادة التوجيه إلى ${recipient.fullName} ✓"
                        AppLanguage.ENGLISH -> "Forwarded to ${recipient.fullName} ✓"
                    }
                )
            }.onFailure { err ->
                emitMessage(err.message ?: "Forward failed.")
            }
            onResult?.invoke(res)
        }
    }

    fun isUserAllowedForForwarding(member: UserAccountEntity): Boolean {
        val actorId = activeUser.value?.id
        if (member.id == actorId || !member.isActive || !member.isOwnerApproved) return false
        val reg = revokedRegistryState.value
        return member.isSingleOwnerAccount() || !reg.isUserRevoked(
            schoolIdNo = member.schoolIdNo,
            email = member.email,
            connectedGoogleEmail = member.connectedGoogleEmail,
            userId = member.id.toString()
        )
    }

    fun recordScreenCaptureAttempt(screenName: String) {
        val actor = activeUser.value
        viewModelScope.launch {
            repository.recordScreenCaptureAttempt(
                actorName = actor?.fullName ?: "Portal User",
                actorRole = actor?.role ?: "USER",
                screenName = screenName
            )
            soundManager?.play(IslamicSoundCue.WARNING_ALERT)
            emitMessage("Kariya: An hana Screenshot ko Screen Record a kan takardun DH!")
        }
    }

    fun addGalleryItem(title: String, caption: String, category: String, customUri: String) {
        val actor = requirePermission(DelegatedPermission.MANAGE_COMMS) ?: return
        viewModelScope.launch {
            repository.addGalleryItem(
                GalleryItemEntity(
                    title = title.trim(),
                    caption = caption.trim(),
                    category = category,
                    customImageUri = customUri,
                    eventDateLabel = todayDate(),
                    uploadedBy = actor.fullName
                ),
                actor
            )
            emitMessage("Added '$title' to School Gallery.")
        }
    }

    fun addCalendarEvent(title: String, type: String, dateLabel: String, hijriNote: String, desc: String) {
        val actor = requirePermission(DelegatedPermission.MANAGE_COMMS) ?: return
        viewModelScope.launch {
            repository.addCalendarEvent(
                CalendarEventEntity(
                    title = title.trim(),
                    eventType = type,
                    dateLabel = dateLabel.trim(),
                    hijriNote = hijriNote.trim(),
                    description = desc.trim()
                ),
                actor
            )
            liveSyncRequests.tryEmit(Unit)
            flushLiveWorkspaceNow()
            emitMessage("Calendar event added.")
        }
    }

    fun updateCalendarEvent(event: CalendarEventEntity) {
        val actor = requirePermission(DelegatedPermission.MANAGE_COMMS) ?: return
        viewModelScope.launch {
            repository.updateCalendarEvent(event, actor)
            liveSyncRequests.tryEmit(Unit)
            flushLiveWorkspaceNow()
            emitMessage("Calendar event updated.")
        }
    }

    fun deleteCalendarEvent(event: CalendarEventEntity) {
        val actor = requirePermission(DelegatedPermission.MANAGE_COMMS) ?: return
        viewModelScope.launch {
            repository.deleteCalendarEvent(event, actor)
            liveSyncRequests.tryEmit(Unit)
            flushLiveWorkspaceNow()
            emitMessage("Calendar event deleted.")
        }
    }

    fun createOrUpdateLiveClass(
        existing: CommunityPostEntity? = null,
        classTag: String,
        title: String,
        description: String,
        streamUrl: String,
        mediaUri: String,
        mediaType: String,
        scheduleLabel: String,
        isLiveNow: Boolean
    ) {
        val actor = activeUser.value ?: return
        val statusPrefix = if (isLiveNow) "LIVE" else "SCHEDULED"
        val encodedMeta = "$statusPrefix|${scheduleLabel.trim()}|${streamUrl.trim()}"
        if (existing == null) {
            createCommunityPost(
                classTag = classTag,
                postType = PostType.LIVE_CLASS,
                title = title.trim(),
                caption = description.trim(),
                mediaUri = mediaUri,
                mediaType = mediaType.ifBlank { if (streamUrl.isNotBlank()) "LIVE_LINK" else "TEXT" },
                eventDateLabel = encodedMeta
            )
        } else {
            updateOrReplaceCommunityPost(
                original = existing,
                classTag = classTag,
                postType = PostType.LIVE_CLASS,
                title = title.trim(),
                caption = description.trim(),
                mediaUri = mediaUri,
                mediaType = mediaType.ifBlank { existing.mediaType },
                eventDateLabel = encodedMeta
            )
        }
    }

    fun setLiveClassLiveStatus(session: CommunityPostEntity, isLive: Boolean) {
        val parts = session.eventDateLabel.split("|", limit = 3)
        val schedule = parts.getOrNull(1).orEmpty()
        val url = parts.getOrNull(2).orEmpty()
        val newMeta = "${if (isLive) "LIVE" else "ENDED"}|$schedule|$url"
        updateOrReplaceCommunityPost(
            original = session,
            classTag = session.classTag,
            postType = PostType.LIVE_CLASS,
            title = session.title,
            caption = session.caption,
            mediaUri = session.mediaUri,
            mediaType = session.mediaType,
            eventDateLabel = newMeta
        )
    }

    fun sendLiveChatMessage(post: CommunityPostEntity, kind: String, text: String, mediaUri: String = "") {
        val body = when (kind) {
            "VOICE" -> "[VOICE]$mediaUri|${text.trim()}"
            "VIDEO" -> "[VIDEO]$mediaUri|${text.trim()}"
            else -> text.trim()
        }
        if (body.isBlank()) return
        addCommentToPost(post, body)
    }

    fun deleteLiveChatMessage(comment: PostCommentEntity) {
        val actor = activeUser.value ?: return
        val canDelete = actor.isSingleOwnerAccount() || comment.authorName == actor.fullName
        if (!canDelete) {
            emitMessage("Only the sender or School Owner can delete this message.")
            return
        }
        viewModelScope.launch {
            repository.deletePostCommentById(comment.id)
            emitMessage("Message deleted.")
        }
    }

    fun updateNotificationPrefs(prefs: NotificationPrefs) {
        viewModelScope.launch {
            repository.updateNotificationPrefs(prefs)
            emitMessage("Notification preferences saved.")
        }
    }

    // Owner / Delegated Student Registration
    fun selfRegisterAsStudent(
        fullName: String,
        dateOfBirth: String,
        gender: String,
        photoUri: String,
        homeAddress: String,
        parentName: String,
        parentPhone: String,
        level: QuranLevelEntity,
        schoolClass: SchoolClassEntity,
        branch: BranchEntity,
        onSuccess: (StudentEntity) -> Unit
    ) {
        val actor = requirePermission(DelegatedPermission.MANAGE_STUDENTS) ?: return
        viewModelScope.launch {
            repository.selfRegisterAsStudent(
                fullName = fullName,
                dateOfBirth = dateOfBirth,
                gender = gender,
                photoUri = photoUri,
                homeAddress = homeAddress,
                parentName = parentName,
                parentPhone = parentPhone,
                level = level,
                schoolClass = schoolClass,
                branch = branch,
                actor = actor
            ).onSuccess { (student, _) ->
                cloudRepository.upsertCloudStudent(student)
                emitMessage("Registered! Permanent Student ID is ${student.studentCode} (${schoolClass.name}).")
                onSuccess(student)
            }.onFailure {
                emitMessage(it.message ?: "Registration failed.")
            }
        }
    }

    // Campus Community: Posts, Reels, Videos, Events, Follows & Comments
    fun createCommunityPost(
        classTag: String,
        postType: PostType,
        title: String,
        caption: String,
        mediaUri: String,
        mediaType: String,
        eventDateLabel: String = ""
    ) {
        val actor = activeUser.value ?: return
        if (title.isBlank() || caption.isBlank()) {
            emitMessage("Enter a title and caption.")
            return
        }
        viewModelScope.launch {
            val saved = repository.createCommunityPost(
                authorUid = currentUserId,
                authorName = actor.fullName,
                authorRole = actor.role,
                classTag = classTag,
                postType = postType,
                title = title,
                caption = caption,
                mediaUri = mediaUri,
                mediaType = mediaType,
                eventDateLabel = eventDateLabel
            )
            cloudRepository.publishCloudCommunityPost(saved)
            flushLiveWorkspaceNow()
            soundManager?.play(IslamicSoundCue.MESSAGE_SENT)
            emitMessage("${postType.label} published to campus feed • Masha Allah")
        }
    }

    fun updateOrReplaceCommunityPost(
        original: CommunityPostEntity,
        classTag: String,
        postType: PostType,
        title: String,
        caption: String,
        mediaUri: String,
        mediaType: String,
        eventDateLabel: String = ""
    ) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.updateCommunityPost(
                original = original,
                actor = actor,
                actorUid = currentUserId,
                classTag = classTag,
                postType = postType,
                title = title,
                caption = caption,
                mediaUri = mediaUri,
                mediaType = mediaType,
                eventDateLabel = eventDateLabel
            ).onSuccess { updated ->
                cloudRepository.updateCloudCommunityPost(updated)
                flushLiveWorkspaceNow()
                soundManager?.play(IslamicSoundCue.SUCCESS_ACTION)
                emitMessage(
                    when (appLanguage.value) {
                        AppLanguage.HAUSA -> "An gyara / sauya ${postType.label}: ${updated.title}"
                        AppLanguage.ARABIC -> "تم تعديل / استبدال ${postType.label}: ${updated.title}"
                        AppLanguage.ENGLISH -> "Updated / replaced ${postType.label}: ${updated.title}"
                    }
                )
            }.onFailure { emitMessage(it.message ?: "Update failed") }
        }
    }

    fun deleteCommunityPost(post: CommunityPostEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.deleteCommunityPost(
                post = post,
                actor = actor,
                actorUid = currentUserId
            ).onSuccess {
                cloudRepository.deleteCloudCommunityPost(post)
                flushLiveWorkspaceNow()
                emitMessage(
                    when (appLanguage.value) {
                        AppLanguage.HAUSA -> "An goge ${post.title}."
                        AppLanguage.ARABIC -> "تم حذف ${post.title}."
                        AppLanguage.ENGLISH -> "Deleted ${post.title}."
                    }
                )
            }.onFailure { emitMessage(it.message ?: "Delete failed") }
        }
    }

    fun toggleLikePost(post: CommunityPostEntity) {
        viewModelScope.launch {
            val updated = repository.toggleLikePost(post)
            soundManager?.play(IslamicSoundCue.SUCCESS_ACTION)
            runCatching {
                cloudRepository.updateCommunityPostEngagement(
                    post = updated,
                    likesCount = updated.likesCount,
                    commentsCount = updated.commentsCount
                )
            }
        }
    }

    fun addCommentToPost(post: CommunityPostEntity, body: String) {
        val actor = activeUser.value ?: return
        if (body.isBlank()) return
        viewModelScope.launch {
            val updated = repository.addCommentToPost(post, currentUserId, actor.fullName, actor.role, body)
            soundManager?.play(IslamicSoundCue.MESSAGE_SENT)
            runCatching {
                cloudRepository.updateCommunityPostEngagement(
                    post = updated,
                    likesCount = updated.likesCount,
                    commentsCount = updated.commentsCount
                )
            }
        }
    }

    fun toggleFollow(targetId: String, targetName: String, targetRole: String, targetType: String) {
        val actor = activeUser.value
        val followerKey = actor?.schoolIdNo?.ifBlank { currentUserId } ?: currentUserId
        viewModelScope.launch {
            val isNowFollowing = repository.toggleFollow(
                followerUid = followerKey,
                targetId = targetId,
                targetName = targetName,
                targetRole = targetRole,
                targetType = targetType
            )
            cloudRepository.syncFollowStateCloud(targetId, targetName, targetRole, targetType, isNowFollowing)
            soundManager?.play(if (isNowFollowing) IslamicSoundCue.SUCCESS_ACTION else IslamicSoundCue.MESSAGE_RECEIVED)
            emitMessage(if (isNowFollowing) "Following $targetName" else "Unfollowed $targetName")
        }
    }

    fun toggleEventRsvp(event: CalendarEventEntity, status: String = "GOING") {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            val active = repository.toggleEventRsvp(event.id, currentUserId, actor.fullName, status)
            emitMessage(if (active) "RSVP saved ($status) for ${event.title}" else "RSVP removed for ${event.title}")
        }
    }

    // Class-by-Class ("Aji-Aji") Lessons & Student Study Submissions + Teacher Improvement
    fun addClassLesson(schoolClass: SchoolClassEntity, weekLabel: String, title: String, summary: String, dueDateLabel: String) {
        val actor = requirePermission(DelegatedPermission.MANAGE_CLASSES) ?: return
        if (title.isBlank() || summary.isBlank()) {
            emitMessage("Lesson title and summary are required.")
            return
        }
        viewModelScope.launch {
            repository.addClassLesson(
                ClassLessonEntity(
                    classId = schoolClass.id,
                    className = schoolClass.name,
                    levelName = schoolClass.levelName,
                    weekLabel = weekLabel.ifBlank { "Current Week" },
                    title = title.trim(),
                    topicSummary = summary.trim(),
                    teacherName = actor.fullName,
                    dueDateLabel = dueDateLabel.trim()
                ),
                actor
            )
            emitMessage("Lesson added to ${schoolClass.name}.")
        }
    }

    fun submitStudentStudy(
        student: StudentEntity,
        schoolClass: SchoolClassEntity,
        category: StudyCategory,
        surahOrTopic: String,
        notes: String,
        mediaUri: String,
        mediaType: String
    ) {
        if (surahOrTopic.isBlank()) {
            emitMessage("Enter the Surah, verses, or topic you studied.")
            return
        }
        viewModelScope.launch {
            val saved = repository.submitStudentStudy(
                ownerUid = currentUserId,
                student = student,
                schoolClass = schoolClass,
                category = category,
                surahOrTopic = surahOrTopic,
                notes = notes,
                mediaUri = mediaUri,
                mediaType = mediaType
            )
            cloudRepository.submitStudyCloud(saved)
            soundManager?.play(IslamicSoundCue.MESSAGE_RECEIVED)
            emitMessage("Submitted to ${schoolClass.name} for teacher review • Alhamdulillah")
        }
    }

    fun reviewStudentStudy(
        submission: StudySubmissionEntity,
        status: SubmissionStatus,
        gradeScore: Int,
        feedback: String
    ) {
        val actor = requirePermission(DelegatedPermission.REVIEW_STUDY) ?: return
        if (feedback.isBlank()) {
            emitMessage("Enter teacher improvement notes for the student.")
            return
        }
        viewModelScope.launch {
            val updated = repository.reviewStudentStudy(submission, status, gradeScore, feedback, actor)
            cloudRepository.reviewStudyCloud(updated)
            soundManager?.play(IslamicSoundCue.STUDY_VERIFIED)
            emitMessage("Updated feedback & score for ${submission.studentName} • La ilaha illallah")
        }
    }

    fun syncAllLocalToCloud() {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            var syncedStudents = 0
            var syncedPayments = 0
            students.value.forEach { s ->
                if (cloudRepository.upsertCloudStudent(s).isSuccess) syncedStudents++
            }
            payments.value.forEach { p ->
                if (cloudRepository.upsertCloudPayment(p).isSuccess) syncedPayments++
            }
            val totalNgn = payments.value.sumOf { it.amountNgn }
            val backupRes = cloudRepository.createCloudBackup(
                label = "Cloud Sync (${todayDate()})",
                studentCount = students.value.size,
                paymentCount = payments.value.size,
                totalCollectedNgn = totalNgn,
                exportedBy = actor.fullName,
                summaryText = "Synced $syncedStudents students and $syncedPayments fee receipts (Total ₦$totalNgn)."
            )
            backupRes.onSuccess {
                emitMessage("Cloud sync complete: $syncedStudents students, $syncedPayments receipts saved to Firestore.")
            }.onFailure {
                emitMessage(it.message ?: "Cloud sync encountered an error.")
            }
        }
    }

    fun generateBackupSnapshot(onJsonReady: (String) -> Unit) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            val studentsList = students.value
            val paymentsList = payments.value
            val json = repository.buildBackupJson(
                studentsList, paymentsList, teachers.value, classes.value, examResults.value, actor
            )
            cloudRepository.createCloudBackup(
                label = "Backup ${todayDate()}",
                studentCount = studentsList.size,
                paymentCount = paymentsList.size,
                totalCollectedNgn = paymentsList.sumOf { it.amountNgn },
                exportedBy = actor.fullName,
                summaryText = json.take(3800)
            )
            onJsonReady(json)
            emitMessage("Backup snapshot saved locally & to Cloud Firestore.")
        }
    }

    fun registerCurrentDeviceHeartbeat() {
        val user = activeUser.value ?: return
        val telemetry = appContext?.let {
            com.example.ui.security.SecurityNotificationHelper.captureDeviceInfo(it)
        }
        val deviceModel = buildString {
            append(telemetry?.manufacturerModel ?: "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}".trim().ifBlank { "Android Device" })
            val os = telemetry?.osVersion.orEmpty()
            if (os.isNotBlank()) append(" ($os)")
        }
        viewModelScope.launch {
            val deviceId = repository.getOrCreateDeviceFingerprintId()
            val authorized = repository.isCurrentDeviceAuthorizedForUser(user, deviceId)
            if (!authorized) {
                clearSensitiveInMemoryState()
                repository.forceClearSessionForRemoval(com.example.data.repository.DEVICE_NOT_REGISTERED_MESSAGE)
                runCatching { cloudRepository.setCloudPortalSessionActive(active = false, lastRoute = "home") }
                emitMessage(com.example.data.repository.DEVICE_NOT_REGISTERED_MESSAGE)
                return@launch
            }
            if (telemetry != null) {
                repository.saveDeviceMetadata(
                    com.example.data.repository.DeviceMetadataRecord(
                        deviceId = deviceId,
                        deviceName = telemetry.deviceName.ifBlank { deviceModel },
                        manufacturer = telemetry.manufacturer,
                        model = telemetry.model,
                        boardHardware = telemetry.boardHardware,
                        platform = telemetry.platformLabel,
                        osVersion = telemetry.osVersion,
                        viewportInfo = telemetry.viewportInfo,
                        timeZoneId = telemetry.timeZoneId,
                        languageTag = telemetry.languageTag,
                        capturedAt = System.currentTimeMillis(),
                        lastSeenLabel = telemetry.locationLabel
                    )
                )
            }
            repository.registerOrHeartbeatDevice(deviceId, deviceModel, user)
        }
    }

    fun setDeviceApproval(device: ApprovedDeviceEntity, approved: Boolean, revoked: Boolean) {
        val actor = requirePermission(DelegatedPermission.MANAGE_SETTINGS) ?: return
        viewModelScope.launch {
            repository.setDeviceApproval(device, approved, revoked, actor)
            emitMessage(
                when {
                    revoked -> "An toshe na'urar / Blocked device: ${device.deviceName}"
                    approved -> "An amince da na'urar / Approved device: ${device.deviceName}"
                    else -> "Updated device ${device.deviceName}"
                }
            )
        }
    }

    fun blockDeviceFromAuditLog(log: AuditLogEntity) {
        val actor = requirePermission(DelegatedPermission.MANAGE_SETTINGS) ?: return
        viewModelScope.launch {
            val blocked = repository.blockDeviceFromAuditRef(log.targetRef, log.details, actor)
            if (blocked) {
                emitMessage("An toshe wannan device da ƙoƙarin shiga na ƙarya. / Device blocked.")
            } else {
                emitMessage("Babu Device ID a wannan rahoto don toshewa.")
            }
        }
    }

    fun generatePeriodInvoices(feeType: FeeType, periodKey: String, dueDateLabel: String) {
        val actor = requirePermission(DelegatedPermission.MANAGE_FEES) ?: return
        val cfg = schoolConfig.value
        val amount = when (feeType) {
            FeeType.ADMISSION -> cfg.admissionFeeNgn
            FeeType.MONTHLY -> cfg.monthlyFeeNgn
            FeeType.WALIMA_SAUKA -> cfg.walimaSaukaFeeNgn
            FeeType.ANNUAL -> cfg.annualFeeNgn
            FeeType.KHATMUL -> cfg.khatmulFeeNgn
            FeeType.ARREARS -> 0
        }
        viewModelScope.launch {
            val res = repository.generateInvoicesForActiveStudents(
                studentsList = students.value,
                feeType = feeType,
                periodKey = periodKey,
                amountNgn = amount,
                dueDateLabel = dueDateLabel,
                actor = actor
            )
            res.onSuccess { count ->
                emitMessage(
                    if (count > 0) "Issued $count ${feeType.label} invoices for $periodKey."
                    else "All active students already have a ${feeType.label} invoice for $periodKey."
                )
            }.onFailure {
                emitMessage(it.message ?: "Unable to generate invoices.")
            }
        }
    }

    fun withdrawStudent(student: StudentEntity, reason: String) {
        val actor = requirePermission(DelegatedPermission.MANAGE_STUDENTS) ?: return
        viewModelScope.launch {
            repository.withdrawStudent(student, reason, actor)
            emitMessage("${student.fullName} marked Withdrawn. Permanent ID ${student.studentCode} remains permanently locked.")
        }
    }

    fun reactivateStudent(student: StudentEntity, reason: String) {
        val actor = requirePermission(DelegatedPermission.MANAGE_STUDENTS) ?: return
        viewModelScope.launch {
            repository.reactivateStudent(student, reason, actor)
            emitMessage("${student.fullName} (${student.studentCode}) reactivated with existing arrears retained.")
        }
    }

    fun exportStudentsCsv(): String = repository.buildStudentsCsv(students.value)

    fun exportPaymentsCsv(): String = repository.buildPaymentsCsv(payments.value)

    // --- OWNER COMMAND CENTER (/command) ---
    fun ownerQuickRegisterMember(
        fullName: String,
        role: UserRole,
        requestedSchoolIdNo: String,
        phone: String,
        email: String,
        classOrDepartment: String,
        password: String,
        alsoAddToDirectory: Boolean = true,
        qualifications: String = "Qur'an & Islamic Studies",
        onResult: (Result<UserAccountEntity>) -> Unit = {}
    ) {
        val actor = activeUser.value ?: return
        if (!actor.isSingleOwnerAccount()) {
            val err = Result.failure<UserAccountEntity>(SecurityException("Owner-only command."))
            emitMessage("Owner-only command.")
            onResult(err)
            return
        }
        viewModelScope.launch {
            val perms = role.defaultRecommendedPermissions()
            val result = repository.registerUserByOwner(
                actor = actor,
                fullName = fullName.trim(),
                role = role,
                requestedSchoolIdNo = requestedSchoolIdNo.trim(),
                phone = phone.trim(),
                email = email.trim(),
                classOrDepartment = classOrDepartment.trim(),
                password = password,
                branchId = branches.value.firstOrNull()?.id ?: 1L,
                delegatedPermissions = perms
            )
            result.onSuccess { savedUser ->
                val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                if (alsoAddToDirectory && role == UserRole.TEACHER) {
                    repository.saveTeacher(
                        TeacherEntity(
                            fullName = savedUser.fullName,
                            phone = savedUser.phone,
                            email = savedUser.email.takeUnless { it.endsWith(".local") } ?: "",
                            qualifications = qualifications.ifBlank { "Qur'an & Islamic Studies" },
                            branchId = savedUser.branchId,
                            assignedClassesSummary = classOrDepartment.trim(),
                            employmentStatus = EmploymentStatus.ACTIVE.name,
                            joinedDate = today
                        ),
                        actor
                    )
                } else if (alsoAddToDirectory && (role == UserRole.MANAGER || role == UserRole.ADMIN || role == UserRole.ACCOUNTANT || role == UserRole.DIRECTOR || role == UserRole.ACADEMIC_MANAGER || role == UserRole.REGISTRAR)) {
                    repository.saveStaff(
                        StaffEntity(
                            fullName = savedUser.fullName,
                            jobTitle = role.label,
                            department = classOrDepartment.trim().ifBlank { "Administration" },
                            phone = savedUser.phone,
                            email = savedUser.email.takeUnless { it.endsWith(".local") } ?: "",
                            responsibilities = "Owner-registered ${role.label}",
                            assignedPermissions = DelegatedPermission.toCsv(perms),
                            employmentStatus = EmploymentStatus.ACTIVE.name,
                            branchId = savedUser.branchId,
                            joinedDate = today
                        ),
                        actor
                    )
                }
                val cloudSyncRes = if (actor.isSingleOwnerAccount()) {
                    cloudRepository.upsertPortalAccount(savedUser, clearBinding = false)
                } else {
                    Result.success(Unit)
                }
                flushLiveWorkspaceNow()
                soundManager?.play(IslamicSoundCue.SUCCESS_ACTION)
                emitMessage(
                    if (cloudSyncRes.isSuccess) {
                        "Registered ${savedUser.fullName} (${savedUser.schoolIdNo}) ✓"
                    } else {
                        "Registered ${savedUser.fullName} (${savedUser.schoolIdNo}) locally; cloud sync failed (${cloudSyncRes.exceptionOrNull()?.message ?: "offline"})."
                    }
                )
            }.onFailure { err ->
                emitMessage(err.message ?: "Unable to register user.")
            }
            onResult(result)
        }
    }

    fun ownerQuickAddStudent(
        fullName: String,
        gender: String,
        parentName: String,
        parentPhone: String,
        level: QuranLevelEntity?,
        schoolClass: SchoolClassEntity?,
        initialPassword: String = "",
        onResult: (Result<StudentEntity>) -> Unit = {}
    ) {
        val actor = activeUser.value ?: return
        if (!actor.isSingleOwnerAccount()) {
            onResult(Result.failure(SecurityException("Owner-only command.")))
            return
        }
        val cleanName = fullName.trim()
        if (cleanName.isBlank()) {
            onResult(Result.failure(IllegalArgumentException("Student full name is required.")))
            return
        }
        viewModelScope.launch {
            runCatching {
                val resolvedLevel = level ?: quranLevels.value.firstOrNull()
                    ?: QuranLevelEntity(
                        id = 1L,
                        orderIndex = 1,
                        name = "Atfalul Hikmah",
                        arabicTitle = "أطفال الحكمة",
                        targetJuzLabel = "Arabic Letters",
                        description = "Foundation level",
                        objectives = "Letters & basics"
                    )
                val branch = branches.value.firstOrNull()
                    ?: BranchEntity(
                        id = 1L,
                        code = "MAIN",
                        name = "Main Campus",
                        address = "DARUL HIKAM01 Main Campus",
                        phone = "",
                        managerName = actor.fullName,
                        isPrimary = true
                    )
                val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                val saved = repository.registerStudentDirectly(
                    fullName = cleanName,
                    dateOfBirth = "",
                    gender = gender.ifBlank { "Male" },
                    photoUri = "",
                    homeAddress = "",
                    parentName = parentName.trim(),
                    parentPhone = parentPhone.trim(),
                    parentEmail = "",
                    emergencyContact = parentPhone.trim(),
                    previousExperience = "",
                    level = resolvedLevel,
                    schoolClass = schoolClass,
                    branch = branch,
                    admissionDate = today,
                    arrearsNgn = 0,
                    actor = actor,
                    initialPortalPassword = initialPassword.trim(),
                    registrationNumber = ""
                )
                cloudRepository.upsertCloudStudent(saved)
                val cloudPortalRes = if (initialPassword.trim().length >= 6) {
                    repository.findLocalUserBySchoolId(saved.studentCode)?.let { portalUser ->
                        cloudRepository.upsertPortalAccount(portalUser, clearBinding = false)
                    } ?: Result.failure(IllegalStateException("Portal login row not found for sync."))
                } else {
                    Result.success(Unit)
                }
                flushLiveWorkspaceNow()
                soundManager?.play(IslamicSoundCue.SUCCESS_ACTION)
                emitMessage(
                    if (cloudPortalRes.isSuccess) {
                        "Added student ${saved.fullName} (${saved.studentCode}) ✓"
                    } else {
                        "Added ${saved.fullName} (${saved.studentCode}) locally; cloud login sync failed (${cloudPortalRes.exceptionOrNull()?.message ?: "offline"})."
                    }
                )
                saved
            }.onFailure { err ->
                emitMessage(err.message ?: "Unable to add student.")
            }.also(onResult)
        }
    }

    fun ownerApproveAllPendingUsers(onResult: (Result<Int>) -> Unit = {}) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            val res = repository.approveAllPendingUsersByOwner(actor)
            res.onSuccess { count ->
                cloudUsers.value.filter { !it.ownerApproved || !it.activeStatus }.forEach { cloudUser ->
                    val cid = cloudUser.userId.ifBlank { cloudUser.id }
                    if (cid.isNotBlank()) {
                        cloudRepository.approveUserAsOwner(cid, approved = true)
                    }
                }
                cloudRepository.syncAllLocalPortalAccounts(repository.getAllUsersSync())
                flushLiveWorkspaceNow()
                emitMessage("Approved & activated $count user account(s) ✓")
            }.onFailure { emitMessage(it.message ?: "Failed to approve all users.") }
            onResult(res)
        }
    }

    fun ownerToggleUserActive(target: UserAccountEntity, active: Boolean) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.toggleUserActiveByOwner(target, active, actor)
                .onSuccess {
                    val cloudMatch = findCloudUserMatch(target)
                    if (cloudMatch != null) {
                        cloudRepository.approveUserAsOwner(
                            targetUserId = cloudMatch.userId.ifBlank { cloudMatch.id },
                            approved = active && target.isOwnerApproved
                        )
                    }
                    val cloudSyncRes = cloudRepository.upsertPortalAccount(target.copy(isActive = active), clearBinding = false)
                    flushLiveWorkspaceNow()
                    emitMessage(
                        if (cloudSyncRes.isSuccess) {
                            "${target.fullName}: ${if (active) "Activated ✓" else "Suspended"}"
                        } else {
                            "${target.fullName} updated locally; cloud sync failed (${cloudSyncRes.exceptionOrNull()?.message ?: "offline"})."
                        }
                    )
                }
                .onFailure { emitMessage(it.message ?: "Update failed.") }
        }
    }

    fun ownerResetUserDevice(target: UserAccountEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.resetSingleUserDeviceByOwner(target, actor)
                .onSuccess {
                    val cloudSyncRes = cloudRepository.upsertPortalAccount(target.copy(boundDeviceId = ""), clearBinding = true)
                    flushLiveWorkspaceNow()
                    emitMessage(
                        if (cloudSyncRes.isSuccess) {
                            "Device lock cleared for ${target.fullName} ✓"
                        } else {
                            "Device lock cleared locally, but cloud sync failed (${cloudSyncRes.exceptionOrNull()?.message ?: "offline"})."
                        }
                    )
                }
                .onFailure { emitMessage(it.message ?: "Failed to clear device lock.") }
        }
    }

    fun ownerReportUserLostDevice(
        target: UserAccountEntity,
        lostDeviceId: String? = null,
        onResult: ((Result<UserAccountEntity>) -> Unit)? = null
    ) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            val res = repository.reportUserLostDeviceByOwner(target, lostDeviceId, actor)
            res.onSuccess { updated ->
                val isMulti = com.example.data.repository.UserDevicePolicyHelper.isMultiDevicePolicy(updated.boundDeviceId)
                val cloudRes = cloudRepository.upsertPortalAccount(
                    updated,
                    clearBinding = !isMulti && updated.boundDeviceId.isBlank()
                )
                flushLiveWorkspaceNow()
                emitMessage(
                    if (cloudRes.isSuccess) {
                        "Lost device revoked for ${target.fullName}. Replacement phone ready ✓"
                    } else {
                        "Lost device revoked locally; cloud sync failed (${cloudRes.exceptionOrNull()?.message ?: "offline"})."
                    }
                )
            }.onFailure { emitMessage(it.message ?: "Failed to revoke lost device.") }
            onResult?.invoke(res)
        }
    }

    fun ownerGenerateUserDeviceChange(
        target: UserAccountEntity,
        onResult: ((Result<String>) -> Unit)? = null
    ) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            val res = repository.generateUserDeviceChangeByOwner(target, actor)
            res.onSuccess { (updated, transferCode) ->
                val isMulti = com.example.data.repository.UserDevicePolicyHelper.isMultiDevicePolicy(updated.boundDeviceId)
                val cloudRes = cloudRepository.upsertPortalAccount(
                    updated,
                    clearBinding = !isMulti && updated.boundDeviceId.isBlank()
                )
                flushLiveWorkspaceNow()
                emitMessage(
                    if (cloudRes.isSuccess) {
                        "Device change authorized for ${target.fullName} (Code generated) ✓"
                    } else {
                        "Device change authorized locally; cloud sync failed (${cloudRes.exceptionOrNull()?.message ?: "offline"})."
                    }
                )
                onResult?.invoke(Result.success(transferCode))
            }.onFailure { err ->
                emitMessage(err.message ?: "Failed to authorize device change.")
                onResult?.invoke(Result.failure(err))
            }
        }
    }

    fun ownerSetUserDeviceLimit(
        target: UserAccountEntity,
        maxDevices: Int,
        onResult: ((Result<UserAccountEntity>) -> Unit)? = null
    ) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            val res = repository.setUserDeviceLimitByOwner(target, maxDevices, actor)
            res.onSuccess { updated ->
                val cloudRes = cloudRepository.upsertPortalAccount(
                    updated,
                    clearBinding = maxDevices == com.example.data.repository.UserDevicePolicyHelper.MIN_DEVICES
                )
                flushLiveWorkspaceNow()
                emitMessage(
                    if (cloudRes.isSuccess) {
                        "${target.fullName}: device limit set to $maxDevices ✓"
                    } else {
                        "Device limit updated locally ($maxDevices); cloud sync failed (${cloudRes.exceptionOrNull()?.message ?: "offline"})."
                    }
                )
            }.onFailure { emitMessage(it.message ?: "Failed to update device limit.") }
            onResult?.invoke(res)
        }
    }

    fun ownerDeleteStudent(student: StudentEntity) {
        val actor = activeUser.value ?: return
        if (!isOwnerOrDirector(actor)) {
            emitMessage("Only Owner (SUPER_ADMIN) and Director (DIRECTOR) can remove students.")
            return
        }
        viewModelScope.launch {
            repository.deleteStudentByOwner(student, actor)
                .onSuccess {
                    cloudRepository.deleteCloudStudentEverywhere(student.studentCode)
                    cloudRepository.writeAuditLog(
                        actorRole = actor.role,
                        action = "DELETE_STUDENT",
                        studentId = student.studentCode,
                        details = "Cross-creator removal of ${student.fullName} (${student.studentCode})"
                    )
                    flushLiveWorkspaceNow()
                    emitMessage("Removed student ${student.fullName} (${student.studentCode})")
                }
                .onFailure { emitMessage(it.message ?: "Delete failed.") }
        }
    }

    fun ownerDeleteClass(schoolClass: SchoolClassEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.deleteClassByOwner(schoolClass, actor)
                .onSuccess {
                    flushLiveWorkspaceNow()
                    emitMessage("Deleted class ${schoolClass.name}")
                }
                .onFailure { emitMessage(it.message ?: "Delete failed.") }
        }
    }

    fun ownerDeleteSubject(subject: SubjectEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.deleteSubjectByOwner(subject, actor)
                .onSuccess {
                    flushLiveWorkspaceNow()
                    emitMessage("Deleted subject ${subject.name}")
                }
                .onFailure { emitMessage(it.message ?: "Delete failed.") }
        }
    }

    fun ownerDeleteAnnouncement(announcement: AnnouncementEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.deleteAnnouncementByOwner(announcement, actor)
                .onSuccess {
                    flushLiveWorkspaceNow()
                    emitMessage("Deleted announcement '${announcement.title}'")
                }
                .onFailure { emitMessage(it.message ?: "Delete failed.") }
        }
    }

    fun ownerDeleteGalleryItem(item: GalleryItemEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.deleteGalleryItemByOwner(item, actor)
                .onSuccess {
                    flushLiveWorkspaceNow()
                    emitMessage("Deleted gallery item '${item.title}'")
                }
                .onFailure { emitMessage(it.message ?: "Delete failed.") }
        }
    }

    fun ownerDeleteExam(exam: ExamEntity) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            repository.deleteExamByOwner(exam, actor)
                .onSuccess {
                    flushLiveWorkspaceNow()
                    emitMessage("Deleted exam '${exam.title}'")
                }
                .onFailure { emitMessage(it.message ?: "Delete failed.") }
        }
    }

    fun ownerBulkWipe(
        target: SchoolRepository.OwnerBulkWipeTarget,
        onResult: (Result<String>) -> Unit = {}
    ) {
        val actor = activeUser.value ?: return
        viewModelScope.launch {
            val res = repository.bulkWipeByOwner(target, actor)
            res.onSuccess { msg ->
                when (target) {
                    SchoolRepository.OwnerBulkWipeTarget.STUDENTS -> {
                        cloudRepository.deleteAllCloudStudents()
                    }
                    SchoolRepository.OwnerBulkWipeTarget.PAYMENTS_AND_INVOICES -> {
                        cloudRepository.deleteAllCloudPayments()
                    }
                    SchoolRepository.OwnerBulkWipeTarget.FACTORY_KEEP_OWNER -> {
                        cloudRepository.deleteAllCloudStudents()
                        cloudRepository.deleteAllCloudPayments()
                        repository.initializeDefaults()
                        repository.ensureMissingDefaultTimetableSlots()
                    }
                    else -> Unit
                }
                flushLiveWorkspaceNow()
                emitMessage(msg)
            }.onFailure { err ->
                emitMessage(err.message ?: "Bulk command failed.")
            }
            onResult(res)
        }
    }

    companion object {
        fun factory(
            repository: SchoolRepository,
            cloudRepository: CloudSyncRepository,
            currentUserId: String,
            soundManager: IslamicSoundManager? = null,
            appContext: Context? = null
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SchoolViewModel(repository, cloudRepository, currentUserId, soundManager, appContext) as T
                }
            }
    }
}
