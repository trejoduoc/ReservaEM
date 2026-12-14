package com.sebatrejo.resem.build;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

public class CoverageSummaryPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        project.getTasks().register("androidLogicCoverage", AndroidLogicCoverageTask.class, task -> {
            task.getReport().set(project.getLayout().getProjectDirectory()
                    .file("app/build/reports/coverage/test/debug/report.xml"));
            task.dependsOn(":app:createDebugUnitTestCoverageReport");
        });
        project.getTasks().register("coverageSummary", CoverageSummaryTask.class, task -> {
            task.getAndroidUnitReport().set(project.getLayout().getProjectDirectory()
                    .file("app/build/reports/coverage/test/debug/report.xml"));
            task.getAndroidInstrumentedReport().set(project.getLayout().getProjectDirectory()
                    .file("app/build/reports/coverage/androidTest/debug/connected/report.xml"));
            task.getBackendReport().set(project.getLayout().getProjectDirectory()
                    .file("backend/build/reports/jacoco/test/jacocoTestReport.xml"));
            task.dependsOn(
                    ":app:createDebugUnitTestCoverageReport",
                    ":app:createDebugAndroidTestCoverageReport",
                    ":backend:jacocoTestReport"
            );
        });
    }
}