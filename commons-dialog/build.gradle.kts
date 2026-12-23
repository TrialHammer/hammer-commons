dependencies {
    api(project(":commons-core"))
    implementation(project(":nms:nms-api"))
    implementation(project(":nms:nms-common"))
    compileOnly("io.papermc.paper:paper-api:26.4.1.build.76-alpha")

    testImplementation("io.papermc.paper:paper-api:26.4.1.build.76-alpha")
    testImplementation("org.junit.jupiter:junit-jupiter:5.13.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.13.4")
}
