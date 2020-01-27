package ru.alexeystarchikov.moneywallet.helpers;

import ru.alexeystarchikov.moneywallet.Models.Project;

public final class ProjectHelper {
    public static String getFullName(Project project, List<Project> projects) {
        StringBuilder builder = new StringBuilder(100);
        while (project != null) {
            builder.insert(0, project.getName());
            if (project.getParentId() != null) {
                builder.insert(0, ":");
                for (int i = 0; i < projects.size(); ++i) {
                    if (projects.get(i).getId() == project.getParentId()) {
                        project = projects.get(i);
                        break;
                    }
                }
            }
        }
        return builder.toString();
    }
}
