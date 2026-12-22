package ru.alexeystarchikov.moneywallet.application

import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.openFileSaver
import io.github.vinceglb.filekit.write
import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.domain.SaveFileDialog
import ru.alexeystarchikov.moneywallet.domain.SavedFileKind
import ru.alexeystarchikov.moneywallet.helpers.nameWithoutExtension

class FileKitSaveFileDialog : SaveFileDialog {
    override suspend fun saveCopy(source: Path, kind: SavedFileKind): Boolean {
        val target = FileKit.openFileSaver(
            suggestedName = source.nameWithoutExtension,
            defaultExtension = source.name.substringAfterLast('.'),
            dialogSettings = FileKitDialogSettings.createDefault()
        ) ?: return false
        target.write(PlatformFile(source))
        return true
    }
}
