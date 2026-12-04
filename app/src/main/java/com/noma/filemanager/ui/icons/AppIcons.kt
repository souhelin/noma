package com.noma.filemanager.ui.icons

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.noma.filemanager.R

/**
 * Acesso aos ícones Material Symbols usados pelo noma.
 * Vetores vendados em res/drawable (Apache-2.0, Google Material Design),
 * sem a biblioteca congelada material-icons-extended.
 */
object AppIcons {
    val ArrowBack: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_arrow_back)
    val Home: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_home)
    val Search: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_search)
    val Close: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_close)
    val MoreVert: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_more_vert)
    val Check: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_check)
    val SelectAll: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_select_all)
    val Folder: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_folder)
    val FolderOpen: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_folder_open)
    val CreateNewFolder: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_create_new_folder)
    val NoteAdd: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_note_add)
    val Rename: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_drive_file_rename_outline)
    val ContentCopy: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_content_copy)
    val Move: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_drive_file_move)
    val Delete: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_delete)
    val Info: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_info)
    val Settings: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_settings)
    val Sort: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_sort)
    val FolderZip: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_folder_zip)
    val Unarchive: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_unarchive)
    val Refresh: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_refresh)
    val Cancel: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_cancel)
    val CheckCircle: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_check_circle)
    val Image: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_image)
    val MusicNote: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_music_note)
    val Videocam: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_videocam)
    val Description: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_description)
    val PictureAsPdf: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_picture_as_pdf)
    val Code: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_code)
    val InsertDriveFile: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_draft)
    val ViewList: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_view_list)
    val ViewModule: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_view_module)
    val OpenInNew: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_open_in_new)
    val ArrowUpward: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_arrow_upward)
    val ArrowDownward: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_arrow_downward)
    val Storage: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_storage)
    val ErrorOutline: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_error)
    val ArrowDropDown: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_arrow_drop_down)
    val History: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_history)
    val Undo: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_undo)
    val Draft: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_draft)
    val Error: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_error)
    val Warning: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_warning)
}
