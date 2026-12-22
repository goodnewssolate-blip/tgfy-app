package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SocialPost
import com.example.ui.components.SocialPostCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedScreen(
    allVisiblePosts: List<SocialPost>,
    currentUserId: String,
    isAdmin: Boolean,
    bookmarkIds: Set<String>,
    amenIds: Set<String>,
    onBack: () -> Unit,
    onAuthorClick: (String) -> Unit,
    onPostClick: (SocialPost) -> Unit,
    onToggleAmen: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onSharePost: (SocialPost) -> Unit,
    onDeletePost: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val savedPosts = allVisiblePosts.filter { it.id in bookmarkIds }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    title = { Text("Saved Posts") },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("saved_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (savedPosts.isEmpty()) {
                    item(key = "saved_empty") {
                        EmptyPassageState(
                            title = stringResource(R.string.empty_saved_title),
                            subtitle = stringResource(R.string.empty_saved_subtitle)
                        )
                    }
                } else {
                    items(savedPosts, key = { it.id }) { post ->
                        SocialPostCard(
                            post = post,
                            isBookmarked = true,
                            isAmened = post.id in amenIds,
                            onAuthorClick = { onAuthorClick(post.authorId) },
                            onPostClick = { onPostClick(post) },
                            onToggleAmen = { onToggleAmen(post.id) },
                            onToggleBookmark = { onToggleBookmark(post.id) },
                            onShare = { onSharePost(post) },
                            canDelete = post.authorId == currentUserId || isAdmin,
                            onDelete = { onDeletePost(post.id) }
                        )
                    }
                }
            }
        }
    }
}
