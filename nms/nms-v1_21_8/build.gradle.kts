@Suppress("UNCHECKED_CAST")
val resolvePaperNmsJar = rootProject.extra["resolvePaperNmsJar"] as (String) -> ConfigurableFileCollection

dependencies {
    api(project(":nms:nms-api"))
    implementation(project(":nms:nms-common"))
    api(project(":nms:nms-v1_21_4"))
    compileOnly(resolvePaperNmsJar("1.21.8"))
    compileOnly("io.papermc.paper:paper-api:1.21.8-R0.1-SNAPSHOT")
    compileOnly("io.netty:netty-all:4.1.118.Final")
    compileOnly("com.mojang:brigadier:1.3.10")
    compileOnly("com.mojang:datafixerupper:8.0.16")
}
