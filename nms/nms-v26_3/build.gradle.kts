@Suppress("UNCHECKED_CAST")
val resolvePaperNmsJar = rootProject.extra["resolvePaperNmsJar"] as (String) -> ConfigurableFileCollection

dependencies {
    api(project(":nms:nms-api"))
    implementation(project(":nms:nms-common"))
    api(project(":nms:nms-v1_21_11"))
    compileOnly(resolvePaperNmsJar("26.3"))
    compileOnly("io.papermc.paper:paper-api:26.3.build.259-stable")
    compileOnly("io.netty:netty-all:4.1.118.Final")
    compileOnly("com.mojang:brigadier:1.3.11")
    compileOnly("com.mojang:datafixerupper:10.0.21")
}
