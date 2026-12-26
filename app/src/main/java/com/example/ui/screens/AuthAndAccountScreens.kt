package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DelegatedPermission
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRole
import com.example.data.remote.CloudUiState
import com.example.data.repository.SchoolRepository
import com.example.ui.SchoolViewModel
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutGoogleAndFirebase
import com.example.ui.components.*
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.*
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun GoogleSignInGateScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    val gateSubtitle = when (language) {
        AppLanguage.HAUSA -> "Tabbatar da na'urarka da Google sau ɗaya, sannan ka shiga da lambar shiga da kalmar sirri."
        AppLanguage.ARABIC -> "تحقق من جهازك عبر جوجل مرة واحدة ثم سجل الدخول برقمك التعريفي وكلمة المرور."
        AppLanguage.ENGLISH -> "Verify your device with Google once, then sign in with your Owner-issued ID and Password."
    }
    val syncCardTitle = when (language) {
        AppLanguage.HAUSA -> "Rike Bayanai na DH 01"
        AppLanguage.ARABIC -> "مزامنة بيانات دار الحكم ٠١"
        AppLanguage.ENGLISH -> "DH 01 Cloud Continuity"
    }
    val syncCardBody = when (language) {
        AppLanguage.HAUSA -> "Karatun ka, alamomin Mushaf, da bayanan makaranta za su ci gaba da kasancewa a tsare ko bayan sabunta manhajar."
        AppLanguage.ARABIC -> "تبقى تقدمك الدراسي وعلامات المصحف وسجلات المدرسة محفوظة بأمان بعد كل تحديث."
        AppLanguage.ENGLISH -> "Your school progress, Mushaf bookmarks, and records stay preserved safely across every app update."
    }
    val continueGoogleLabel = when (language) {
        AppLanguage.HAUSA -> "Ci gaba da Google"
        AppLanguage.ARABIC -> "المتابعة بحساب جوجل"
        AppLanguage.ENGLISH -> "Continue with Google"
    }

    Scaffold(
        containerColor = PureWhite
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(12.dp))
            SchoolLogoEmblem(size = 98.dp, transparent = true)

            IslamicHeroHeader(
                title = strings.appTitle,
                subtitle = gateSubtitle,
                badgeText = strings.portalBadge
            )

            Card(
                modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, BorderWarm)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = syncCardTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = EmeraldDeep
                    )
                    Text(
                        text = syncCardBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = DangerRed.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.4f))
                        ) {
                            val err = errorMessage.orEmpty()
                            Text(
                                text = err,
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = DangerRed
                            )
                        }
                    }

                    Button(
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = PureWhite,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Login, contentDescription = null)
                            Spacer(Modifier.width(10.dp))
                            Text(continueGoogleLabel, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AuthScreen(
    viewModel: SchoolViewModel,
    onAuthenticated: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val cloudProfileState by viewModel.cloudProfileState.collectAsStateWithLifecycle()
    val cloudStudentsState by viewModel.cloudStudentsState.collectAsStateWithLifecycle()
    val cloudPaymentsState by viewModel.cloudPaymentsState.collectAsStateWithLifecycle()
    val firebaseUser = Firebase.auth.currentUser
    val canEditOwnProfile = activeUser?.hasPermission(DelegatedPermission.EDIT_PROFILES) == true
    val roleLabel = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role }?.label ?: r.role } ?: "Member"

    var fullName by remember(activeUser?.fullName) { mutableStateOf(activeUser?.fullName.orEmpty()) }
    var phone by remember(activeUser?.phone) { mutableStateOf(activeUser?.phone.orEmpty()) }
    var linkedStudentCodes by remember(activeUser?.linkedStudentCodesCsv) { mutableStateOf(activeUser?.linkedStudentCodesCsv.orEmpty()) }

    var connectGoogleEmail by remember(activeUser?.connectedGoogleEmail, firebaseUser?.email) {
        mutableStateOf(activeUser?.connectedGoogleEmail?.ifBlank { firebaseUser?.email.orEmpty() } ?: firebaseUser?.email.orEmpty())
    }
    var connectFacebookId by remember(activeUser?.connectedFacebookId) {
        mutableStateOf(activeUser?.connectedFacebookId.orEmpty())
    }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            DarulTopBar(
                title = "Member Profile & Accounts",
                subtitle = activeUser?.schoolIdNo?.ifBlank { roleLabel } ?: "DARUL HIKAM01",
                onBack = onBack
            )
        },
        containerColor = CreamBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            IslamicHeroHeader(
                title = activeUser?.fullName ?: "Registered Member",
                subtitle = "ID No: ${activeUser?.schoolIdNo?.ifBlank { SchoolRepository.OWNER_ID } ?: "—"}\nRole: $roleLabel",
                badgeText = if (activeUser?.isSingleOwnerAccount() == true) "SOLE SCHOOL OWNER (DH-S001)" else "OWNER-REGISTERED PROFILE"
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SchoolLogoEmblem(size = 44.dp)
                    val syncSummary = when (cloudProfileState) {
                        is CloudUiState.Loading -> "Syncing with Cloud..."
                        is CloudUiState.Error -> "Cloud Sync Notice: ${(cloudProfileState as CloudUiState.Error).message}"
                        is CloudUiState.Success -> {
                            val sc = (cloudStudentsState as? CloudUiState.Success)?.data?.size ?: 0
                            val pc = (cloudPaymentsState as? CloudUiState.Success)?.data?.size ?: 0
                            "Cloud Continuity Active • $sc students, $pc receipts"
                        }
                    }
                    Text(syncSummary, color = GoldLight, style = MaterialTheme.typography.labelLarge)
                }
            }

            // Official School Profile Card (Strictly Read-Only unless Owner or Delegated EDIT_PROFILES)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, BorderWarm)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Official School Profile", style = MaterialTheme.typography.titleMedium, color = EmeraldDeep)
                        StatusPill(
                            text = if (canEditOwnProfile) "Editable" else "Owner-Locked",
                            backgroundColor = if (canEditOwnProfile) EmeraldSoft else GoldLight,
                            contentColor = if (canEditOwnProfile) EmeraldDeep else GoldDark
                        )
                    }

                    if (!canEditOwnProfile) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = GoldLight.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = "Babu mai iya gyara ko da sunansa sai ta ɓangaren Owner. Tuntuɓi DARUL HIKAM01 Owner idan kana buƙatar gyara bayananka.",
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary
                            )
                        }
                        val userSnap = activeUser
                        ProfileReadOnlyRow("ID No", userSnap?.schoolIdNo?.ifBlank { "—" } ?: "—")
                        ProfileReadOnlyRow("Full Name", userSnap?.fullName ?: "—")
                        ProfileReadOnlyRow("Role", roleLabel)
                        ProfileReadOnlyRow("Phone", userSnap?.phone?.ifBlank { "—" } ?: "—")
                        if (!userSnap?.gender.isNullOrBlank()) ProfileReadOnlyRow("Gender", userSnap.gender)
                        if (!userSnap?.dateOfBirth.isNullOrBlank()) ProfileReadOnlyRow("Date of Birth", userSnap.dateOfBirth)
                        if (!userSnap?.classOrDepartment.isNullOrBlank()) ProfileReadOnlyRow("Class / Dept", userSnap.classOrDepartment)
                        if (!userSnap?.homeAddress.isNullOrBlank()) ProfileReadOnlyRow("Address", userSnap.homeAddress)
                        if (!userSnap?.linkedStudentCodesCsv.isNullOrBlank()) {
                            ProfileReadOnlyRow("Linked Student IDs", userSnap.linkedStudentCodesCsv)
                        }
                    } else {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text("Full Name") },
                            leadingIcon = { Icon(Icons.Default.Person, null) },
                            modifier = Modifier.fillMaxWidth().testTag("auth_name_input"),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Phone Number") },
                            leadingIcon = { Icon(Icons.Default.Phone, null) },
                            modifier = Modifier.fillMaxWidth().testTag("auth_phone_input"),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = linkedStudentCodes,
                            onValueChange = { linkedStudentCodes = it },
                            label = { Text("Linked Student ID(s)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                viewModel.updateCloudProfile(fullName, phone, linkedStudentCodes, activeUser?.schoolIdNo.orEmpty())
                                onAuthenticated()
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("auth_submit_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                        ) {
                            Text("Save Profile Changes")
                        }
                    }

                    // Show delegated permissions granted by Owner
                    val delegated = activeUser?.delegatedPermissions().orEmpty()
                    HorizontalDivider(color = BorderWarm)
                    Text("Owner-Granted Permissions (${delegated.size})", style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                    if (activeUser?.isSingleOwnerAccount() == true) {
                        StatusPill("Full Exclusive Owner Authority (All 16 Permissions)", GoldLight, GoldDark)
                    } else if (delegated.isEmpty()) {
                        Text(
                            "Standard Member: View/Post/Reel/Video/Events, Submit Class Study & Answers, Read Mushaf & Documents, DH ASSISTANT, In-App Chrome Browser.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    } else {
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            delegated.forEach { perm ->
                                StatusPill(perm.label, EmeraldSoft, EmeraldDeep)
                            }
                        }
                    }
                }
            }

            // Post-Registration Google & Facebook Account Connecting Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, EmeraldMedium.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Link, contentDescription = null, tint = EmeraldDeep)
                        Text("Connect Google & Facebook", style = MaterialTheme.typography.titleMedium, color = EmeraldDeep)
                    }
                    Text(
                        "Bayan Owner ya yi maka rijista, zaka iya haɗa Google Account ɗinka da Facebook ID/Username anan don tantancewa da haɗin kai.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                    OutlinedTextField(
                        value = connectGoogleEmail,
                        onValueChange = { connectGoogleEmail = it },
                        label = { Text("Connected Google Account") },
                        placeholder = { Text("example@gmail.com") },
                        leadingIcon = { Icon(Icons.Default.Email, null) },
                        modifier = Modifier.fillMaxWidth().testTag("connect_google_input"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = connectFacebookId,
                        onValueChange = { connectFacebookId = it },
                        label = { Text("Connected Facebook ID / Profile Name") },
                        placeholder = { Text("e.g. facebook.com/your.name or @username") },
                        leadingIcon = { Icon(Icons.Default.Public, null) },
                        modifier = Modifier.fillMaxWidth().testTag("connect_facebook_input"),
                        singleLine = true
                    )
                    Button(
                        onClick = { viewModel.connectSocialAccounts(connectGoogleEmail, connectFacebookId) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_social_connect_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                    ) {
                        Icon(Icons.Default.Link, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Save Google & Facebook Connection")
                    }
                }
            }

            OutlinedButton(
                onClick = { showSignOutConfirm = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("auth_sign_out_button"),
                border = BorderStroke(1.dp, DangerRed),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
            ) {
                Icon(Icons.Default.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Log Out")
            }
        }
    }

    if (showSignOutConfirm) {
        LogoutConfirmationDialog(
            confirmTag = "confirm_auth_sign_out_btn",
            onConfirm = {
                showSignOutConfirm = false
                signOutGoogleAndFirebase(
                    credentialManager = credentialManager,
                    scope = scope,
                    onBeforeFirebaseSignOut = { viewModel.prepareSignOut() }
                )
            },
            onDismiss = { showSignOutConfirm = false }
        )
    }
}

@Composable
private fun ProfileReadOnlyRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = InkMuted, modifier = Modifier.weight(0.42f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = InkPrimary, fontWeight = FontWeight.Medium, modifier = Modifier.weight(0.58f))
    }
}

@Composable
fun UserPermissionsScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val branches by viewModel.branches.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val isSingleOwner = viewModel.isSingleOwner()
    val canManageUsers = activeUser?.hasPermission(DelegatedPermission.MANAGE_USERS) == true
    val vaultLabels = rememberOwnerVaultLabels()

    var searchQuery by remember { mutableStateOf("") }
    var selectedRoleFilter by remember { mutableStateOf<UserRole?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var viewingUser by remember { mutableStateOf<UserAccountEntity?>(null) }
    var editingUser by remember { mutableStateOf<UserAccountEntity?>(null) }
    var passwordResetUser by remember { mutableStateOf<UserAccountEntity?>(null) }
    var approvingPendingUser by remember { mutableStateOf<UserAccountEntity?>(null) }
    var removingUser by remember { mutableStateOf<UserAccountEntity?>(null) }

    val filteredUsers = remember(users, searchQuery, selectedRoleFilter) {
        val q = searchQuery.trim().lowercase()
        users.filter { user ->
            val roleMatches = selectedRoleFilter == null || user.role == selectedRoleFilter?.name
            val queryMatches = q.isEmpty() ||
                user.fullName.lowercase().contains(q) ||
                user.schoolIdNo.lowercase().contains(q) ||
                user.phone.lowercase().contains(q) ||
                user.email.lowercase().contains(q) ||
                user.classOrDepartment.lowercase().contains(q) ||
                user.homeAddress.lowercase().contains(q)
            roleMatches && queryMatches
        }
    }

    Scaffold(
        topBar = {
            DarulTopBar(
                title = "Owner Registration & Delegation",
                subtitle = "Register Members & Grant Any Permission",
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (canManageUsers) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = EmeraldDeep,
                    contentColor = PureWhite,
                    modifier = Modifier.testTag("fab_owner_register_user"),
                    icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                    text = { Text("Register Member") }
                )
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        if (!canManageUsers) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(
                    icon = Icons.Default.AdminPanelSettings,
                    title = "Owner Authority Required",
                    message = "Owner ne kaɗai ke iya yin rijistar ɗalibai, malamai, administrators da iyaye, ko bada izinin kowane aiki a DARUL HIKAM01."
                )
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val strings = LocalAppStrings.current
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = GoldLight),
                    border = BorderStroke(1.dp, GoldAccent)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(vaultLabels.ownerNoticeTitle, style = MaterialTheme.typography.titleMedium, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                        Text(
                            vaultLabels.ownerNoticeBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldSoft.copy(alpha = 0.75f)
                        ) {
                            Text(
                                text = if (isSingleOwner) vaultLabels.ownerOnlyPassNote else strings.postOpenForAllNotice,
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldDeep
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(vaultLabels.searchHint) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = EmeraldDeep) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search", tint = InkMuted)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("owner_users_search_input")
                )
            }

            item {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedRoleFilter == null,
                        onClick = { selectedRoleFilter = null },
                        label = { Text("${vaultLabels.allRoles} (${users.size})") }
                    )
                    UserRole.entries.forEach { roleOpt ->
                        val count = users.count { it.role == roleOpt.name }
                        if (count > 0) {
                            FilterChip(
                                selected = selectedRoleFilter == roleOpt,
                                onClick = { selectedRoleFilter = if (selectedRoleFilter == roleOpt) null else roleOpt },
                                label = { Text("${roleOpt.label} ($count)") }
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "Registered School Accounts (${filteredUsers.size})")
            }

            items(filteredUsers, key = { it.id }) { user ->
                val userRole = enumValues<UserRole>().firstOrNull { it.name == user.role } ?: UserRole.STUDENT
                val targetIsSingleOwner = user.isSingleOwnerAccount()
                val delegatedSet = user.delegatedPermissions()

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, if (targetIsSingleOwner) GoldAccent else BorderWarm)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(user.fullName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${user.phone.ifBlank { "-" }} • ${user.classOrDepartment.ifBlank { userRole.label }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldDeep,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (user.homeAddress.isNotBlank() || user.gender.isNotBlank() || user.dateOfBirth.isNotBlank()) {
                                    Text(
                                        listOf(user.gender, user.dateOfBirth, user.homeAddress)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkMuted
                                    )
                                }
                                if (user.email.isNotBlank()) {
                                    Text(user.email, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                StatusPill(
                                    text = userRole.label,
                                    backgroundColor = if (targetIsSingleOwner) GoldLight else if (user.isActive) EmeraldSoft else GoldLight,
                                    contentColor = if (targetIsSingleOwner) GoldDark else if (user.isActive) EmeraldDeep else DangerRed
                                )
                                StatusPill(
                                    text = if (user.isOwnerApproved || targetIsSingleOwner) vaultLabels.approvedText else vaultLabels.pendingText,
                                    backgroundColor = if (user.isOwnerApproved || targetIsSingleOwner) EmeraldSoft else GoldLight,
                                    contentColor = if (user.isOwnerApproved || targetIsSingleOwner) EmeraldDeep else GoldDark
                                )
                            }
                        }

                        if (isSingleOwner) {
                            OwnerCredentialRow(
                                user = user,
                                isSingleOwner = true,
                                viewModel = viewModel,
                                labels = vaultLabels,
                                onRequestPasswordReset = {
                                    if (!user.isOwnerApproved || user.passwordHash == SchoolRepository.AWAITING_OWNER_CREDENTIALS) {
                                        approvingPendingUser = user
                                    } else {
                                        passwordResetUser = user
                                    }
                                }
                            )
                        } else {
                            Text(
                                "${vaultLabels.idLabel}: ${user.schoolIdNo.ifBlank { "-" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldDeep,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (user.connectedGoogleEmail.isNotBlank() || user.connectedFacebookId.isNotBlank()) {
                            Text(
                                buildString {
                                    if (user.connectedGoogleEmail.isNotBlank()) append("Google: ${user.connectedGoogleEmail}  ")
                                    if (user.connectedFacebookId.isNotBlank()) append("FB: ${user.connectedFacebookId}")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldMedium
                            )
                        }

                        Text(
                            text = if (targetIsSingleOwner) {
                                "Permissions: ALL ${DelegatedPermission.entries.size} Owner Controls"
                            } else if (delegatedSet.isEmpty()) {
                                "Permissions: Standard Read / Community / Study Only (No Edit/Delete)"
                            } else {
                                "Delegated (${delegatedSet.size}): ${delegatedSet.joinToString(", ") { it.label }}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )

                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (isSingleOwner) {
                                TextButton(
                                    onClick = { viewingUser = user },
                                    modifier = Modifier.testTag("view_full_details_${user.id}")
                                ) {
                                    Text(vaultLabels.fullDetailsBtn, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (!targetIsSingleOwner && isSingleOwner) {
                                if (!user.isOwnerApproved || user.passwordHash == SchoolRepository.AWAITING_OWNER_CREDENTIALS) {
                                    TextButton(
                                        onClick = { approvingPendingUser = user },
                                        modifier = Modifier.testTag("approve_issue_creds_${user.id}")
                                    ) {
                                        Text("Issue ID & Pass", color = EmeraldDeep, fontWeight = FontWeight.Bold)
                                    }
                                }
                                TextButton(onClick = { passwordResetUser = user }) {
                                    Text("Password", color = GoldDark)
                                }
                                TextButton(
                                    onClick = { removingUser = user },
                                    modifier = Modifier.testTag("remove_user_${user.id}")
                                ) {
                                    Text("Remove", color = DangerRed)
                                }
                            }
                            if (!targetIsSingleOwner || isSingleOwner) {
                                TextButton(
                                    onClick = { editingUser = user },
                                    modifier = Modifier.testTag("configure_user_${user.id}")
                                ) {
                                    Text(vaultLabels.editBtn, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    viewingUser?.let { target ->
        val freshTarget = users.firstOrNull { it.id == target.id } ?: target
        val linkedStudent = remember(freshTarget.schoolIdNo, freshTarget.linkedStudentCodesCsv, students) {
            students.firstOrNull { st ->
                freshTarget.schoolIdNo.isNotBlank() && st.studentCode.equals(freshTarget.schoolIdNo, ignoreCase = true)
            }
        }
        OwnerMemberDetailsDialog(
            user = freshTarget,
            linkedStudent = linkedStudent,
            isSingleOwner = isSingleOwner,
            viewModel = viewModel,
            onDismiss = { viewingUser = null },
            onEditClick = {
                viewingUser = null
                editingUser = freshTarget
            },
            onResetPasswordClick = {
                viewingUser = null
                if (!freshTarget.isOwnerApproved || freshTarget.passwordHash == SchoolRepository.AWAITING_OWNER_CREDENTIALS) {
                    approvingPendingUser = freshTarget
                } else {
                    passwordResetUser = freshTarget
                }
            }
        )
    }

    // Owner Complete Registration Dialog (Full School Profile + Auto/Custom ID No + Optional Initial Delegations)
    if (showCreateDialog) {
        var role by remember { mutableStateOf(UserRole.STUDENT) }
        var idNo by remember { mutableStateOf("") }
        var fullName by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var gender by remember { mutableStateOf("Male") }
        var dob by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var classOrDept by remember { mutableStateOf(classes.firstOrNull()?.name ?: "") }
        var linkedCodes by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var confirm1 by remember { mutableStateOf("") }
        var confirm2 by remember { mutableStateOf("") }
        var confirm3 by remember { mutableStateOf("") }
        var selectedPerms by remember { mutableStateOf<Set<DelegatedPermission>>(emptySet()) }
        var createAvatarDataUrl by remember { mutableStateOf("") }
        var createPhotoError by remember { mutableStateOf<String?>(null) }
        val createPasswordsMatch = password.length >= 6 &&
            confirm1 == password && confirm2 == password && confirm3 == password
        val createLanguage = LocalAppLanguage.current

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Owner Member Registration") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.ui.components.InlineMandatoryPhotoPicker(
                        avatarDataUrl = createAvatarDataUrl,
                        fullName = fullName,
                        language = createLanguage,
                        errorText = createPhotoError,
                        onAvatarEncoded = {
                            createAvatarDataUrl = it
                            createPhotoError = null
                        }
                    )
                    Text("Account Role:", style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UserRole.entries.filter { it != UserRole.SUPER_ADMIN }.forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label) })
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = idNo,
                            onValueChange = { idNo = it },
                            label = { Text("School ID (Owner)") },
                            placeholder = { Text("DH-S000001 / DH-T001") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("create_member_id_input")
                        )
                        if (isSingleOwner) {
                            OutlinedButton(
                                onClick = { viewModel.generateSuggestedSchoolIdForOwner(role) { idNo = it } },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("create_member_generate_id_btn"),
                                border = BorderStroke(1.dp, EmeraldDeep)
                            ) {
                                Text("Gen ID", color = EmeraldDeep)
                            }
                        }
                    }
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name (Required)") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true)
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Google Email (Optional)") },
                        placeholder = { Text("member@gmail.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("create_member_email_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = gender == "Male", onClick = { gender = "Male" }, label = { Text("Male") })
                        FilterChip(selected = gender == "Female", onClick = { gender = "Female" }, label = { Text("Female") })
                    }
                    OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("Date of Birth (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = classOrDept, onValueChange = { classOrDept = it }, label = { Text("Class (Aji) or Department") }, singleLine = true)
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Home Address") }, singleLine = true)
                    OutlinedTextField(value = linkedCodes, onValueChange = { linkedCodes = it }, label = { Text("Linked Student IDs (optional)") }, singleLine = true)
                    if (isSingleOwner) {
                        OutlinedButton(
                            onClick = {
                                val generated = buildOwnerRandomPassword()
                                password = generated
                                confirm1 = generated
                                confirm2 = generated
                                confirm3 = generated
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("create_member_generate_pass_btn"),
                            border = BorderStroke(1.dp, EmeraldDeep)
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generate Password (Optional)", color = EmeraldDeep)
                        }
                    }
                    ConfirmPassword3xBlock(
                        password = password,
                        onPasswordChange = { password = it },
                        confirm1 = confirm1,
                        onConfirm1Change = { confirm1 = it },
                        confirm2 = confirm2,
                        onConfirm2Change = { confirm2 = it },
                        confirm3 = confirm3,
                        onConfirm3Change = { confirm3 = it },
                        minLength = 6,
                        testTagPrefix = "create_member_pass"
                    )

                    if (isSingleOwner) {
                        val strings = LocalAppStrings.current
                        HorizontalDivider(color = BorderWarm)
                        Text(strings.ownerPresetsTitle, style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AssistChip(
                                onClick = { selectedPerms = UserRole.DIRECTOR.defaultRecommendedPermissions() },
                                label = { Text("Director") }
                            )
                            AssistChip(
                                onClick = { selectedPerms = UserRole.ADMIN.defaultRecommendedPermissions() },
                                label = { Text("Administrator") }
                            )
                            AssistChip(
                                onClick = { selectedPerms = UserRole.MANAGER.defaultRecommendedPermissions() },
                                label = { Text("Manager") }
                            )
                            AssistChip(
                                onClick = { selectedPerms = UserRole.TEACHER.defaultRecommendedPermissions() },
                                label = { Text(strings.presetTeacherBtn) }
                            )
                            AssistChip(
                                onClick = { selectedPerms = emptySet() },
                                label = { Text(strings.presetViewPostOnlyBtn) }
                            )
                        }
                        Text(
                            "Leave unchecked for standard member access (View & Post only; settings locked to Owner).",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                        DelegatedPermission.entries.forEach { perm ->
                            val checked = perm in selectedPerms
                            PermissionToggleRow(perm.label, checked) { on ->
                                selectedPerms = if (on) selectedPerms + perm else selectedPerms - perm
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!com.example.data.repository.UserAvatarCodec.isValidAvatarValue(createAvatarDataUrl)) {
                            createPhotoError = com.example.data.repository.MANDATORY_PHOTO_ERROR_MESSAGE
                            return@Button
                        }
                        viewModel.registerUserByOwner(
                            fullName = fullName,
                            role = role,
                            requestedSchoolIdNo = idNo,
                            phone = phone,
                            email = email,
                            gender = gender,
                            dateOfBirth = dob,
                            homeAddress = address,
                            classOrDepartment = classOrDept,
                            linkedStudentCodesCsv = linkedCodes,
                            password = password,
                            branchId = branches.firstOrNull()?.id ?: 1L,
                            delegatedPermissions = selectedPerms
                        ) { saved ->
                            viewModel.saveAvatarForNewlyRegisteredUser(
                                schoolIdNo = saved.schoolIdNo,
                                email = saved.email,
                                avatarDataUrl = createAvatarDataUrl
                            )
                            showCreateDialog = false
                        }
                    },
                    enabled = createPasswordsMatch && fullName.isNotBlank() &&
                        com.example.data.repository.UserAvatarCodec.isValidAvatarValue(createAvatarDataUrl),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                    modifier = Modifier.testTag("create_member_submit_btn")
                ) { Text("Register & Issue ID") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } }
        )
    }

    // Owner Granular Delegation & Profile Editor Dialog
    editingUser?.let { target ->
        val targetIsSingleOwner = target.isSingleOwnerAccount()
        var editFullName by remember(target.id) { mutableStateOf(target.fullName) }
        var editSchoolId by remember(target.id) { mutableStateOf(target.schoolIdNo) }
        var editPhone by remember(target.id) { mutableStateOf(target.phone) }
        var editClassDept by remember(target.id) { mutableStateOf(target.classOrDepartment) }
        var editAddress by remember(target.id) { mutableStateOf(target.homeAddress) }
        var selectedRole by remember(target.id) {
            mutableStateOf(enumValues<UserRole>().firstOrNull { it.name == target.role } ?: UserRole.STUDENT)
        }
        var linkedCodes by remember(target.id) { mutableStateOf(target.linkedStudentCodesCsv) }
        var isActive by remember(target.id) { mutableStateOf(target.isActive) }
        var ownerApproved by remember(target.id) { mutableStateOf(target.isOwnerApproved) }
        var delegatedPerms by remember(target.id) { mutableStateOf(target.delegatedPermissions()) }
        val editAvatarsMap by viewModel.userAvatarsMap.collectAsStateWithLifecycle()
        val existingTargetAvatar = remember(editAvatarsMap, target.schoolIdNo, target.email, target.connectedGoogleEmail) {
            com.example.data.repository.UserAvatarCodec.lookupAvatar(
                avatarsMap = editAvatarsMap,
                schoolIdNo = target.schoolIdNo,
                email = target.email,
                connectedGoogleEmail = target.connectedGoogleEmail
            )
        }
        var editAvatarDataUrl by remember(target.id, existingTargetAvatar) { mutableStateOf(existingTargetAvatar) }
        var editPhotoError by remember(target.id) { mutableStateOf<String?>(null) }
        val editLanguage = LocalAppLanguage.current

        AlertDialog(
            onDismissRequest = { editingUser = null },
            title = { Text("Owner Control: ${target.fullName}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.ui.components.InlineMandatoryPhotoPicker(
                        avatarDataUrl = editAvatarDataUrl,
                        fullName = editFullName,
                        language = editLanguage,
                        errorText = editPhotoError,
                        onAvatarEncoded = {
                            editAvatarDataUrl = it
                            editPhotoError = null
                        }
                    )
                    OutlinedTextField(value = editFullName, onValueChange = { editFullName = it }, label = { Text("Full Name") }, singleLine = true)
                    if (!targetIsSingleOwner) {
                        OutlinedTextField(value = editSchoolId, onValueChange = { editSchoolId = it }, label = { Text("School ID No") }, singleLine = true)
                    }
                    OutlinedTextField(value = editPhone, onValueChange = { editPhone = it }, label = { Text("Phone Number") }, singleLine = true)
                    OutlinedTextField(value = editClassDept, onValueChange = { editClassDept = it }, label = { Text("Class / Department") }, singleLine = true)
                    OutlinedTextField(value = editAddress, onValueChange = { editAddress = it }, label = { Text("Home Address") }, singleLine = true)
                    OutlinedTextField(value = linkedCodes, onValueChange = { linkedCodes = it }, label = { Text("Linked Student IDs") }, singleLine = true)

                    if (targetIsSingleOwner) {
                        StatusPill("Role: Sole Owner (All Permissions Always Active)", GoldLight, GoldDark)
                    } else {
                        Text("Role:", style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            UserRole.entries.filter { it != UserRole.SUPER_ADMIN }.forEach { r ->
                                FilterChip(selected = selectedRole == r, onClick = { selectedRole = r }, label = { Text(r.label) })
                            }
                        }
                        if (isSingleOwner) {
                            val strings = LocalAppStrings.current
                            PermissionToggleRow("Owner Approved (Amincewa)", ownerApproved) { ownerApproved = it }
                            PermissionToggleRow("Account Active", isActive) { isActive = it }
                            HorizontalDivider(color = BorderWarm)
                            Text(strings.ownerPresetsTitle, style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                AssistChip(
                                    onClick = { delegatedPerms = UserRole.DIRECTOR.defaultRecommendedPermissions() },
                                    label = { Text("Director") }
                                )
                                AssistChip(
                                    onClick = { delegatedPerms = UserRole.ADMIN.defaultRecommendedPermissions() },
                                    label = { Text("Administrator") }
                                )
                                AssistChip(
                                    onClick = { delegatedPerms = UserRole.MANAGER.defaultRecommendedPermissions() },
                                    label = { Text("Manager") }
                                )
                                AssistChip(
                                    onClick = { delegatedPerms = UserRole.TEACHER.defaultRecommendedPermissions() },
                                    label = { Text(strings.presetTeacherBtn) }
                                )
                                AssistChip(
                                    onClick = { delegatedPerms = emptySet() },
                                    label = { Text(strings.presetViewPostOnlyBtn) }
                                )
                            }
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Delegate Any Work:", style = MaterialTheme.typography.titleSmall, color = EmeraldDeep)
                                Row {
                                    TextButton(onClick = { delegatedPerms = DelegatedPermission.entries.toSet() }) {
                                        Text("Grant All", color = EmeraldDeep)
                                    }
                                    TextButton(onClick = { delegatedPerms = emptySet() }) {
                                        Text("Revoke All", color = DangerRed)
                                    }
                                }
                            }
                            DelegatedPermission.entries.forEach { perm ->
                                val isGranted = perm in delegatedPerms
                                PermissionToggleRow(
                                    label = "${perm.label}\n(${perm.hausaLabel})",
                                    checked = isGranted
                                ) { on ->
                                    delegatedPerms = if (on) delegatedPerms + perm else delegatedPerms - perm
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!com.example.data.repository.UserAvatarCodec.isValidAvatarValue(editAvatarDataUrl)) {
                            editPhotoError = com.example.data.repository.MANDATORY_PHOTO_ERROR_MESSAGE
                            return@Button
                        }
                        val updatedUser = target.copy(
                            fullName = editFullName.trim().ifBlank { target.fullName },
                            schoolIdNo = if (targetIsSingleOwner) SchoolRepository.OWNER_ID else editSchoolId.trim().uppercase(),
                            phone = editPhone.trim(),
                            classOrDepartment = editClassDept.trim(),
                            homeAddress = editAddress.trim(),
                            role = if (targetIsSingleOwner) UserRole.SUPER_ADMIN.name else selectedRole.name,
                            linkedStudentCodesCsv = linkedCodes.trim().uppercase(),
                            delegatedPermissionsCsv = if (targetIsSingleOwner) {
                                DelegatedPermission.toCsv(DelegatedPermission.entries)
                            } else {
                                DelegatedPermission.toCsv(delegatedPerms)
                            },
                            isActive = if (targetIsSingleOwner) true else isActive,
                            isOwnerApproved = if (targetIsSingleOwner) true else ownerApproved
                        )
                        viewModel.updateUserPermissions(updatedUser)
                        viewModel.saveMandatoryUserAvatar(editAvatarDataUrl, updatedUser)
                        editingUser = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                    modifier = Modifier.testTag("edit_member_save_btn")
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingUser = null }) { Text("Cancel") } }
        )
    }

    passwordResetUser?.let { target ->
        var newPass by remember(target.id) { mutableStateOf("") }
        var confirm1 by remember(target.id) { mutableStateOf("") }
        var confirm2 by remember(target.id) { mutableStateOf("") }
        var confirm3 by remember(target.id) { mutableStateOf("") }
        val resetMatch = newPass.length >= 6 && confirm1 == newPass && confirm2 == newPass && confirm3 == newPass
        AlertDialog(
            onDismissRequest = { passwordResetUser = null },
            title = { Text("Set Password: ${target.fullName}") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("School ID: ${target.schoolIdNo}", style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                    ConfirmPassword3xBlock(
                        password = newPass,
                        onPasswordChange = { newPass = it },
                        confirm1 = confirm1,
                        onConfirm1Change = { confirm1 = it },
                        confirm2 = confirm2,
                        onConfirm2Change = { confirm2 = it },
                        confirm3 = confirm3,
                        onConfirm3Change = { confirm3 = it },
                        minLength = 6,
                        testTagPrefix = "reset_pass"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetUserPasswordByOwner(target, newPass) {
                            passwordResetUser = null
                        }
                    },
                    enabled = resetMatch,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Update Password") }
            },
            dismissButton = { TextButton(onClick = { passwordResetUser = null }) { Text("Cancel") } }
        )
    }

    removingUser?.let { target ->
        AlertDialog(
            onDismissRequest = { removingUser = null },
            title = { Text("Remove User Account?", color = DangerRed) },
            text = {
                Text("Are you sure the Owner wants to permanently remove ${target.fullName} (ID: ${target.schoolIdNo.ifBlank { target.email }}) from DARUL HIKAM01?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.removeUserByOwner(target)
                        removingUser = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) { Text("Remove User") }
            },
            dismissButton = {
                TextButton(onClick = { removingUser = null }) { Text("Cancel") }
            }
        )
    }

    approvingPendingUser?.let { target ->
        var issuedId by remember(target.id) {
            mutableStateOf(
                if (target.schoolIdNo.startsWith("PENDING-", ignoreCase = true)) "" else target.schoolIdNo
            )
        }
        var issuedPass by remember(target.id) { mutableStateOf("") }
        var confirm1 by remember(target.id) { mutableStateOf("") }
        var confirm2 by remember(target.id) { mutableStateOf("") }
        var confirm3 by remember(target.id) { mutableStateOf("") }
        val targetRoleEnum = remember(target.role) {
            UserRole.entries.firstOrNull { it.name == target.role } ?: UserRole.STUDENT
        }
        val issueMatch = issuedPass.length >= 6 && confirm1 == issuedPass && confirm2 == issuedPass && confirm3 == issuedPass
        AlertDialog(
            onDismissRequest = { approvingPendingUser = null },
            title = { Text("Approve & Issue Credentials: ${target.fullName}", color = EmeraldDeep) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Only the School Owner may issue the permanent School ID and login password (never auto-generated) for teacher-registered members.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = issuedId,
                            onValueChange = { issuedId = it },
                            label = { Text("Assign School ID") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("approve_pending_id_input")
                        )
                        OutlinedButton(
                            onClick = { viewModel.generateSuggestedSchoolIdForOwner(targetRoleEnum) { issuedId = it } },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("approve_pending_generate_id_btn"),
                            border = BorderStroke(1.dp, EmeraldDeep)
                        ) {
                            Text("Gen ID", color = EmeraldDeep)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val generated = buildOwnerRandomPassword()
                            issuedPass = generated
                            confirm1 = generated
                            confirm2 = generated
                            confirm3 = generated
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("approve_pending_generate_pass_btn"),
                        border = BorderStroke(1.dp, EmeraldDeep)
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Generate Password (Optional)", color = EmeraldDeep)
                    }
                    ConfirmPassword3xBlock(
                        password = issuedPass,
                        onPasswordChange = { issuedPass = it },
                        confirm1 = confirm1,
                        onConfirm1Change = { confirm1 = it },
                        confirm2 = confirm2,
                        onConfirm2Change = { confirm2 = it },
                        confirm3 = confirm3,
                        onConfirm3Change = { confirm3 = it },
                        minLength = 6,
                        testTagPrefix = "approve_pending_pass"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.approvePendingMemberWithCredentials(
                            target = target,
                            assignedId = issuedId.trim(),
                            assignedPassword = issuedPass
                        ) {
                            approvingPendingUser = null
                        }
                    },
                    enabled = issueMatch,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                    modifier = Modifier.testTag("approve_pending_submit_btn")
                ) { Text("Approve & Enable Login") }
            },
            dismissButton = {
                TextButton(onClick = { approvingPendingUser = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PermissionToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun buildOwnerRandomPassword(length: Int = 10): String {
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789@#!"
    val rng = java.security.SecureRandom()
    return buildString(length) {
        append("DH")
        repeat((length - 2).coerceAtLeast(6)) {
            append(chars[rng.nextInt(chars.length)])
        }
    }
}
