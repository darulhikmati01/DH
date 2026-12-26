package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.*
import com.example.ui.SchoolViewModel
import com.example.ui.components.*
import com.example.ui.navigation.AppRoutes
import com.example.ui.theme.*

@Composable
fun ClassroomsHubScreen(
    viewModel: SchoolViewModel,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val lessons by viewModel.classLessons.collectAsStateWithLifecycle()
    val submissions by viewModel.studySubmissions.collectAsStateWithLifecycle()
    val follows by viewModel.follows.collectAsStateWithLifecycle()

    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }
    val isTeacherOrAdmin = role?.canReviewStudy() == true

    val linkedCodes = remember(activeUser?.linkedStudentCodesCsv) {
        activeUser?.linkedStudentCodesCsv.orEmpty()
            .split(",")
            .map { it.trim().uppercase() }
            .filter { it.isNotBlank() }
    }
    val myStudent = remember(students, linkedCodes) {
        students.firstOrNull { it.studentCode.uppercase() in linkedCodes }
    }

    var selectedClassId by remember(classes, myStudent) {
        mutableStateOf(myStudent?.classId?.takeIf { id -> classes.any { it.id == id } } ?: classes.firstOrNull()?.id ?: 0L)
    }
    val currentClass = classes.firstOrNull { it.id == selectedClassId } ?: classes.firstOrNull()
    var classroomTab by remember(isTeacherOrAdmin) { mutableStateOf(if (isTeacherOrAdmin) 2 else 1) }

    var showAddLesson by remember { mutableStateOf(false) }
    var showSubmitStudy by remember { mutableStateOf(false) }
    var reviewingSubmission by remember { mutableStateOf<StudySubmissionEntity?>(null) }

    val followedClassKeys = remember(follows) { follows.map { it.targetId }.toSet() }

    Scaffold(
        topBar = {
            DarulTopBar(
                title = "Classrooms (Aji-Aji)",
                subtitle = "Structured Classes, Study & Teacher Review",
                onBack = onBack,
                actions = {
                    IconButton(
                        onClick = { onNavigate(AppRoutes.LIVE_CLASS) },
                        modifier = Modifier.testTag("classrooms_open_live_class")
                    ) {
                        Icon(Icons.Default.VideoCall, contentDescription = "Live Class & Chat")
                    }
                    IconButton(
                        onClick = { onNavigate(AppRoutes.COMMUNITY) },
                        modifier = Modifier.testTag("classrooms_open_community")
                    ) {
                        Icon(Icons.Default.DynamicFeed, contentDescription = "Campus Community")
                    }
                }
            )
        },
        floatingActionButton = {
            if (currentClass != null) {
                if (classroomTab == 0 && isTeacherOrAdmin) {
                    FloatingActionButton(
                        onClick = { showAddLesson = true },
                        containerColor = EmeraldDeep,
                        contentColor = PureWhite,
                        modifier = Modifier.testTag("add_class_lesson_fab")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Class Lesson")
                    }
                } else if (classroomTab == 1 && myStudent != null) {
                    ExtendedFloatingActionButton(
                        onClick = { showSubmitStudy = true },
                        containerColor = EmeraldDeep,
                        contentColor = PureWhite,
                        modifier = Modifier.testTag("submit_study_fab"),
                        icon = { Icon(Icons.Default.Mic, contentDescription = "Submit Study") },
                        text = { Text("Submit Study") }
                    )
                }
            }
        },
        containerColor = CreamBackground
    ) { padding ->
        if (classes.isEmpty() || currentClass == null) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(
                    icon = Icons.Default.Class,
                    title = "Preparing Classrooms",
                    message = "Official Hikmah classrooms are initializing. Please check back in a moment."
                )
            }
            return@Scaffold
        }

        val classKey = "CLASS_${currentClass.id}"
        val isFollowingClass = classKey in followedClassKeys
        val classStudentsCount = students.count { it.classId == currentClass.id || it.className == currentClass.name }
        val classLessons = lessons.filter { it.classId == currentClass.id || it.className == currentClass.name }
        val classSubmissions = submissions.filter { it.classId == currentClass.id || it.className == currentClass.name }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(classes, key = { it.id }) { clazz ->
                    FilterChip(
                        selected = clazz.id == currentClass.id,
                        onClick = { selectedClassId = clazz.id },
                        label = { Text(clazz.name, maxLines = 1) },
                        modifier = Modifier.testTag("class_chip_${clazz.id}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    IslamicHeroHeader(
                        title = currentClass.name,
                        subtitle = "${currentClass.levelName} • ${currentClass.teacherName}\nEnrolled: $classStudentsCount / ${currentClass.capacity} Students",
                        badgeText = "WORLD-CLASS LMS"
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.toggleFollow(classKey, currentClass.name, currentClass.levelName, "CLASS")
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                                border = BorderStroke(1.dp, GoldAccent),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite)
                            ) {
                                Text(if (isFollowingClass) "Following Class ✓" else "Follow Class")
                            }
                            if (myStudent == null && !isTeacherOrAdmin) {
                                Button(
                                    onClick = { onNavigate(AppRoutes.STUDENT_REGISTRATION) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("classroom_self_register_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = InkPrimary)
                                ) {
                                    Text("Register in Class")
                                }
                            }
                        }
                    }
                }

                item {
                    val tabs = listOf("Lessons", "My Study (Karatuna)", "Teacher Review")
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        tabs.forEachIndexed { idx, label ->
                            SegmentedButton(
                                selected = classroomTab == idx,
                                onClick = { classroomTab = idx },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }

                when (classroomTab) {
                    0 -> {
                        if (classLessons.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    icon = Icons.Default.MenuBook,
                                    title = "No Lessons Posted Yet",
                                    message = "Class teachers can add weekly Qur'an recitation and Tajweed lessons for ${currentClass.name}."
                                )
                            }
                        } else {
                            items(classLessons, key = { it.id }) { lesson ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                                    border = BorderStroke(1.dp, BorderWarm)
                                ) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            StatusPill(lesson.weekLabel, EmeraldSoft, EmeraldDeep)
                                            if (lesson.dueDateLabel.isNotBlank()) {
                                                Text(lesson.dueDateLabel, style = MaterialTheme.typography.labelSmall, color = GoldDark)
                                            }
                                        }
                                        Text(lesson.title, style = MaterialTheme.typography.titleMedium)
                                        Text(lesson.topicSummary, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                                        Text("Instructor: ${lesson.teacherName}", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (myStudent == null && !isTeacherOrAdmin) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                                    border = BorderStroke(1.5.dp, GoldAccent)
                                ) {
                                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("Self-Register as a Student", style = MaterialTheme.typography.titleLarge, color = EmeraldDeep)
                                        Text(
                                            "Downloaders can register themselves immediately into ${currentClass.name} to submit Qur'an recitation & study for teacher review — with strict read-only protection preventing edits to app settings.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkMuted
                                        )
                                        Button(
                                            onClick = { onNavigate(AppRoutes.STUDENT_REGISTRATION) },
                                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("study_tab_register_btn"),
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                                        ) {
                                            Icon(Icons.Default.PersonAdd, contentDescription = null)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Complete Student Registration")
                                        }
                                    }
                                }
                            }
                        } else {
                            val mySubmissions = if (myStudent != null) {
                                classSubmissions.filter { it.studentId == myStudent.id || it.studentCode == myStudent.studentCode }
                            } else {
                                classSubmissions
                            }
                            if (mySubmissions.isEmpty()) {
                                item {
                                    EmptyStatePanel(
                                        icon = Icons.Default.Mic,
                                        title = "No Study Submissions Yet",
                                        message = "Submit your daily Qur'an reading, Hifz, or assignment so your teacher can review and guide your Tajweed improvement.",
                                        actionLabel = if (myStudent != null) "Submit Study Now" else null,
                                        onAction = if (myStudent != null) ({ showSubmitStudy = true }) else null
                                    )
                                }
                            } else {
                                items(mySubmissions, key = { it.id }) { sub ->
                                    StudySubmissionCard(
                                        submission = sub,
                                        canTeacherReview = false,
                                        onReviewClick = {}
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        if (!isTeacherOrAdmin) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = GoldLight),
                                    border = BorderStroke(1.dp, GoldAccent)
                                ) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = EmeraldDeep)
                                            Text("Teacher Review & App Protection", style = MaterialTheme.typography.titleMedium, color = EmeraldDeep)
                                        }
                                        Text(
                                            "Only verified teachers and school administrators can grade, annotate Tajweed improvements, or modify class configuration. View your reviewed grades inside 'My Study (Karatuna)'.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkPrimary
                                        )
                                    }
                                }
                            }
                        } else if (classSubmissions.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    icon = Icons.Default.Grading,
                                    title = "No Student Work Awaiting Review",
                                    message = "Submissions uploaded by students in ${currentClass.name} will appear here for you to review, score, and improve."
                                )
                            }
                        } else {
                            items(classSubmissions, key = { it.id }) { sub ->
                                StudySubmissionCard(
                                    submission = sub,
                                    canTeacherReview = true,
                                    onReviewClick = { reviewingSubmission = sub }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddLesson && currentClass != null) {
        var weekLabel by remember { mutableStateOf("Week ${lessons.count { it.classId == currentClass.id } + 1}") }
        var title by remember { mutableStateOf("") }
        var summary by remember { mutableStateOf("") }
        var due by remember { mutableStateOf("Weekly") }
        AlertDialog(
            onDismissRequest = { showAddLesson = false },
            title = { Text("Add Lesson to ${currentClass.name}") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = weekLabel, onValueChange = { weekLabel = it }, label = { Text("Week / Module") }, singleLine = true)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Lesson Title *") }, singleLine = true)
                    OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Objectives & Recitation Portion *") }, minLines = 3)
                    OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("Review Schedule") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addClassLesson(currentClass, weekLabel, title, summary, due)
                        showAddLesson = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Publish Lesson") }
            },
            dismissButton = { TextButton(onClick = { showAddLesson = false }) { Text("Cancel") } }
        )
    }

    if (showSubmitStudy && myStudent != null && currentClass != null) {
        val context = LocalContext.current
        var category by remember { mutableStateOf(StudyCategory.QURAN_READING) }
        var surahOrTopic by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var mediaUri by remember { mutableStateOf("") }
        var mediaType by remember { mutableStateOf("TEXT") }

        val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                mediaUri = uri.toString()
                val mime = context.contentResolver.getType(uri).orEmpty()
                mediaType = if (mime.startsWith("video")) "VIDEO" else "IMAGE"
            }
        }

        AlertDialog(
            onDismissRequest = { showSubmitStudy = false },
            title = { Text("Submit Study (${myStudent.studentCode})") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Study Category", style = MaterialTheme.typography.labelLarge)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudyCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = surahOrTopic,
                        onValueChange = { surahOrTopic = it },
                        label = { Text("Surah, Verses or Topic *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("study_topic_input")
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Recitation Notes / Questions for Teacher") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.VideoFile, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (mediaUri.isBlank()) "Attach Recitation Clip / Page Photo" else "Attached ($mediaType) ✓")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitStudentStudy(myStudent, currentClass, category, surahOrTopic, notes, mediaUri, mediaType)
                        showSubmitStudy = false
                    },
                    modifier = Modifier.testTag("confirm_submit_study"),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Submit to Teacher") }
            },
            dismissButton = { TextButton(onClick = { showSubmitStudy = false }) { Text("Cancel") } }
        )
    }

    reviewingSubmission?.let { sub ->
        var chosenStatus by remember(sub.id) { mutableStateOf(SubmissionStatus.VERIFIED) }
        var scoreInput by remember(sub.id) { mutableStateOf(if (sub.gradeScore > 0) sub.gradeScore.toString() else "85") }
        var feedbackInput by remember(sub.id) { mutableStateOf(sub.teacherFeedback) }

        AlertDialog(
            onDismissRequest = { reviewingSubmission = null },
            title = { Text("Improve & Grade: ${sub.studentName}") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${sub.studentCode} • ${sub.surahOrTopic}", style = MaterialTheme.typography.titleSmall, color = EmeraldDeep)
                    if (sub.studentNotes.isNotBlank()) {
                        Text("Student Note: ${sub.studentNotes}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    }
                    Text("Assessment Status", style = MaterialTheme.typography.labelLarge)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(SubmissionStatus.NEEDS_IMPROVEMENT, SubmissionStatus.VERIFIED, SubmissionStatus.EXCELLENT).forEach { st ->
                            FilterChip(selected = chosenStatus == st, onClick = { chosenStatus = st }, label = { Text(st.label) })
                        }
                    }
                    OutlinedTextField(
                        value = scoreInput,
                        onValueChange = { scoreInput = it.filter(Char::isDigit).take(3) },
                        label = { Text("Score (0–100)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = feedbackInput,
                        onValueChange = { feedbackInput = it },
                        label = { Text("Tajweed & Study Improvement Feedback *") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("teacher_feedback_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.reviewStudentStudy(
                            submission = sub,
                            status = chosenStatus,
                            gradeScore = scoreInput.toIntOrNull() ?: 80,
                            feedback = feedbackInput
                        )
                        reviewingSubmission = null
                    },
                    modifier = Modifier.testTag("confirm_teacher_review"),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Save Feedback") }
            },
            dismissButton = { TextButton(onClick = { reviewingSubmission = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun StudySubmissionCard(
    submission: StudySubmissionEntity,
    canTeacherReview: Boolean,
    onReviewClick: () -> Unit
) {
    val categoryLabel = enumValues<StudyCategory>().firstOrNull { it.name == submission.studyCategory }?.label ?: submission.studyCategory
    val statusEnum = enumValues<SubmissionStatus>().firstOrNull { it.name == submission.status } ?: SubmissionStatus.SUBMITTED
    var playClip by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, if (statusEnum == SubmissionStatus.VERIFIED || statusEnum == SubmissionStatus.EXCELLENT) EmeraldMedium else BorderWarm)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                StatusPill(categoryLabel, GoldLight, GoldDark)
                StatusPill(
                    text = statusEnum.label,
                    backgroundColor = when (statusEnum) {
                        SubmissionStatus.EXCELLENT, SubmissionStatus.VERIFIED -> EmeraldSoft
                        SubmissionStatus.NEEDS_IMPROVEMENT -> DangerRed.copy(alpha = 0.12f)
                        SubmissionStatus.SUBMITTED -> GoldLight
                    },
                    contentColor = when (statusEnum) {
                        SubmissionStatus.EXCELLENT, SubmissionStatus.VERIFIED -> EmeraldDeep
                        SubmissionStatus.NEEDS_IMPROVEMENT -> DangerRed
                        SubmissionStatus.SUBMITTED -> GoldDark
                    }
                )
            }
            Text("${submission.studentName} (${submission.studentCode})", style = MaterialTheme.typography.labelLarge, color = EmeraldMedium)
            Text(submission.surahOrTopic, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
            if (submission.studentNotes.isNotBlank()) {
                Text(submission.studentNotes, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
            }

            if (submission.mediaUri.isNotBlank()) {
                if (submission.mediaType == "VIDEO") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldDeep),
                        contentAlignment = Alignment.Center
                    ) {
                        if (playClip) {
                            InlineVideoPlayer(uriString = submission.mediaUri, modifier = Modifier.fillMaxSize())
                        } else {
                            OutlinedButton(
                                onClick = { playClip = true },
                                border = BorderStroke(1.dp, GoldAccent),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.PlayCircle, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Play Student Recitation Clip")
                            }
                        }
                    }
                } else {
                    AsyncImage(
                        model = submission.mediaUri,
                        contentDescription = submission.surahOrTopic,
                        modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            if (submission.teacherFeedback.isNotBlank() || submission.gradeScore > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldSoft,
                    border = BorderStroke(1.dp, EmeraldMedium.copy(alpha = 0.4f))
                ) {
                    Column(Modifier.padding(12.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Teacher Feedback (${submission.gradeScore}% • ${submission.reviewedBy})",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Text(submission.teacherFeedback, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                    }
                }
            }

            if (canTeacherReview) {
                Button(
                    onClick = onReviewClick,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) {
                    Icon(Icons.Default.RateReview, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (submission.teacherFeedback.isBlank()) "Review & Improve (Inganta)" else "Update Teacher Feedback")
                }
            }
        }
    }
}
