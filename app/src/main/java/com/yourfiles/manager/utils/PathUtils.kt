package com.yourfiles.manager.utils

/**
 * FM-305: navigation arguments may carry an empty-string path (e.g. the Home
 * search entry navigates to `/explorer?path=&search=true`). An empty path is
 * NOT a valid folder — it must normalize to the storage root, otherwise the
 * browser lands on a "Directory not found" error.
 */
fun normalizeFolderPath(path: String?, rootPath: String): String =
    if (path.isNullOrBlank()) rootPath else path
