package ru.alexeystarchikov.moneywallet.catalogs_screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_arrow_back_24
import moneywallet.composeapp.generated.resources.baseline_clear_24
import moneywallet.composeapp.generated.resources.baseline_search_24
import moneywallet.composeapp.generated.resources.catalogs_activity_title
import moneywallet.composeapp.generated.resources.catalogs_categories
import moneywallet.composeapp.generated.resources.catalogs_projects
import moneywallet.composeapp.generated.resources.catalogs_receivers
import moneywallet.composeapp.generated.resources.catalogs_tags
import moneywallet.composeapp.generated.resources.search
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.catalogs_screen.categories.presentation.CategoriesCatalogScreen
import ru.alexeystarchikov.moneywallet.catalogs_screen.projects.presentation.ProjectsCatalogScreen
import ru.alexeystarchikov.moneywallet.catalogs_screen.receivers.presentation.ReceiversCatalogScreen
import ru.alexeystarchikov.moneywallet.catalogs_screen.tags.presentation.TagsCatalogScreen
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.viewModels.CategoriesViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel
import ru.alexeystarchikov.moneywallet.viewModels.TagsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogsScreen(
    receiversViewModel: ReceiversViewModel,
    categoriesViewModel: CategoriesViewModel,
    projectsViewModel: ProjectsViewModel,
    tagsViewModel: TagsViewModel,
    onGoBack: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            var searchMode by remember { mutableStateOf(false) }
            val searchFocusRequester = remember { FocusRequester() }

            LaunchedEffect(pagerState.currentPage) {
                searchMode = false
            }

            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = {
                    if (!searchMode)
                        Text(stringResource(Res.string.catalogs_activity_title))

                    AnimatedVisibility(visible = searchMode) {
                        val (getSearchText, setSearchText) = remember { mutableStateOf("") }
                        val setSText = { v: String ->
                            when (pagerState.currentPage) {
                                0 -> receiversViewModel.setQuery(v)
                                1 -> categoriesViewModel.setQuery(v)
                                2 -> projectsViewModel.setQuery(v)
                                3 -> tagsViewModel.setQuery(v)
                            }
                        }

                        LaunchedEffect(pagerState.currentPage) {
                            setSearchText("")
                        }

                        TextField(
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = MaterialTheme.colorScheme.surfaceDim,
                                focusedPlaceholderColor = MaterialTheme.colorScheme.surfaceDim
                            ),
                            singleLine = true,
                            value = getSearchText,
                            onValueChange = {
                                setSearchText(it)
                                setSText(it)
                            },
                            placeholder = {
                                if (getSearchText.isEmpty())
                                    Icon(painterResource(Res.drawable.baseline_search_24), null)
                            },
                            trailingIcon = {
                                if (getSearchText.isNotEmpty())
                                    IconButton(onClick = {
                                        setSearchText("")
                                        setSText("")
                                    }) {
                                        Icon(painterResource(Res.drawable.baseline_clear_24), null)
                                    }
                            },
                            textStyle = TextStyle.Default.copy(fontSize = 18.sp)
                        )
                        LaunchedEffect(Unit) {
                            searchFocusRequester.requestFocus()
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(
                            painterResource(Res.drawable.baseline_arrow_back_24),
                            contentDescription = null
                        )
                    }
                },
                actions = {
                    AnimatedVisibility(visible = !searchMode) {
                        IconButton(onClick = { searchMode = true }) {
                            Icon(
                                painterResource(Res.drawable.baseline_search_24),
                                stringResource(Res.string.search)
                            )
                        }
                    }
                }
            )
        }
    ) { contentPadding ->
        Column(modifier = Modifier.padding(contentPadding)) {
            SecondaryTabRow(selectedTabIndex = pagerState.currentPage) {
                Tab(
                    selected = pagerState.currentPage == 0,
                    text = {
                        Text(
                            text = stringResource(Res.string.catalogs_receivers),
                            fontSize = 10.sp
                        )
                    },
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(0)
                        }
                    }
                )
                Tab(
                    selected = pagerState.currentPage == 1,
                    text = {
                        Text(
                            text = stringResource(Res.string.catalogs_categories),
                            fontSize = 11.sp
                        )
                    },
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(1)
                        }
                    }
                )
                Tab(
                    selected = pagerState.currentPage == 2,
                    text = {
                        Text(
                            text = stringResource(Res.string.catalogs_projects),
                            fontSize = 13.sp
                        )
                    },
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(2)
                        }
                    }
                )
                Tab(
                    selected = pagerState.currentPage == 3,
                    text = { Text(stringResource(Res.string.catalogs_tags)) },
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(3)
                        }
                    }
                )
            }

            HorizontalPager(
                state = pagerState,
            ) { page ->
                when (page) {
                    0 -> ReceiversCatalogScreen(receiversViewModel)
                    1 -> CategoriesCatalogScreen(categoriesViewModel)
                    2 -> ProjectsCatalogScreen(projectsViewModel)
                    3 -> TagsCatalogScreen(tagsViewModel)
                }
            }
        }
    }
}
