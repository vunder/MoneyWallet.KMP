package ru.alexeystarchikov.moneywallet.helpers

import android.util.Log
import ru.alexeystarchikov.moneywallet.models.Project

object ProjectHelper {
    private val TAG = ProjectHelper::class.java.simpleName
    private const val MAX_PARENT_LEVEL = 128

    @JvmStatic
    fun getFullName(project: Project, projects: List<Project>): String {
        var projectLocal: Project? = project
        val builder = StringBuilder(100)
        var level = 0
        while (projectLocal != null) {
            builder.insert(0, projectLocal.name)
            if (level > MAX_PARENT_LEVEL) {
                Log.e(TAG, "Reached maximum level for project id=" + projectLocal.id + " fullname=" + projectLocal.fullName)
                break
            }
            if (projectLocal.parentId != null) {
                builder.insert(0, ":")
                ++level
                projectLocal = projects.find { it.id == projectLocal?.parentId }
//                for (i in projects.indices) {
//                    if (projects[i].id == projectLocal?.parentId) {
//                        projectLocal = projects[i]
//                        break
//                    }
//                }
            } else {
                projectLocal = null
            }
        }
        return builder.toString()
    }
}
