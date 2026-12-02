plugins {
    id("com.google.protobuf") version "0.10.1"
}

dependencies {
    reseamSettings(project(":apps:youtube:settings"))
    reseamSettings(project(":apps:youtube-music:settings"))
    compileOnly("androidx.annotation:annotation:1.11.0")
    compileOnly("androidx.core:core-ktx:1.13.1")

    implementation("androidx.javascriptengine:javascriptengine:1.1.1")
    implementation("org.lsposed.hiddenapibypass:hiddenapibypass:6.1")
    implementation("org.apache.commons:commons-collections4:4.6.0")
    implementation("com.google.code.gson:gson:2.15.0")
    implementation("org.apache.commons:commons-lang3:3.22.0")
    implementation("com.squareup.okhttp3:okhttp:5.5.1")
    implementation("com.google.protobuf:protobuf-javalite:4.36.2")

    testImplementation("junit:junit:4.13.2")
    testImplementation("net.sf.kxml:kxml2:2.3.0")
    testImplementation("org.json:json:20240303")
}

protobuf {
    protoc { artifact = "com.google.protobuf:protoc:4.36.2" }
    generateProtoTasks {
        all().forEach { task -> task.builtins { named("java") { option("lite") } } }
    }
}
