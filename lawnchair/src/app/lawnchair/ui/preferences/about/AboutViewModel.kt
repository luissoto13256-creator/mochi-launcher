package app.lawnchair.ui.preferences.about

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.lawnchair.preferences.PreferenceManager
import com.android.launcher3.BuildConfig
import com.android.launcher3.R
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.create

class AboutViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val api: GitHubService = gitHubApiRetrofit(application.cacheDir).create()
    private val prefs: PreferenceManager = PreferenceManager.getInstance(application)

    private val nightlyBuildsRepository = NightlyBuildsRepository(
        applicationContext = application,
        api = api,
    )

    val uiState: StateFlow<AboutUiState>
        field = MutableStateFlow(AboutUiState())

    val updateState = nightlyBuildsRepository.updateState

    init {
        uiState.update {
            it.copy(
                versionName = if (prefs.hideVersionInfo.get()) {
                    prefs.pseudonymVersion.get() + " (pseudonym)"
                } else {
                    BuildConfig.VERSION_NAME
                },
                commitHash = BuildConfig.COMMIT_HASH,
                topLinks = topLinks,
                bottomLinks = bottomLinks,
            )
        }

        if (!BuildConfig.DEBUG) {
            nightlyBuildsRepository.checkForUpdate()
            viewModelScope.launch {
                nightlyBuildsRepository.updateState.collect { state ->
                    uiState.update { it.copy(updateState = state) }
                }
            }
        }
    }

    fun downloadUpdate() {
        nightlyBuildsRepository.downloadUpdate()
    }

    fun installUpdate(file: File, forceInstall: Boolean = false) {
        nightlyBuildsRepository.installUpdate(file, forceInstall)
    }

    fun resetToDownloaded(file: File) {
        nightlyBuildsRepository.resetToDownloaded(file)
    }

    companion object {
        private val topLinks = listOf(
            Link(
                iconResId = R.drawable.ic_new_releases,
                labelResId = R.string.news,
                url = "$MOCHI_REPOSITORY_URL/releases",
            ),
            Link(
                iconResId = R.drawable.ic_help,
                labelResId = R.string.support,
                url = "$MOCHI_REPOSITORY_URL/issues",
            ),
            Link(
                iconResId = R.drawable.ic_github,
                labelResId = R.string.github,
                url = MOCHI_REPOSITORY_URL,
            ),
        )

        private val bottomLinks = listOf(
            Link(
                iconResId = R.drawable.ic_github,
                labelResId = R.string.community,
                url = "$MOCHI_REPOSITORY_URL/discussions",
            ),
        )
    }
}

private const val MOCHI_REPOSITORY_URL = "https://github.com/luissoto13256-creator/mochi-launcher"
