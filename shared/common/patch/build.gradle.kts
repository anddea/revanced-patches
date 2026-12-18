reseamStrings { objectName = "app.morphe.patches.shared.SharedPatchStrings" }

dependencies {
    compileOnly(project(":shared:gmscore:patch"))
    implementation("com.google.code.gson:gson:2.15.0")
    testImplementation("junit:junit:4.13.2")
}
