plugins {
    `java-gradle-plugin`
}

gradlePlugin {
    plugins {
        create("coverageSummary") {
            id = "com.sebatrejo.resem.coverage-summary"
            implementationClass = "com.sebatrejo.resem.build.CoverageSummaryPlugin"
        }
    }
}