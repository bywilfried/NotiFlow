package co.adityarajput.notifilter.views

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.NavHostController
import androidx.navigation.NavOptions
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import co.adityarajput.notifilter.utils.Permission
import co.adityarajput.notifilter.utils.isGranted
import co.adityarajput.notifilter.viewmodels.AppearanceViewModel
import co.adityarajput.notifilter.views.screens.*
import kotlinx.serialization.Serializable

@Composable
fun Navigator(controller: NavHostController, appearanceViewModel: AppearanceViewModel) {
    val hasPermission = remember { controller.context.isGranted(Permission.NOTIFICATION_LISTENER) }
    NavHost(controller, if (hasPermission) Routes.FILTERS.name else Routes.ONBOARDING.name) {
        composable(Routes.ONBOARDING.name) { OnboardingScreen { controller.navigate(Routes.FILTERS.name, NavOptions.Builder().setPopUpTo(Routes.ONBOARDING.name, true).build()) } }
        composable(Routes.FILTERS.name) {
            FiltersScreen(
                { controller.navigate(UpsertFilterRoute(it)) },
                { controller.navigate(Routes.NOTIFICATIONS.name) },
                { controller.navigate(PendingNotificationsRoute()) },
                { id -> controller.navigate(PendingNotificationsRoute(id)) },
                { controller.navigate(Routes.SETTINGS.name) },
            )
        }
        composable<UpsertFilterRoute> { UpsertFilterScreen(it.toRoute<UpsertFilterRoute>().filterString, controller::popBackStack) }
        composable(Routes.NOTIFICATIONS.name) { NotificationsScreen(controller::popBackStack) }
        composable<PendingNotificationsRoute> { PendingNotificationsScreen(it.toRoute<PendingNotificationsRoute>().filterId, controller::popBackStack) }
        composable(Routes.SETTINGS.name) { SettingsScreen({ controller.navigate(Routes.LICENSES.name) }, { controller.navigate(Routes.ABOUT.name) }, { controller.navigate(Routes.HELP.name) }, controller::popBackStack, appearanceViewModel) }
        composable(Routes.LICENSES.name) { LicensesScreen(controller::popBackStack) }
        composable(Routes.ABOUT.name) { AboutScreen(controller::popBackStack) }
        composable(Routes.HELP.name) { HelpScreen(controller::popBackStack) }
    }
}

enum class Routes { ONBOARDING, FILTERS, NOTIFICATIONS, SETTINGS, LICENSES, ABOUT, HELP }
@Serializable data class UpsertFilterRoute(val filterString: String = "null")
@Serializable data class PendingNotificationsRoute(val filterId: Int? = null)
