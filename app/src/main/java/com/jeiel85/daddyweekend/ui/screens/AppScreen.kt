package com.jeiel85.daddyweekend.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.jeiel85.daddyweekend.domain.Pick
import com.jeiel85.daddyweekend.domain.PlaceText
import com.jeiel85.daddyweekend.ui.components.AppIcons
import com.jeiel85.daddyweekend.ui.components.Confirm
import com.jeiel85.daddyweekend.ui.components.LocalPhotos
import com.jeiel85.daddyweekend.ui.theme.LocalInk
import com.jeiel85.daddyweekend.viewmodel.Request
import com.jeiel85.daddyweekend.viewmodel.WeekendViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun AppScreen(vm: WeekendViewModel) = CompositionLocalProvider(LocalPhotos provides vm.photos) {
    val loaded by vm.weekend.collectAsStateWithLifecycle()
    val weekend = loaded ?: return@CompositionLocalProvider
    val settings by vm.settings.collectAsStateWithLifecycle()
    val restore by vm.restoreRequest.collectAsStateWithLifecycle()
    val request by vm.request.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val go = remember(nav) { Navigator(nav) }
    val snackbar = remember { SnackbarHostState() }
    var sharedText by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        // 앞 알림이 끝나기를 기다리지 않고 바로 새 것으로 바꾼다.
        vm.notices.collectLatest { notice ->
            val result = snackbar.showSnackbar(notice.text, if (notice.undo == null) null else "되돌리기", duration = if (notice.undo == null) SnackbarDuration.Short else SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) notice.undo?.invoke()
        }
    }
    val createBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { it?.let(vm::createBackup) }
    val openBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::openBackup) }
    fun launch(action: () -> Unit) { runCatching(action).onFailure { vm.notify("파일을 고르는 앱이 없어요") } }
    AskNotifications((settings.notifyEve || settings.notifyStart) && weekend.coming.any { !it.outing.started } || settings.notifyFriday)

    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    // 첫 화면이 놓인 뒤에 옮겨 간다.
    LaunchedEffect(request, route != null) {
        val asked = request
        if (asked == null || route == null) return@LaunchedEffect
        vm.request.value = null
        when (asked) {
            is Request.Shared -> {
                val found = PlaceText.read(asked.text)
                val same = weekend.data.places.firstOrNull { (found.link.isNotEmpty() && it.link == found.link) || (it.name == found.name && it.address == found.address) }
                if (same != null) { go.place(same.id); vm.notify("이미 담아 둔 곳이에요") } else { sharedText = asked.text; go.editPlace(shared = true) }
            }
            is Request.Open -> if (weekend.course(asked.course) != null) go.course(asked.course)
            Request.Pick -> go.pick()
        }
    }
    val tab = Tab.entries.firstOrNull { it.route == route }
    Scaffold(
        containerColor = LocalInk.current.paper,
        // 아래에 단추가 있는 화면에서는 그 위에 띄운다.
        snackbarHost = { SnackbarHost(snackbar, Modifier.padding(bottom = if (tab == null) 84.dp else 0.dp)) },
        bottomBar = { if (tab != null) Tabs(tab, go::tab) },
        floatingActionButton = { if (tab == Tab.PLACES) AddPlaceButton(go) },
    ) { padding ->
        NavHost(
            nav, Tab.WEEKEND.route, Modifier.padding(padding).fillMaxSize(),
            enterTransition = { if (targetState.destination.route in TAB_ROUTES) EnterTransition.None else fadeIn() },
            exitTransition = { if (targetState.destination.route in TAB_ROUTES) ExitTransition.None else fadeOut() },
        ) {
            composable(Tab.WEEKEND.route) { WeekendScreen(weekend, vm, go) }
            composable(Tab.PLACES.route) { PlacesScreen(weekend, go) }
            composable(Tab.PAST.route) { PastScreen(weekend, go) }
            composable(Tab.MORE.route) {
                MoreScreen(
                    weekend, settings, vm, go, { launch { createBackup.launch("주말 코스 ${weekend.today}.zip") } },
                    { launch { openBackup.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) } },
                )
            }
            composable("pick?date={date}", listOf(text("date"))) { PickScreen(weekend, go, it.text("date")) }
            composable("course/{id}", listOf(id("id"))) { CourseScreen(weekend, vm, go, it.id("id")) }
            composable("course/edit?id={id}&again={again}&date={date}&keys={keys}", listOf(id("id"), id("again"), text("date"), text("keys"))) {
                CourseEditScreen(weekend, vm, go, it.id("id"), it.id("again"), it.text("date"), it.text("keys").split(",").filter { key -> key.isNotEmpty() })
            }
            composable("finish/{id}", listOf(id("id"))) { FinishScreen(weekend, vm, go, it.id("id")) }
            composable("place/{id}", listOf(id("id"))) { PlaceScreen(weekend, vm, go, it.id("id")) }
            composable("place/edit?id={id}&shared={shared}", listOf(id("id"), navArgument("shared") { type = NavType.BoolType; defaultValue = false })) {
                PlaceEditScreen(weekend, vm, go, it.id("id"), if (it.arguments?.getBoolean("shared") == true) sharedText else "")
            }
            composable("idea/{key}") { IdeaScreen(weekend, go, it.text("key")) }
            composable("children") { ChildrenScreen(weekend, vm, go) }
        }
    }

    restore?.let { r ->
        val now = weekend.data
        Confirm(
            "이 백업으로 되살릴까요?",
            "${r.name}\n코스 ${r.data.outings.size}개, 갈 곳 ${r.data.places.size}곳, 사진 ${r.data.photos.size}장\n\n" +
                if (now.isEmpty) "지금 기록은 비어 있어요." else "지금 있는 코스 ${now.outings.size}개와 갈 곳 ${now.places.size}곳은 이 백업으로 바뀌고 되돌릴 수 없어요.",
            "되살리기", vm::confirmRestore, vm::cancelRestore,
        )
    }
}

private val TAB_ROUTES = Tab.entries.map { it.route }

private fun id(name: String) = navArgument(name) { type = NavType.LongType; defaultValue = 0L }
private fun text(name: String) = navArgument(name) { type = NavType.StringType; defaultValue = "" }
private fun NavBackStackEntry.id(name: String) = arguments?.getLong(name) ?: 0L
private fun NavBackStackEntry.text(name: String) = arguments?.getString(name).orEmpty()

@Composable
fun Tabs(selected: Tab, onSelect: (Tab) -> Unit) {
    val ink = LocalInk.current
    Column {
        HorizontalDivider(color = ink.line)
        NavigationBar(containerColor = ink.paper, tonalElevation = 0.dp) {
            Tab.entries.forEach { tab ->
                NavigationBarItem(
                    tab == selected, { onSelect(tab) },
                    icon = { Icon(when (tab) { Tab.WEEKEND -> AppIcons.Route; Tab.PLACES -> AppIcons.Pin; Tab.PAST -> AppIcons.Calendar; Tab.MORE -> AppIcons.More }, null) },
                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ink.ink, selectedTextColor = ink.ink, indicatorColor = ink.fill, unselectedIconColor = ink.soft, unselectedTextColor = ink.soft,
                    ),
                )
            }
        }
    }
}

/** 이 단추는 [text]를 화면 읽기에 넘기지 않아 아이콘에 이름을 붙인다. */
@Composable
fun AddPlaceButton(go: Navigator) = ExtendedFloatingActionButton(
    text = { Text("담기", style = MaterialTheme.typography.labelLarge) }, icon = { Icon(AppIcons.Plus, "갈 곳 담기") },
    onClick = { go.editPlace() }, shape = RoundedCornerShape(12.dp), containerColor = LocalInk.current.ink, contentColor = LocalInk.current.onInk,
)

/** 알릴 일이 처음 생겼을 때 한 번만 묻는다. 켜자마자 묻지 않는다. */
@Composable
private fun AskNotifications(needed: Boolean) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(needed) {
        // 이미 허용했거나 두 번 거절한 기기에서는 시스템이 창을 띄우지 않고 바로 답한다.
        if (needed && !asked) { asked = true; ask.launch(Manifest.permission.POST_NOTIFICATIONS) }
    }
}
