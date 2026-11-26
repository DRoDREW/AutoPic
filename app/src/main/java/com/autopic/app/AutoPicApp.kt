package com.autopic.app

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.provider.OpenableColumns
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.Normalizer
import java.util.Locale
import kotlin.math.pow

private enum class AutoPicTab(val titleResource: Int) {
    LIBRARY(R.string.library_tab),
    SEARCH(R.string.search_tab),
    ASSISTANT(R.string.assistant_tab),
    SETTINGS(R.string.settings_tab)
}

private data class PhotoAsset(
    val uri: Uri,
    val title: String
) {
    val id: String get() = uri.toString()
}

private enum class LibraryFilter {
    ALL,
    PREVIEWED,
    NOT_PREVIEWED
}

@Composable
fun AutoPicRoot(preferencesRepository: AppPreferencesRepository) {
    val preferences by preferencesRepository.preferences.collectAsState(
        initial = AppPreferences()
    )
    AutoPicTheme(darkTheme = preferences.darkThemeEnabled) {
        AutoPicApp(
            preferences = preferences,
            onCompleteOnboarding = {
                preferencesRepository.completeOnboarding()
            },
            onDarkThemeChanged = preferencesRepository::setDarkThemeEnabled
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoPicApp(
    preferences: AppPreferences,
    onCompleteOnboarding: suspend () -> Unit,
    onDarkThemeChanged: suspend (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selectedPhotos = remember { mutableStateListOf<PhotoAsset>() }
    val previewedPhotoIds = remember { mutableStateListOf<String>() }
    var pickerError by remember { mutableStateOf<Int?>(null) }
    var selectedTab by remember { mutableStateOf(AutoPicTab.LIBRARY) }
    var selectedPhoto by remember { mutableStateOf<PhotoAsset?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30)
    ) { uris ->
        if (uris.isNotEmpty()) {
            pickerError = null
            scope.launch {
                try {
                    val assets = withContext(Dispatchers.IO) {
                        uris.distinctBy(Uri::toString).map { uri ->
                            PhotoAsset(
                                uri = uri,
                                title = queryDisplayName(context.contentResolver, uri)
                                    ?: context.getString(R.string.selected_photo)
                            )
                        }
                    }
                    selectedPhotos.clear()
                    selectedPhotos.addAll(assets)
                    previewedPhotoIds.clear()
                } catch (_: SecurityException) {
                    pickerError = R.string.photo_access_expired
                } catch (_: IOException) {
                    pickerError = R.string.photo_names_unavailable
                }
            }
        }
    }

    fun openPicker() {
        photoPicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val photos = selectedPhotos.toList()
    val activePhoto = selectedPhoto

    Scaffold(
        topBar = {
            if (preferences.onboardingComplete) {
                TopAppBar(
                    title = {
                        Text(
                            text = activePhoto?.title ?: stringResource(selectedTab.titleResource),
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    navigationIcon = {
                        if (activePhoto != null) {
                            IconButton(onClick = { selectedPhoto = null }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.back_to_photos)
                                )
                            }
                        }
                    },
                    actions = {
                        if (activePhoto == null && selectedTab != AutoPicTab.SETTINGS) {
                            IconButton(onClick = ::openPicker) {
                                Icon(
                                    Icons.Default.AddPhotoAlternate,
                                    contentDescription = stringResource(R.string.choose_photos)
                                )
                            }
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (preferences.onboardingComplete && activePhoto == null) {
                NavigationBar {
                    AutoPicTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = {
                                val icon = when (tab) {
                                    AutoPicTab.LIBRARY -> Icons.Default.Collections
                                    AutoPicTab.SEARCH -> Icons.Default.Search
                                    AutoPicTab.ASSISTANT -> Icons.Default.AutoAwesome
                                    AutoPicTab.SETTINGS -> Icons.Default.Settings
                                }
                                Icon(
                                    icon,
                                    contentDescription = stringResource(tab.titleResource)
                                )
                            },
                            label = { Text(stringResource(tab.titleResource)) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            when {
                !preferences.onboardingComplete -> {
                    OnboardingScreen(
                        onContinue = {
                            scope.launch { onCompleteOnboarding() }
                        }
                    )
                }

                activePhoto != null -> {
                    EnhancementPreviewScreen(
                        photo = activePhoto,
                        onPreviewOpened = {
                            if (activePhoto.id !in previewedPhotoIds) {
                                previewedPhotoIds.add(activePhoto.id)
                            }
                        }
                    )
                }

                selectedTab == AutoPicTab.LIBRARY -> {
                    LibraryScreen(
                        photos = photos,
                        previewedPhotoIds = previewedPhotoIds.toSet(),
                        pickerError = pickerError,
                        onChoosePhotos = ::openPicker,
                        onOpenPhoto = { selectedPhoto = it },
                        onClearSelection = {
                            selectedPhotos.clear()
                            previewedPhotoIds.clear()
                            pickerError = null
                        }
                    )
                }

                selectedTab == AutoPicTab.SEARCH -> {
                    SearchScreen(
                        photos = photos,
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onChoosePhotos = ::openPicker,
                        onOpenPhoto = { selectedPhoto = it }
                    )
                }

                selectedTab == AutoPicTab.ASSISTANT -> {
                    AssistantScreen(
                        photoCount = photos.size,
                        onSearch = {
                            selectedTab = AutoPicTab.SEARCH
                            searchQuery = it
                        },
                        onOpenFirstPhoto = { photos.firstOrNull()?.let { selectedPhoto = it } }
                    )
                }

                else -> SettingsScreen(
                    photoCount = photos.size,
                    darkThemeEnabled = preferences.darkThemeEnabled,
                    onDarkThemeChanged = { enabled ->
                        scope.launch { onDarkThemeChanged(enabled) }
                    }
                )
            }
        }
    }
}

@Composable
private fun OnboardingScreen(onContinue: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("onboarding_screen")
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            stringResource(R.string.onboarding_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.onboarding_intro),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
        PrivacyNote(
            title = stringResource(R.string.onboarding_access_title),
            body = stringResource(R.string.onboarding_access_body)
        )
        Spacer(Modifier.height(12.dp))
        PrivacyNote(
            title = stringResource(R.string.onboarding_processing_title),
            body = stringResource(R.string.onboarding_processing_body)
        )
        Spacer(Modifier.height(12.dp))
        PrivacyNote(
            title = stringResource(R.string.onboarding_originals_title),
            body = stringResource(R.string.onboarding_originals_body)
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("onboarding_continue")
        ) {
            Text(stringResource(R.string.continue_button))
        }
    }
}

@Composable
private fun LibraryScreen(
    photos: List<PhotoAsset>,
    previewedPhotoIds: Set<String>,
    pickerError: Int?,
    onChoosePhotos: () -> Unit,
    onOpenPhoto: (PhotoAsset) -> Unit,
    onClearSelection: () -> Unit
) {
    var filter by remember { mutableStateOf(LibraryFilter.ALL) }
    val visiblePhotos = when (filter) {
        LibraryFilter.ALL -> photos
        LibraryFilter.PREVIEWED -> photos.filter { it.id in previewedPhotoIds }
        LibraryFilter.NOT_PREVIEWED -> photos.filter { it.id !in previewedPhotoIds }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("library_screen")
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(stringResource(R.string.your_selected_photos), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.selected_photo_count, photos.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (photos.isNotEmpty()) {
                OutlinedButton(onClick = onClearSelection) {
                    Text(stringResource(R.string.clear))
                }
            }
        }

        PrivacyNote(
            title = stringResource(R.string.only_selected_photos),
            body = stringResource(R.string.selected_photos_privacy_body),
            modifier = Modifier.padding(bottom = 12.dp)
        )

        if (pickerError != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(
                    text = stringResource(pickerError),
                    modifier = Modifier.padding(14.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        if (photos.isEmpty()) {
            EmptyLibrary(onChoosePhotos = onChoosePhotos)
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filter == LibraryFilter.ALL,
                    onClick = { filter = LibraryFilter.ALL },
                    label = { Text(stringResource(R.string.filter_all, photos.size)) }
                )
                FilterChip(
                    selected = filter == LibraryFilter.PREVIEWED,
                    onClick = { filter = LibraryFilter.PREVIEWED },
                    label = {
                        Text(
                            stringResource(
                                R.string.filter_previewed,
                                photos.count { it.id in previewedPhotoIds }
                            )
                        )
                    }
                )
                FilterChip(
                    selected = filter == LibraryFilter.NOT_PREVIEWED,
                    onClick = { filter = LibraryFilter.NOT_PREVIEWED },
                    label = { Text(stringResource(R.string.filter_new)) }
                )
            }

            if (visiblePhotos.isEmpty()) {
                Text(
                    text = if (filter == LibraryFilter.PREVIEWED) {
                        stringResource(R.string.no_previews_yet)
                    } else {
                        stringResource(R.string.all_photos_previewed)
                    },
                    modifier = Modifier.padding(top = 20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 148.dp),
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(visiblePhotos, key = PhotoAsset::id) { photo ->
                        PhotoTile(
                            photo = photo,
                            previewed = photo.id in previewedPhotoIds,
                            onClick = { onOpenPhoto(photo) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLibrary(onChoosePhotos: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Collections,
            contentDescription = null,
            modifier = Modifier.size(52.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.empty_library_title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.empty_library_body),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(18.dp))
        Button(onClick = onChoosePhotos) {
            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.choose_photos))
        }
    }
}

@Composable
private fun PhotoTile(
    photo: PhotoAsset,
    previewed: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column {
            Box {
                PhotoImage(
                    photo = photo,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
                    contentDescription = photo.title
                )
                if (previewed) {
                    Text(
                        text = stringResource(R.string.previewed_badge),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Text(
                text = photo.title,
                modifier = Modifier.padding(start = 11.dp, end = 11.dp, top = 9.dp, bottom = 2.dp),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1
            )
            Text(
                text = stringResource(
                    if (previewed) R.string.local_preview_available else R.string.original_unchanged
                ),
                modifier = Modifier.padding(start = 11.dp, end = 11.dp, bottom = 11.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SearchScreen(
    photos: List<PhotoAsset>,
    query: String,
    onQueryChange: (String) -> Unit,
    onChoosePhotos: () -> Unit,
    onOpenPhoto: (PhotoAsset) -> Unit
) {
    val matches = remember(photos, query) {
        photos.filter { matchesPhotoQuery(it.title, query) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 8.dp),
            label = { Text(stringResource(R.string.search_selected_photo_names)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true
        )
        Text(
            text = stringResource(R.string.filename_search_scope),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        when {
            photos.isEmpty() -> {
                EmptySearch(onChoosePhotos = onChoosePhotos)
            }

            matches.isEmpty() -> {
                Text(
                    stringResource(R.string.no_search_matches, query),
                    modifier = Modifier.padding(top = 18.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            else -> {
                Text(
                    stringResource(R.string.search_match_count, matches.size),
                    modifier = Modifier.padding(bottom = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 148.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(matches, key = PhotoAsset::id) { photo ->
                        PhotoTile(photo = photo, previewed = false) {
                            onOpenPhoto(photo)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptySearch(onChoosePhotos: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            stringResource(R.string.empty_search_body),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(onClick = onChoosePhotos) {
            Text(stringResource(R.string.choose_photos))
        }
    }
}

@Composable
private fun EnhancementPreviewScreen(
    photo: PhotoAsset,
    onPreviewOpened: () -> Unit
) {
    var strength by remember(photo.id) { mutableFloatStateOf(0.65f) }
    var showPreview by remember(photo.id) { mutableStateOf(true) }
    val multiplier = remember(strength) { previewBrightnessMultiplier(strength) }
    val colorFilter = remember(multiplier, showPreview) {
        ColorFilter.colorMatrix(
            if (showPreview) {
                ColorMatrix(
                    floatArrayOf(
                        multiplier, 0f, 0f, 0f, 0f,
                        0f, multiplier, 0f, 0f, 0f,
                        0f, 0f, multiplier, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            } else {
                ColorMatrix()
            }
        )
    }

    androidx.compose.runtime.LaunchedEffect(photo.id) {
        onPreviewOpened()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PhotoImage(
            photo = photo,
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .clip(RoundedCornerShape(24.dp)),
            contentDescription = stringResource(
                if (showPreview) R.string.local_enhancement_preview else R.string.original_photo
            ),
            colorFilter = colorFilter,
            maxEdge = 1280
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !showPreview,
                onClick = { showPreview = false },
                label = { Text(stringResource(R.string.original)) }
            )
            FilterChip(
                selected = showPreview,
                onClick = { showPreview = true },
                label = { Text(stringResource(R.string.preview)) }
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    stringResource(R.string.gentle_brightness_preview),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.preview_explanation),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.strength), style = MaterialTheme.typography.labelLarge)
                    Text(stringResource(R.string.percentage, (strength * 100).toInt()))
                }
                Slider(
                    value = strength,
                    onValueChange = { strength = it },
                    valueRange = 0f..1f,
                    enabled = showPreview
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        stringResource(
                            R.string.brightness_multiplier,
                            String.format(Locale.ROOT, "%.2f", multiplier)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(onClick = { strength = 0f }) {
                        Text(stringResource(R.string.reset))
                    }
                }
            }
        }

        PrivacyNote(
            title = stringResource(R.string.original_protected),
            body = stringResource(R.string.preview_does_not_save)
        )
    }
}

@Composable
private fun AssistantScreen(
    photoCount: Int,
    onSearch: (String) -> Unit,
    onOpenFirstPhoto: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PrivacyNote(
            title = stringResource(R.string.assistant_suggestions_only),
            body = stringResource(R.string.assistant_scope)
        )
        if (photoCount == 0) {
            Text(
                stringResource(R.string.assistant_no_photos),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(stringResource(R.string.assistant_photo_count, photoCount))
            AssistantActionCard(
                title = stringResource(R.string.search_selected_photo_names),
                description = stringResource(R.string.assistant_search_description),
                onClick = { onSearch("") }
            )
            AssistantActionCard(
                title = stringResource(R.string.preview_gentle_adjustment),
                description = stringResource(R.string.assistant_preview_description),
                onClick = onOpenFirstPhoto
            )
        }
    }
}

@Composable
private fun AssistantActionCard(
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsScreen(
    photoCount: Int,
    darkThemeEnabled: Boolean,
    onDarkThemeChanged: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PrivacyNote(
            title = stringResource(R.string.photo_access),
            body = stringResource(R.string.photo_access_summary)
        )
        PrivacyNote(
            title = stringResource(R.string.local_only_title),
            body = stringResource(R.string.local_only_summary)
        )
        Text(
            stringResource(R.string.selected_photo_count, photoCount),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SettingsToggle(
            title = stringResource(R.string.dark_theme),
            subtitle = stringResource(R.string.dark_theme_summary),
            checked = darkThemeEnabled,
            onCheckedChange = onDarkThemeChanged
        )
    }
}

@Composable
private fun SettingsToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun PrivacyNote(
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                Icons.Default.Lock,
                contentDescription = null,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(3.dp))
                Text(
                    body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private sealed interface ThumbnailState {
    data object Loading : ThumbnailState
    data class Loaded(val bitmap: Bitmap) : ThumbnailState
    data object Unavailable : ThumbnailState
}

@Composable
private fun PhotoImage(
    photo: PhotoAsset,
    modifier: Modifier = Modifier,
    contentDescription: String?,
    colorFilter: ColorFilter? = null,
    maxEdge: Int = 640
) {
    val context = LocalContext.current
    val imageState by produceState<ThumbnailState>(
        initialValue = ThumbnailState.Loading,
        key1 = photo.uri,
        key2 = maxEdge
    ) {
        value = try {
            val bitmap = withContext(Dispatchers.IO) {
                loadThumbnail(context, photo.uri, maxEdge)
            }
            ThumbnailState.Loaded(bitmap)
        } catch (_: IOException) {
            ThumbnailState.Unavailable
        } catch (_: SecurityException) {
            ThumbnailState.Unavailable
        }
    }

    when (val state = imageState) {
        ThumbnailState.Loading -> {
            Box(
                modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.loading_photo), style = MaterialTheme.typography.labelSmall)
            }
        }

        is ThumbnailState.Loaded -> {
            Image(
                bitmap = state.bitmap.asImageBitmap(),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter
            )
        }

        ThumbnailState.Unavailable -> {
            Box(
                modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.Collections,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        stringResource(R.string.photo_unavailable),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun loadThumbnail(context: Context, uri: Uri, maxEdge: Int): Bitmap {
    val resolver = context.contentResolver
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        return resolver.loadThumbnail(uri, Size(maxEdge, maxEdge), CancellationSignal())
    }

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        ?: throw IOException("Unable to open selected image")
    val options = BitmapFactory.Options().apply {
        inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, maxEdge)
    }
    return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        ?: throw IOException("Unable to decode selected image")
}

private fun calculateSampleSize(width: Int, height: Int, maxEdge: Int): Int {
    val sourceEdge = maxOf(width, height)
    if (sourceEdge <= 0) return 1
    var sampleSize = 1
    while (sourceEdge / sampleSize > maxEdge * 2) {
        sampleSize *= 2
    }
    return sampleSize
}

private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String? {
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        val nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (nameColumn >= 0 && cursor.moveToFirst()) {
            cursor.getString(nameColumn)
                ?.takeIf(String::isNotBlank)
                ?.let { return it }
        }
    }
    return null
}

internal fun matchesPhotoQuery(title: String, query: String): Boolean {
    val terms = normalizeForSearch(query).split(Regex("\\s+")).filter(String::isNotBlank)
    if (terms.isEmpty()) return true
    val normalizedTitle = normalizeForSearch(title)
    return terms.all(normalizedTitle::contains)
}

private fun normalizeForSearch(value: String): String =
    Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase(Locale.ROOT)

internal fun previewBrightnessMultiplier(strength: Float): Float =
    2f.pow(0.2f * strength.coerceIn(0f, 1f))
