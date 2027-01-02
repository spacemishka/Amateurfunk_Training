package com.spacemishka.app.amateurfunktraining

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spacemishka.app.amateurfunktraining.core.backup.BackupManager
import com.spacemishka.app.amateurfunktraining.core.data.AssetQuestionRepository
import com.spacemishka.app.amateurfunktraining.core.data.AssetReferenceRepository
import com.spacemishka.app.amateurfunktraining.core.data.AssetTopicRepository
import com.spacemishka.app.amateurfunktraining.core.data.ExamRepository
import com.spacemishka.app.amateurfunktraining.core.data.ProgressRepository
import com.spacemishka.app.amateurfunktraining.core.data.ReferenceRepository
import com.spacemishka.app.amateurfunktraining.core.data.SettingsRepository
import com.spacemishka.app.amateurfunktraining.core.reminder.DailyReminderScheduler
import com.spacemishka.app.amateurfunktraining.core.data.SharedPrefSettingsRepository
import com.spacemishka.app.amateurfunktraining.core.data.SharedPreferencesPracticeSessionStore
import com.spacemishka.app.amateurfunktraining.core.data.SqliteExamRepository
import com.spacemishka.app.amateurfunktraining.core.data.SqliteProgressRepository
import com.spacemishka.app.amateurfunktraining.core.data.TopicRepository
import com.spacemishka.app.amateurfunktraining.core.update.ChangelogEntry
import com.spacemishka.app.amateurfunktraining.core.update.GitHubRelease
import com.spacemishka.app.amateurfunktraining.core.update.UpdateCheckManager
import com.spacemishka.app.amateurfunktraining.core.update.WhatsNewManager
import com.spacemishka.app.amateurfunktraining.core.model.ExamResult
import com.spacemishka.app.amateurfunktraining.feature.calculator.CalculatorScreen
import com.spacemishka.app.amateurfunktraining.feature.calculator.CalculatorViewModel
import com.spacemishka.app.amateurfunktraining.feature.exam.ExamResultScreen
import com.spacemishka.app.amateurfunktraining.feature.exam.ExamScreen
import com.spacemishka.app.amateurfunktraining.feature.exam.ExamViewModel
import com.spacemishka.app.amateurfunktraining.feature.home.HomeScreen
import com.spacemishka.app.amateurfunktraining.feature.home.HomeViewModel
import com.spacemishka.app.amateurfunktraining.feature.onboarding.OnboardingDialog
import com.spacemishka.app.amateurfunktraining.feature.phonetic.PhoneticQuizScreen
import com.spacemishka.app.amateurfunktraining.feature.phonetic.PhoneticQuizViewModel
import com.spacemishka.app.amateurfunktraining.feature.prefix.PrefixQuizScreen
import com.spacemishka.app.amateurfunktraining.feature.prefix.PrefixQuizViewModel
import com.spacemishka.app.amateurfunktraining.feature.practice.PracticeMode
import com.spacemishka.app.amateurfunktraining.feature.practice.PracticeScreen
import com.spacemishka.app.amateurfunktraining.feature.practice.PracticeViewModel
import com.spacemishka.app.amateurfunktraining.feature.reference.ReferenceHubScreen
import com.spacemishka.app.amateurfunktraining.feature.reference.ReferenceHubViewModel
import com.spacemishka.app.amateurfunktraining.feature.reference.ReferenceTab
import com.spacemishka.app.amateurfunktraining.feature.search.QuestionSearchScreen
import com.spacemishka.app.amateurfunktraining.feature.search.QuestionSearchViewModel
import com.spacemishka.app.amateurfunktraining.feature.settings.SettingsScreen
import com.spacemishka.app.amateurfunktraining.feature.settings.SettingsViewModel
import com.spacemishka.app.amateurfunktraining.feature.topic.TopicDetailScreen
import com.spacemishka.app.amateurfunktraining.feature.topic.TopicLexiconScreen
import com.spacemishka.app.amateurfunktraining.feature.update.UpdateAvailableDialog
import com.spacemishka.app.amateurfunktraining.feature.update.WhatsNewDialog
import com.spacemishka.app.amateurfunktraining.feature.morse.MorseContainerScreen
import com.spacemishka.app.amateurfunktraining.feature.topic.TopicLexiconViewModel
import com.spacemishka.app.amateurfunktraining.ui.theme.AmateurfunkTrainingTheme

sealed interface Screen {
    data object Home : Screen
    data class Practice(val mode: PracticeMode) : Screen
    data object Exam : Screen
    data class Result(val examResult: ExamResult) : Screen
    data class QuestionSearch(val initialQuery: String = "") : Screen
    data object TopicLexicon : Screen
    data class TopicDetail(val topicId: String) : Screen
    data class ReferenceHub(val initialTab: ReferenceTab = ReferenceTab.FORMULAS) : Screen
    data object PhoneticQuiz : Screen
    data object PrefixQuiz : Screen
    data object Calculator : Screen
    data object Settings : Screen
    data object Morse : Screen
}

class MainActivity : ComponentActivity() {

    private val questionRepository by lazy {
        AssetQuestionRepository(applicationContext)
    }

    private val progressRepository by lazy {
        SqliteProgressRepository(applicationContext)
    }

    private val examRepository by lazy {
        SqliteExamRepository(applicationContext)
    }

    private val topicRepository by lazy {
        AssetTopicRepository(applicationContext)
    }

    private val referenceRepository by lazy {
        AssetReferenceRepository(applicationContext)
    }

    private val settingsRepository by lazy {
        SharedPrefSettingsRepository(applicationContext)
    }

    private val backupManager by lazy {
        BackupManager(
            progressRepository = progressRepository,
            examRepository = examRepository,
            topicRepository = topicRepository,
            settingsRepository = settingsRepository
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Taegliche Lern-Erinnerung: Zustand aus den Einstellungen in WorkManager spiegeln.
        DailyReminderScheduler.sync(applicationContext, settingsRepository.settingsFlow.value.dailyReminderEnabled)

        setContent {
            val settings by settingsRepository.settingsFlow.collectAsState()

            AmateurfunkTrainingTheme(
                themeMode = settings.themeMode,
                fontScale = settings.fontScale.scale
            ) {
                AmateurfunkApp(
                    questionRepository = questionRepository,
                    progressRepository = progressRepository,
                    examRepository = examRepository,
                    topicRepository = topicRepository,
                    referenceRepository = referenceRepository,
                    settingsRepository = settingsRepository,
                    backupManager = backupManager
                )
            }
        }
    }
}

@Composable
fun AmateurfunkApp(
    questionRepository: AssetQuestionRepository,
    progressRepository: ProgressRepository,
    examRepository: ExamRepository,
    topicRepository: TopicRepository,
    referenceRepository: ReferenceRepository,
    settingsRepository: SettingsRepository,
    backupManager: BackupManager
) {
    val settings by settingsRepository.settingsFlow.collectAsState()
    var showOnboardingDialog by remember { mutableStateOf(!settings.isOnboardingCompleted) }
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Home) }

    val appContext = LocalContext.current.applicationContext

    val homeViewModel = viewModel {
        HomeViewModel(
            questionRepository = questionRepository,
            progressRepository = progressRepository,
            examRepository = examRepository,
            topicRepository = topicRepository
        )
    }

    val practiceViewModel = viewModel {
        PracticeViewModel(
            questionRepository = questionRepository,
            progressRepository = progressRepository,
            topicRepository = topicRepository,
            sessionStore = SharedPreferencesPracticeSessionStore(appContext)
        )
    }

    val examViewModel = viewModel {
        ExamViewModel(
            questionRepository = questionRepository,
            examRepository = examRepository
        )
    }

    val topicLexiconViewModel = viewModel {
        TopicLexiconViewModel(
            topicRepository = topicRepository,
            questionRepository = questionRepository
        )
    }

    val referenceHubViewModel = viewModel {
        ReferenceHubViewModel(
            referenceRepository = referenceRepository
        )
    }

    val phoneticQuizViewModel = viewModel {
        PhoneticQuizViewModel()
    }

    val prefixQuizViewModel = viewModel {
        PrefixQuizViewModel(
            referenceRepository = referenceRepository
        )
    }

    val calculatorViewModel = viewModel {
        CalculatorViewModel()
    }

    val updateCheckManager = remember(appContext) { UpdateCheckManager(appContext) }
    var availableUpdate by remember { mutableStateOf<GitHubRelease?>(null) }
    LaunchedEffect(Unit) {
        availableUpdate = updateCheckManager.checkForUpdate()
    }

    // "Was ist neu" nach einer Aktualisierung: Changelog-Eintraege, die neuer
    // als die zuletzt gesehene Version sind, dem Nutzer zeigen.
    val whatsNewManager = remember(appContext) { WhatsNewManager(appContext) }
    var showWhatsNewDialog by remember { mutableStateOf(false) }
    var whatsNewReleases by remember { mutableStateOf<List<ChangelogEntry>>(emptyList()) }
    LaunchedEffect(settings.isOnboardingCompleted) {
        // Bei der Erst-Installation hat das Onboarding Vorrang. Sobald es
        // abgeschlossen ist (also ein Update statt Neuzinstallation), werden
        // die neuen Funktionen gezeigt.
        if (settings.isOnboardingCompleted && !showWhatsNewDialog) {
            val unseen = whatsNewManager.getUnseenReleases()
            if (unseen.isNotEmpty()) {
                whatsNewReleases = unseen
                showWhatsNewDialog = true
            }
        }
    }
    val settingsViewModel = viewModel {
        SettingsViewModel(
            settingsRepository = settingsRepository,
            backupManager = backupManager,
            onDailyReminderChanged = { enabled ->
                DailyReminderScheduler.sync(appContext, enabled)
            },
            onTestDailyReminder = {
                DailyReminderScheduler.runNow(appContext)
            }
        )
    }

    val questionSearchViewModel = viewModel {
        QuestionSearchViewModel(
            questionRepository = questionRepository,
            progressRepository = progressRepository
        )
    }

    when (val screen = currentScreen) {
        is Screen.Home -> {
            HomeScreen(
                viewModel = homeViewModel,
                onSelectPracticeMode = { mode ->
                    practiceViewModel.startPractice(mode)
                    currentScreen = Screen.Practice(mode)
                },
                onStartExam = { config ->
                    examViewModel.startExam(config)
                    currentScreen = Screen.Exam
                },
                onOpenLexicon = {
                    topicLexiconViewModel.loadData()
                    currentScreen = Screen.TopicLexicon
                },
                onOpenReferenceHub = {
                    referenceHubViewModel.setTab(ReferenceTab.FORMULAS)
                    currentScreen = Screen.ReferenceHub(ReferenceTab.FORMULAS)
                },
                onOpenPhoneticQuiz = {
                    phoneticQuizViewModel.startQuiz()
                    currentScreen = Screen.PhoneticQuiz
                },
                onOpenPrefixQuiz = {
                    prefixQuizViewModel.startQuiz()
                    currentScreen = Screen.PrefixQuiz
                },
                onOpenCalculator = {
                    currentScreen = Screen.Calculator
                },
                onOpenSettings = {
                    currentScreen = Screen.Settings
                },
                onOpenMorse = {
                    currentScreen = Screen.Morse
                },
                onOpenOnboarding = {
                    showOnboardingDialog = true
                },
                onOpenSearch = {
                    questionSearchViewModel.setOnlyCalculationProblems(false)
                    currentScreen = Screen.QuestionSearch()
                },
                onOpenCalculationLearn = {
                    questionSearchViewModel.setOnlyCalculationProblems(true)
                    currentScreen = Screen.QuestionSearch()
                }
            )
        }

        is Screen.Practice -> {
            BackHandler {
                currentScreen = Screen.Home
                homeViewModel.loadData()
            }

            PracticeScreen(
                viewModel = practiceViewModel,
                onNavigateBack = {
                    currentScreen = Screen.Home
                    homeViewModel.loadData()
                }
            )
        }

        is Screen.Exam -> {
            BackHandler {
                currentScreen = Screen.Home
                homeViewModel.loadData()
            }

            ExamScreen(
                viewModel = examViewModel,
                onExamFinished = { result ->
                    currentScreen = Screen.Result(result)
                },
                onNavigateBack = {
                    currentScreen = Screen.Home
                    homeViewModel.loadData()
                }
            )
        }

        is Screen.Result -> {
            BackHandler {
                currentScreen = Screen.Home
                homeViewModel.loadData()
            }

            ExamResultScreen(
                result = screen.examResult,
                onStartFehlertraining = { mistakeIds ->
                    val mode = PracticeMode.ExamMistakes(mistakeIds)
                    practiceViewModel.startPractice(mode)
                    currentScreen = Screen.Practice(mode)
                },
                onNavigateToHome = {
                    currentScreen = Screen.Home
                    homeViewModel.loadData()
                }
            )
        }

        is Screen.TopicLexicon -> {
            BackHandler {
                currentScreen = Screen.Home
                homeViewModel.loadData()
            }

            TopicLexiconScreen(
                viewModel = topicLexiconViewModel,
                onSelectTopic = { topicId ->
                    currentScreen = Screen.TopicDetail(topicId)
                },
                onNavigateBack = {
                    currentScreen = Screen.Home
                    homeViewModel.loadData()
                }
            )
        }

        is Screen.TopicDetail -> {
            BackHandler {
                currentScreen = Screen.TopicLexicon
                topicLexiconViewModel.loadData()
            }

            TopicDetailScreen(
                topicId = screen.topicId,
                topicRepository = topicRepository,
                questionRepository = questionRepository,
                onStartPractice = { topicId, topicTitle ->
                    val mode = PracticeMode.TopicQuestions(topicId, topicTitle)
                    practiceViewModel.startPractice(mode)
                    currentScreen = Screen.Practice(mode)
                },
                onSelectTopic = { nextTopicId ->
                    currentScreen = Screen.TopicDetail(nextTopicId)
                },
                onNavigateBack = {
                    currentScreen = Screen.TopicLexicon
                    topicLexiconViewModel.loadData()
                }
            )
        }

        is Screen.ReferenceHub -> {
            BackHandler {
                currentScreen = Screen.Home
                homeViewModel.loadData()
            }

            ReferenceHubScreen(
                viewModel = referenceHubViewModel,
                onNavigateBack = {
                    currentScreen = Screen.Home
                    homeViewModel.loadData()
                },
                onOpenCalculator = {
                    currentScreen = Screen.Calculator
                },
                onOpenPhoneticQuiz = {
                    phoneticQuizViewModel.startQuiz()
                    currentScreen = Screen.PhoneticQuiz
                },
                onOpenPrefixQuiz = {
                    prefixQuizViewModel.startQuiz()
                    currentScreen = Screen.PrefixQuiz
                }
            )
        }

        is Screen.PrefixQuiz -> {
            BackHandler {
                currentScreen = Screen.Home
                homeViewModel.loadData()
            }

            PrefixQuizScreen(
                viewModel = prefixQuizViewModel,
                onNavigateBack = {
                    currentScreen = Screen.Home
                    homeViewModel.loadData()
                },
                onOpenReferenceTable = {
                    referenceHubViewModel.setTab(ReferenceTab.PREFIXES)
                    currentScreen = Screen.ReferenceHub(ReferenceTab.PREFIXES)
                }
            )
        }

        is Screen.PhoneticQuiz -> {
            BackHandler {
                currentScreen = Screen.Home
                homeViewModel.loadData()
            }

            PhoneticQuizScreen(
                viewModel = phoneticQuizViewModel,
                onNavigateBack = {
                    currentScreen = Screen.Home
                    homeViewModel.loadData()
                }
            )
        }

        is Screen.Calculator -> {
            BackHandler {
                currentScreen = Screen.Home
                homeViewModel.loadData()
            }

            CalculatorScreen(
                viewModel = calculatorViewModel,
                onNavigateBack = {
                    currentScreen = Screen.Home
                    homeViewModel.loadData()
                }
            )
        }

        is Screen.Settings -> {
            BackHandler {
                currentScreen = Screen.Home
                homeViewModel.loadData()
            }

            SettingsScreen(
                viewModel = settingsViewModel,
                onNavigateBack = {
                    currentScreen = Screen.Home
                    homeViewModel.loadData()
                },
                onOpenOnboarding = {
                    showOnboardingDialog = true
                },
                onOpenWhatsNew = {
                    val releases = whatsNewManager.getUnseenReleases()
                        .ifEmpty { listOfNotNull(whatsNewManager.getLatestRelease()) }
                    if (releases.isNotEmpty()) {
                        whatsNewReleases = releases
                        showWhatsNewDialog = true
                    }
                }
            )
        }

        is Screen.QuestionSearch -> {
            BackHandler {
                currentScreen = Screen.Home
                homeViewModel.loadData()
            }

            QuestionSearchScreen(
                viewModel = questionSearchViewModel,
                onNavigateBack = {
                    currentScreen = Screen.Home
                    homeViewModel.loadData()
                },
                onPracticeQuestions = { questionIds, initialQuestionId ->
                    val mode = PracticeMode.SearchResults(
                        questionIds = questionIds,
                        query = questionSearchViewModel.uiState.value.query,
                        initialQuestionId = initialQuestionId
                    )
                    practiceViewModel.startPractice(mode)
                    currentScreen = Screen.Practice(mode)
                }
            )
        }

        is Screen.Morse -> {
            MorseContainerScreen(
                onNavigateBackToApp = {
                    currentScreen = Screen.Home
                    homeViewModel.loadData()
                }
            )
        }
    }

    if (showOnboardingDialog) {
        OnboardingDialog(
            onDismiss = {
                showOnboardingDialog = false
                // Erst-Installation: Neuerungen als gesehen markieren, damit der
                // "Was ist neu"-Dialog erst nach dem naechsten Update erscheint.
                whatsNewManager.markSeen()
                settingsRepository.setOnboardingCompleted(true)
            }
        )
    }

    // Hinweis auf neue GitHub-Version (nur auf dem Home-Bildschirm, max. 1x pro Stunde geprueft)
    val update = availableUpdate
    if (update != null && currentScreen == Screen.Home && !showOnboardingDialog && !showWhatsNewDialog) {
        UpdateAvailableDialog(
            release = update,
            currentVersion = UpdateCheckManager.installedVersion(),
            onDownload = {
                val url = update.apkUrl ?: update.htmlUrl
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(intent)
            },
            onDismiss = {
                updateCheckManager.dismiss(update.tagName)
                availableUpdate = null
            }
        )
    }

    // "Was ist neu" nach Aktualisierung (hat Vorrang vor dem Update-Hinweis).
    if (showWhatsNewDialog && whatsNewReleases.isNotEmpty() && !showOnboardingDialog) {
        WhatsNewDialog(
            releases = whatsNewReleases,
            onDismiss = {
                showWhatsNewDialog = false
                whatsNewManager.markSeen()
            }
        )
    }
}