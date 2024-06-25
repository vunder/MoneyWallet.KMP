package ru.alexeystarchikov.moneywallet

import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.catalogs_screen.categories.presentation.CategoriesCatalogScreen
import ru.alexeystarchikov.moneywallet.catalogs_screen.projects.presentation.ProjectsCatalogScreen
import ru.alexeystarchikov.moneywallet.catalogs_screen.receivers.presentation.ReceiversCatalogScreen
import ru.alexeystarchikov.moneywallet.catalogs_screen.tags.presentation.TagsCatalogScreen
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.viewModels.CategoriesViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel
import ru.alexeystarchikov.moneywallet.viewModels.TagsViewModel

@AndroidEntryPoint
class CatalogsActivity : ComposableActivityBase() {
    private val receiversViewModel by viewModels<ReceiversViewModel>()
    private val categoriesViewModel by viewModels<CategoriesViewModel>()
    private val projectsViewModel by viewModels<ProjectsViewModel>()
    private val tagsViewModel by viewModels<TagsViewModel>()

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun ScreenContent() {
        val pagerState = rememberPagerState(pageCount = { 4 })
        val coroutineScope = rememberCoroutineScope()

        Scaffold(
            topBar = {
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = { Text(stringResource(id = R.string.catalogs_activity_title)) },
                    navigationIcon = {
                        IconButton(onClick = {
//                            if (!navController.popBackStack())
                            onBackPressedDispatcher.onBackPressed()
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        }
                    }
                )
            }
        ) { contentPadding ->
            Column(modifier = Modifier.padding(contentPadding)) {

                TabRow(selectedTabIndex = pagerState.currentPage) {
                    Tab(
                        selected = pagerState.currentPage == 0,
                        text = { Text(stringResource(id = R.string.catalogs_receivers)) },
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(0)
                            }
                        }
                    )
                    Tab(
                        selected = pagerState.currentPage == 1,
                        text = { Text(stringResource(id = R.string.catalogs_categories)) },
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(1)
                            }
                        }
                    )
                    Tab(
                        selected = pagerState.currentPage == 2,
                        text = { Text(stringResource(id = R.string.catalogs_projects)) },
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(2)
                            }
                        }
                    )
                    Tab(
                        selected = pagerState.currentPage == 3,
                        text = { Text(stringResource(id = R.string.catalogs_tags)) },
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(3)
                            }
                        }
                    )
                }

                HorizontalPager(
                    state = pagerState,
                ) {
                    when (pagerState.currentPage) {
                        0 -> ReceiversCatalogScreen(receiversViewModel)
                        1 -> CategoriesCatalogScreen(categoriesViewModel)
                        2 -> ProjectsCatalogScreen(projectsViewModel)
                        3 -> TagsCatalogScreen(tagsViewModel)
                    }
                }
            }
        }
    }
}
