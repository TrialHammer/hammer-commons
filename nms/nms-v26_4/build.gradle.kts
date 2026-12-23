@Suppress("UNCHECKED_CAST")
val resolvePaperNmsJar = rootProject.extra["resolvePaperNmsJar"] as (String) -> ConfigurableFileCollection

dependencies {
    api(project(":nms:nms-api"))
    implementation(project(":nms:nms-common"))
    api(project(":nms:nms-v26_3"))
    compileOnly(resolvePaperNmsJar("26.4.1"))
    compileOnly("io.papermc.paper:paper-api:26.4.1.build.76-alpha")
    compileOnly("io.netty:netty-all:4.1.118.Final")
    compileOnly("com.mojang:brigadier:1.3.11")
    compileOnly("com.mojang:datafixerupper:11.0.22")
}
