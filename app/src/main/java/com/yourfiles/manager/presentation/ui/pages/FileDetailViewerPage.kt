package com.yourfiles.manager.presentation.ui.pages

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yourfiles.manager.R
import com.yourfiles.manager.app.LocalNavController
import com.yourfiles.manager.data.model.LocalFile
import com.yourfiles.manager.presentation.ui.components.BackNavigationIconCompose
import com.yourfiles.manager.presentation.ui.components.VideoPlayer
import com.yourfiles.manager.presentation.ui.components.common.ImageViewer
import com.yourfiles.manager.presentation.ui.components.common.PopupCompose
import com.yourfiles.manager.presentation.vm.FileDetailViewerVM
import com.yourfiles.manager.utils.getMimeType
import com.yourfiles.manager.utils.isFileAudio
import com.yourfiles.manager.utils.isFileCode
import com.yourfiles.manager.utils.isFileImage
import com.yourfiles.manager.utils.isFilePdf
import com.yourfiles.manager.utils.isFileText
import com.yourfiles.manager.utils.isFileVideo
import java.io.File
import androidx.compose.material3.TextButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileDetailViewerCompose(
    filePath: String,
    category: String,
    md5: String? = null,
    vm: FileDetailViewerVM = viewModel()
) {
    // --- Direct file mode: when opening from file browser (category="file") ---
    val isDirectFile = (category == "file")

    // Build the direct-mode list off the main thread (FM-106: the old version
    // ran File.exists/length/getMimeType during composition).
    var directFiles by remember(filePath, isDirectFile) {
        mutableStateOf<List<LocalFile>?>(if (isDirectFile) null else listOf())
    }
    LaunchedEffect(filePath, isDirectFile) {
        if (!isDirectFile) return@LaunchedEffect
        val built = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val file = File(filePath)
            if (file.exists()) {
                listOf(
                    LocalFile(
                        id = file.absolutePath,
                        fileName = file.name,
                        fileType = getMimeType(file.absolutePath),
                        size = file.length(),
                        modifiedTime = file.lastModified(),
                        md5CheckSum = null,
                    )
                )
            } else emptyList()
        }
        directFiles = built
    }

    // Database loading only for non-direct categories
    LaunchedEffect(category, md5) {
        if (!isDirectFile) {
            if (category == "category_duplicates" && md5 != null) {
                vm.loadFilesByMd5(md5)
            } else {
                vm.loadFilesByCategory(category)
            }
        }
    }

    val dbFiles by vm.categoryFiles.collectAsState()
    val currentFiles: List<LocalFile> = when {
        isDirectFile -> directFiles ?: emptyList()
        else -> dbFiles ?: emptyList()
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { currentFiles.size }
    )

    // Scroll to the tapped file in DB-backed pagers
    LaunchedEffect(currentFiles, filePath) {
        if (!isDirectFile && currentFiles.isNotEmpty()) {
            val index = currentFiles.indexOfFirst { it.id == filePath }
            if (index != -1 && index != pagerState.currentPage) {
                pagerState.animateScrollToPage(index)
            }
        }
    }

    val infoPopUpVisibility = remember { mutableStateOf(false) }
    var infoText by remember { mutableStateOf<String?>(null) }
    val navigator = LocalNavController.current
    val showDeleteDialog by vm.showDeleteDialog
    val isDeleting by vm.isDeleting
    val deleteFailed by vm.deleteFailed
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val currentFile = currentFiles.getOrNull(pagerState.currentPage)

    // File-not-found after delete in direct mode → leave gracefully
    LaunchedEffect(deleteFailed) {
        if (deleteFailed) {
            vm.deleteFailed.value = false
            snackbarHostState.showSnackbar(context.getString(R.string.browser_delete_failed))
        }
    }

    // Details loaded off the main thread
    LaunchedEffect(infoPopUpVisibility.value, currentFile?.id) {
        if (infoPopUpVisibility.value && currentFile != null) {
            vm.getFileInfo(currentFile) { infoText = it }
        }
    }

    // Delete dialog + progress
    if (showDeleteDialog || isDeleting) {
        PopupCompose(show = true, onPopupDismissed = { if (!isDeleting) vm.cancelDelete() }) {
            AlertDialog(
                onDismissRequest = { if (!isDeleting) vm.cancelDelete() },
                title = {
                    Text(
                        if (isDeleting) stringResource(R.string.viewer_moving_to_trash)
                        else stringResource(R.string.viewer_move_to_trash)
                    )
                },
                text = {
                    if (isDeleting) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(stringResource(R.string.viewer_please_wait))
                        }
                    } else {
                        Text(stringResource(R.string.viewer_move_to_trash_confirmation))
                    }
                },
                confirmButton = {
                    if (!isDeleting) {
                        TextButton(onClick = {
                            currentFile?.let { file ->
                                vm.confirmDelete(file.id) {
                                    if (currentFiles.size <= 1) navigator.navigateUp()
                                }
                            }
                        }) {
                            Text(
                                stringResource(R.string.viewer_move_to_trash),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
                dismissButton = {
                    if (!isDeleting) {
                        TextButton(onClick = { vm.cancelDelete() }) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    }
                },
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(currentFile?.fileName ?: "", fontSize = 14.sp) },
                navigationIcon = { BackNavigationIconCompose() },
                actions = {
                    if (currentFile != null) {
                        IconButton(onClick = { infoText = null; infoPopUpVisibility.value = true }) {
                            Icon(
                                Icons.Filled.Info,
                                contentDescription = stringResource(R.string.viewer_info),
                            )
                        }
                        IconButton(onClick = { vm.requestDelete() }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.viewer_delete),
                            )
                        }
                    }
                },
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) {
            if (currentFiles.isEmpty() && !(isDirectFile && directFiles == null)) {
                Text(
                    text = stringResource(R.string.viewer_file_not_found),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
                return@Scaffold
            }

            if (isDirectFile && directFiles == null) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                return@Scaffold
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                pageSpacing = 16.dp,
            ) { pageIndex ->
                val file = currentFiles.getOrNull(pageIndex) ?: return@HorizontalPager

                Box(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center,
                ) {
                    val mime = file.fileType
                    val currentPath = file.id
                    when {
                        isFileImage(mime) -> ImageViewer(currentPath)

                        isFileVideo(mime) -> VideoPlayer(currentPath)

                        isFileText(mime) || isFileCode(currentPath) ->
                            TextViewerScreen(filePath = currentPath)

                        isFileAudio(mime) -> AudioPlayerScreen(filePath = currentPath)

                        // PDF — in-app renderer (restored documented capability, FM-203)
                        isFilePdf(mime) -> PdfViewerScreen(filePath = currentPath)

                        // Only ZIP opens in-app; other archives fall through to the system
                        isZipFile(currentPath) ->
                            ZipBrowserScreen(filePath = currentPath)

                        // APK — in-app details with install action (restored, FM-203)
                        mime == "application/vnd.android.package-archive" || isApkFile(currentPath) ->
                            ApkInfoScreen(filePath = currentPath)

                        else -> {
                            LaunchedEffect(currentPath) {
                                openWithSystemChooser(context, currentPath, mime)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.onSurface)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    stringResource(R.string.viewer_opening),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            if (infoPopUpVisibility.value && currentFile != null) {
                PopupCompose(show = true, onPopupDismissed = { infoPopUpVisibility.value = false }) {
                    Card(modifier = Modifier.width(320.dp)) {
                        if (infoText == null) {
                            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(modifier = Modifier.height(24.dp), strokeWidth = 2.dp)
                            }
                        } else {
                            Text(
                                text = infoText.orEmpty(),
                                modifier = Modifier.padding(16.dp),
                                fontSize = 15.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Open any file with the system's Intent chooser.
 * Uses FileProvider for N+ to share file URIs safely.
 */
private fun openWithSystemChooser(context: android.content.Context, filePath: String, mimeType: String?) {
    val file = File(filePath)
    try {
        if (!file.exists()) return
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context, "${context.packageName}.provider", file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, context.getString(R.string.viewer_open_with))
        )
    } catch (_: android.content.ActivityNotFoundException) {
        Toast.makeText(
            context,
            context.getString(R.string.viewer_no_app_found),
            Toast.LENGTH_SHORT,
        ).show()
    } catch (_: Exception) {
    }
}

/** Check if file is a ZIP archive (rar/7z/tar go to the system). */
private fun isZipFile(filePath: String): Boolean =
    filePath.substringAfterLast('.', "").lowercase() == "zip"

/** Check if file is an APK by extension (fallback when MIME type is null). */
private fun isApkFile(filePath: String): Boolean =
    filePath.substringAfterLast('.', "").lowercase() == "apk"
