package com.example.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.di.AppContainer
import com.example.ui.screens.*
import com.example.ui.state.ExamViewModel
import com.example.ui.state.MadrasatiViewModelFactory
import com.example.ui.state.MainAppViewModel
import com.example.ui.state.ParentViewModel
import com.example.ui.theme.MadrasatiTheme

object MadrasatiRoutes {
    const val HOME = "home"
    const val EXAMS = "exams"
    const val PARENT = "parent"
    const val SUBJECT = "subject/{subjectId}"
    const val LESSON = "lesson/{lessonId}"
    const val EXAM_PLAY = "exam_play"
    const val EXAM_RESULT = "exam_result/{attemptId}"
    const val PARENT_CMS = "parent_cms"
    const val PARENT_SETTINGS = "parent_settings"

    fun subject(subjectId: String) = "subject/$subjectId"
    fun lesson(lessonId: String) = "lesson/$lessonId"
    fun examResult(attemptId: String) = "exam_result/$attemptId"
}

private data class TopNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun MadrasatiRootApp(appContainer: AppContainer) {
    val factory = remember(appContainer) {
        MadrasatiViewModelFactory(appContainer.repository, appContainer.networkMonitor)
    }
    val mainViewModel: MainAppViewModel = viewModel(factory = factory)
    val examViewModel: ExamViewModel = viewModel(factory = factory)
    val parentViewModel: ParentViewModel = viewModel(factory = factory)

    val mainState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val examState by examViewModel.sessionState.collectAsStateWithLifecycle()
    val parentState by parentViewModel.uiState.collectAsStateWithLifecycle()

    MadrasatiTheme(darkTheme = mainState.preferences.isDarkTheme) {
        when {
            mainState.isLoading -> {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            mainState.needsOnboarding -> {
                OnboardingScreen(
                    onCompleteSetup = { pName, pEmail, pPin, cName, cGrade, avatar ->
                        mainViewModel.completeOnboarding(pName, pEmail, pPin, cName, cGrade, avatar)
                    }
                )
            }
            else -> {
                val navController = rememberNavController()
                val snackbarHostState = remember { SnackbarHostState() }
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                LaunchedEffect(parentState.syncFeedbackMessage) {
                    val msg = parentState.syncFeedbackMessage
                    if (msg != null) {
                        snackbarHostState.showSnackbar(msg)
                        parentViewModel.clearFeedback()
                    }
                }

                val topItems = remember {
                    listOf(
                        TopNavItem(
                            route = MadrasatiRoutes.HOME,
                            label = "الرئيسية",
                            selectedIcon = Icons.Rounded.Home,
                            unselectedIcon = Icons.Outlined.Home,
                            testTag = "nav_home"
                        ),
                        TopNavItem(
                            route = MadrasatiRoutes.EXAMS,
                            label = "الاختبارات",
                            selectedIcon = Icons.Rounded.Quiz,
                            unselectedIcon = Icons.Outlined.Quiz,
                            testTag = "nav_exams"
                        ),
                        TopNavItem(
                            route = MadrasatiRoutes.PARENT,
                            label = "ولي الأمر",
                            selectedIcon = Icons.Rounded.AdminPanelSettings,
                            unselectedIcon = Icons.Outlined.AdminPanelSettings,
                            testTag = "nav_parent"
                        )
                    )
                }

                val showTopLevelNav = currentDestination?.route in setOf(
                    MadrasatiRoutes.HOME,
                    MadrasatiRoutes.EXAMS,
                    MadrasatiRoutes.PARENT
                )

                val navigateTopLevel: (String) -> Unit = { route ->
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavRail = maxWidth >= 600.dp

                    Scaffold(
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            if (showTopLevelNav && !useNavRail) {
                                NavigationBar(
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    topItems.forEach { item ->
                                        val selected = currentDestination?.hierarchy?.any {
                                            it.route == item.route
                                        } == true
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTopLevel(item.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.label
                                                )
                                            },
                                            label = { Text(item.label) },
                                            modifier = Modifier.testTag(item.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (showTopLevelNav && useNavRail) {
                                NavigationRail {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    topItems.forEach { item ->
                                        val selected = currentDestination?.hierarchy?.any {
                                            it.route == item.route
                                        } == true
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateTopLevel(item.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.label
                                                )
                                            },
                                            label = { Text(item.label) },
                                            modifier = Modifier.testTag(item.testTag)
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                NavHost(
                                    navController = navController,
                                    startDestination = MadrasatiRoutes.HOME,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 840.dp)
                                ) {
                                    composable(MadrasatiRoutes.HOME) {
                                        StudentHomeScreen(
                                            state = mainState,
                                            onSelectChild = mainViewModel::selectActiveChild,
                                            onSelectSemester = mainViewModel::selectSemester,
                                            onOpenSubject = { subject ->
                                                navController.navigate(MadrasatiRoutes.subject(subject.id))
                                            },
                                            onOpenExamResult = { attemptId ->
                                                navController.navigate(MadrasatiRoutes.examResult(attemptId))
                                            },
                                            onOpenExamsHub = { navigateTopLevel(MadrasatiRoutes.EXAMS) }
                                        )
                                    }

                                    composable(MadrasatiRoutes.EXAMS) {
                                        ExamsHubScreen(
                                            subjects = mainState.subjects,
                                            blueprints = mainState.gradeBlueprints,
                                            selectedSemester = mainState.selectedSemester,
                                            recentAttempts = mainState.recentAttempts,
                                            onStartSubjectExam = { subject, difficulty ->
                                                examViewModel.startExamSetup(
                                                    subjectId = subject.id,
                                                    lessonId = null,
                                                    unitId = null,
                                                    gradeNumber = subject.gradeNumber,
                                                    semester = mainState.selectedSemester,
                                                    examTitleAr = "اختبار ${subject.nameAr}",
                                                    difficultyFilter = difficulty,
                                                    isComprehensive = false
                                                )
                                                navController.navigate(MadrasatiRoutes.EXAM_PLAY)
                                            },
                                            onStartComprehensiveExam = { subject, blueprint ->
                                                examViewModel.startExamSetup(
                                                    subjectId = subject.id,
                                                    lessonId = null,
                                                    unitId = null,
                                                    gradeNumber = subject.gradeNumber,
                                                    semester = mainState.selectedSemester,
                                                    examTitleAr = blueprint?.titleAr ?: "الاختبار الشامل: ${subject.nameAr}",
                                                    difficultyFilter = "ALL",
                                                    isComprehensive = true,
                                                    durationMinutes = blueprint?.durationMinutes ?: 20
                                                )
                                                navController.navigate(MadrasatiRoutes.EXAM_PLAY)
                                            },
                                            onOpenResult = { attemptId ->
                                                navController.navigate(MadrasatiRoutes.examResult(attemptId))
                                            }
                                        )
                                    }

                                    composable(
                                        route = MadrasatiRoutes.SUBJECT,
                                        arguments = listOf(navArgument("subjectId") { type = NavType.StringType })
                                    ) { entry ->
                                        val subjectId = entry.arguments?.getString("subjectId") ?: ""
                                        val subject by remember(subjectId) {
                                            mainViewModel.observeSubject(subjectId)
                                        }.collectAsStateWithLifecycle(initialValue = null)
                                        val units by remember(subjectId, mainState.selectedSemester) {
                                            mainViewModel.observeUnits(subjectId, mainState.selectedSemester)
                                        }.collectAsStateWithLifecycle(initialValue = emptyList())
                                        val lessons by remember(subjectId, mainState.selectedSemester) {
                                            mainViewModel.observeLessons(subjectId, mainState.selectedSemester)
                                        }.collectAsStateWithLifecycle(initialValue = emptyList())
                                        val blueprint = mainState.gradeBlueprints.firstOrNull {
                                            it.subjectId == subjectId && it.semester == mainState.selectedSemester
                                        }

                                        SubjectDetailScreen(
                                            subject = subject,
                                            selectedSemester = mainState.selectedSemester,
                                            units = units,
                                            lessons = lessons,
                                            blueprint = blueprint,
                                            lessonProgressMap = mainState.lessonProgressMap,
                                            onSelectSemester = mainViewModel::selectSemester,
                                            onOpenLesson = { lessonId ->
                                                navController.navigate(MadrasatiRoutes.lesson(lessonId))
                                            },
                                            onStartLessonExam = { lesson ->
                                                examViewModel.startExamSetup(
                                                    subjectId = lesson.subjectId,
                                                    lessonId = lesson.id,
                                                    unitId = lesson.unitId,
                                                    gradeNumber = lesson.gradeNumber,
                                                    semester = lesson.semester,
                                                    examTitleAr = "اختبار: ${lesson.titleAr}",
                                                    difficultyFilter = "ALL",
                                                    isComprehensive = false
                                                )
                                                navController.navigate(MadrasatiRoutes.EXAM_PLAY)
                                            },
                                            onStartSubjectExam = { bp ->
                                                val sub = subject ?: return@SubjectDetailScreen
                                                examViewModel.startExamSetup(
                                                    subjectId = sub.id,
                                                    lessonId = null,
                                                    unitId = null,
                                                    gradeNumber = sub.gradeNumber,
                                                    semester = mainState.selectedSemester,
                                                    examTitleAr = bp?.titleAr ?: "الاختبار الشامل: ${sub.nameAr}",
                                                    difficultyFilter = "ALL",
                                                    isComprehensive = true,
                                                    durationMinutes = bp?.durationMinutes ?: 20
                                                )
                                                navController.navigate(MadrasatiRoutes.EXAM_PLAY)
                                            },
                                            onBack = { navController.popBackStack() }
                                        )
                                    }

                                    composable(
                                        route = MadrasatiRoutes.LESSON,
                                        arguments = listOf(navArgument("lessonId") { type = NavType.StringType })
                                    ) { entry ->
                                        val lessonId = entry.arguments?.getString("lessonId") ?: ""
                                        val lesson by remember(lessonId) {
                                            mainViewModel.observeLesson(lessonId)
                                        }.collectAsStateWithLifecycle(initialValue = null)
                                        val activities by remember(lessonId) {
                                            mainViewModel.observeActivitiesForLesson(lessonId)
                                        }.collectAsStateWithLifecycle(initialValue = emptyList())
                                        val questions by remember(lessonId) {
                                            mainViewModel.observeQuestionsForLesson(lessonId)
                                        }.collectAsStateWithLifecycle(initialValue = emptyList())
                                        val isStudied = mainState.lessonProgressMap[lessonId] == true

                                        LessonViewerScreen(
                                            lesson = lesson,
                                            activities = activities,
                                            activityCompletionMap = mainState.activityCompletionMap,
                                            questionCount = questions.size,
                                            isStudied = isStudied,
                                            onToggleStudied = { done ->
                                                mainState.activeChild?.let { child ->
                                                    mainViewModel.markLessonStudied(child.id, lessonId, done)
                                                }
                                            },
                                            onSaveActivityCompletion = { actId, done, note ->
                                                mainState.activeChild?.let { child ->
                                                    mainViewModel.saveActivityCompletion(child.id, actId, lessonId, done, note)
                                                }
                                            },
                                            onToggleOffline = { offline ->
                                                mainViewModel.toggleOfflineLesson(lessonId, offline)
                                            },
                                            onStartExam = { l ->
                                                examViewModel.startExamSetup(
                                                    subjectId = l.subjectId,
                                                    lessonId = l.id,
                                                    unitId = l.unitId,
                                                    gradeNumber = l.gradeNumber,
                                                    semester = l.semester,
                                                    examTitleAr = "اختبار: ${l.titleAr}",
                                                    difficultyFilter = "ALL",
                                                    isComprehensive = false
                                                )
                                                navController.navigate(MadrasatiRoutes.EXAM_PLAY)
                                            },
                                            onBack = { navController.popBackStack() }
                                        )
                                    }

                                    composable(MadrasatiRoutes.EXAM_PLAY) {
                                        ExamPlayScreen(
                                            state = examState,
                                            onChangeDifficulty = { newDiff ->
                                                examViewModel.startExamSetup(
                                                    subjectId = examState.subjectId,
                                                    lessonId = examState.lessonId,
                                                    unitId = examState.unitId,
                                                    gradeNumber = examState.gradeNumber,
                                                    semester = mainState.selectedSemester,
                                                    examTitleAr = examState.examTitleAr,
                                                    difficultyFilter = newDiff,
                                                    isComprehensive = examState.isComprehensive
                                                )
                                            },
                                            onSelectAnswer = examViewModel::selectAnswer,
                                            onPrevious = examViewModel::previousQuestion,
                                            onNext = examViewModel::nextQuestion,
                                            onSubmit = {
                                                val childId = mainState.activeChild?.id ?: return@ExamPlayScreen
                                                examViewModel.submitExam(childId) { attemptId ->
                                                    navController.navigate(MadrasatiRoutes.examResult(attemptId)) {
                                                        popUpTo(MadrasatiRoutes.EXAM_PLAY) { inclusive = true }
                                                    }
                                                }
                                            },
                                            onExit = {
                                                examViewModel.cancelTimer()
                                                navController.popBackStack()
                                            }
                                        )
                                    }

                                    composable(
                                        route = MadrasatiRoutes.EXAM_RESULT,
                                        arguments = listOf(navArgument("attemptId") { type = NavType.StringType })
                                    ) { entry ->
                                        val attemptId = entry.arguments?.getString("attemptId") ?: ""
                                        val attempt by remember(attemptId) {
                                            examViewModel.observeAttempt(attemptId)
                                        }.collectAsStateWithLifecycle(initialValue = null)
                                        val details by remember(attemptId) {
                                            examViewModel.observeAttemptDetails(attemptId)
                                        }.collectAsStateWithLifecycle(initialValue = emptyList())

                                        ExamResultScreen(
                                            attempt = attempt,
                                            details = details,
                                            onBackHome = {
                                                navController.popBackStack(MadrasatiRoutes.HOME, inclusive = false)
                                            }
                                        )
                                    }

                                    composable(MadrasatiRoutes.PARENT) {
                                        if (!parentState.isPinUnlocked) {
                                            ParentPinGateScreen(
                                                errorMessage = parentState.pinError,
                                                onVerifyPin = parentViewModel::verifyPin
                                            )
                                        } else {
                                            ParentDashboardScreen(
                                                state = parentState,
                                                onSelectChild = parentViewModel::selectAnalyticsChild,
                                                onOpenCms = { navController.navigate(MadrasatiRoutes.PARENT_CMS) },
                                                onOpenSettingsAndSync = {
                                                    navController.navigate(MadrasatiRoutes.PARENT_SETTINGS)
                                                },
                                                onLockParent = parentViewModel::lockParentArea,
                                                onTriggerSync = parentViewModel::triggerSync
                                            )
                                        }
                                    }

                                    composable(MadrasatiRoutes.PARENT_CMS) {
                                        if (!parentState.isPinUnlocked) {
                                            ParentPinGateScreen(
                                                errorMessage = parentState.pinError,
                                                onVerifyPin = parentViewModel::verifyPin
                                            )
                                        } else {
                                            CurriculumCmsScreen(
                                                allSubjects = parentState.allSubjects,
                                                observeUnitsForGrade = parentViewModel::observeUnitsForGrade,
                                                observeLessonsForGrade = parentViewModel::observeLessonsForGrade,
                                                observeActivitiesForGrade = parentViewModel::observeActivitiesForGrade,
                                                observeQuestionsForGrade = parentViewModel::observeQuestionsForGrade,
                                                exportedJson = parentState.exportedJsonPreview,
                                                onSaveUnit = parentViewModel::saveUnit,
                                                onDeleteUnit = parentViewModel::deleteUnit,
                                                onSaveLesson = parentViewModel::saveLesson,
                                                onDeleteLesson = parentViewModel::deleteLesson,
                                                onSaveActivity = parentViewModel::saveActivity,
                                                onDeleteActivity = parentViewModel::deleteActivity,
                                                onSaveQuestion = parentViewModel::saveQuestion,
                                                onDeleteQuestion = parentViewModel::deleteQuestion,
                                                onExportJson = parentViewModel::exportCurriculumJson,
                                                onGenerateSampleJson = parentViewModel::generateSampleTemplate,
                                                onDismissExport = parentViewModel::dismissExportedJson,
                                                onImportJson = parentViewModel::importCurriculumJson,
                                                onBack = { navController.popBackStack() }
                                            )
                                        }
                                    }

                                    composable(MadrasatiRoutes.PARENT_SETTINGS) {
                                        if (!parentState.isPinUnlocked) {
                                            ParentPinGateScreen(
                                                errorMessage = parentState.pinError,
                                                onVerifyPin = parentViewModel::verifyPin
                                            )
                                        } else {
                                            ParentSettingsAndSyncScreen(
                                                state = parentState,
                                                onSaveChild = parentViewModel::saveChild,
                                                onDeleteChild = parentViewModel::deleteChild,
                                                onUpdatePin = { newPin ->
                                                    parentViewModel.updateParentPin(newPin) {}
                                                },
                                                onToggleOfflineOnly = parentViewModel::setOfflineOnlyMode,
                                                onToggleRequirePinSwitch = parentViewModel::setRequirePinForChildSwitch,
                                                onToggleDarkTheme = mainViewModel::toggleDarkTheme,
                                                onSaveCloudEndpoint = parentViewModel::saveCloudEndpoint,
                                                onTriggerSync = parentViewModel::triggerSync,
                                                onBack = { navController.popBackStack() }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
