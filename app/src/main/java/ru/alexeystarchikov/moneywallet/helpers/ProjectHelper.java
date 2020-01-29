package ru.alexeystarchikov.moneywallet.helpers;

import android.util.Log;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Project;

public final class ProjectHelper {
    private static final String TAG = ProjectHelper.class.getSimpleName();
    private static final int MAX_PARENT_LEVEL = 128;

    public static String getFullName(Project project, List<Project> projects) {
        StringBuilder builder = new StringBuilder(100);
        int level = 0;
        while (project != null) {
            builder.insert(0, project.getName());
            if (level > MAX_PARENT_LEVEL) {
                Log.e(TAG, "Reached maximum level for project id=" + project.getId() + " fullname=" + project.getFullName());
                break;
            }
            if (project.getParentId() != null) {
                builder.insert(0, ":");
                ++level;
                for (int i = 0; i < projects.size(); ++i) {
                    if (projects.get(i).getId() == project.getParentId()) {
                        project = projects.get(i);
                        break;
                    }
                }
            } else {
                project = null;
            }
        }
        return builder.toString();
    }
}
