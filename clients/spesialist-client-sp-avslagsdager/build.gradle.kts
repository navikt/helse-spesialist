plugins {
    id("no.nav.sykepenger.kotlin")
    `java-test-fixtures`
}

dependencies {
    api(project(":spesialist-application"))

    implementation(libs.apache.httpclient5.fluent)
    implementation(libs.bundles.jackson)

    testFixturesImplementation(libs.wiremock)

    testImplementation(libs.wiremock)
    testImplementation(testFixtures(project(":spesialist-application")))
}
