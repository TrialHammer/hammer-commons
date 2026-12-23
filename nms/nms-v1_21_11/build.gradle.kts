@Suppress("UNCHECKED_CAST")
val resolvePaperNmsJar = rootProject.extra["resolvePaperNmsJar"] as (String) -> ConfigurableFileCollection

dependencies {
    api(project(":nms:nms-api"))
    implementation(project(":nms:nms-common"))
    compileOnly(resolvePaperNmsJar("1.21.11"))
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
    compileOnly("io.netty:netty-all:4.1.118.Final")
    compileOnly("com.mojang:brigadier:1.3.10")
    compileOnly("com.mojang:datafixerupper:9.0.19")
}
