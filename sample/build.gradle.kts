import de.jensklingenberg.ktorfit.gradle.ErrorCheckingMode

plugins {
    kotlin("multiplatform") version "2.1.10"
    kotlin("plugin.serialization") version "1.9.21"
    id("com.android.library") version "8.5.2" apply false
    id("de.jensklingenberg.ktorfit") version "2.4.0"
    alias(libs.plugins.ksp)
}
ktorfit {
    errorCheckingMode = ErrorCheckingMode.ERROR
}

kotlin {
    jvm()
    
    // Uncomment to enable other targets
    // js(IR) {
    //     browser()
    //     nodejs()
    // }
    // 
    // ios()
    // macosX64()
    // macosArm64()
    
    sourceSets {
        val commonMain by getting {
            dependencies {
                // Local library dependency
                implementation(project(":library"))
                
                // Coroutines
                implementation(libs.kotlinx.coroutines.core)
                
                // Serialization
                implementation(libs.kotlinx.serialization.json)
                
                // Ktor
                implementation(libs.ktor.client.core)
                implementation(libs.ktor.client.logging)
                
                // Ktorfit
                implementation(libs.ktorfit.lib)
            }
        }
        
        val jvmMain by getting {
            dependencies {
                implementation(libs.ktor.client.okhttp)
                implementation(libs.ktorfit.lib)

                // Add SLF4J implementation for logging
                implementation(libs.slf4j.simple)
            }
        }
        
        // Uncomment for other platforms
        // val jsMain by getting {
        //     dependencies {
        //         implementation("io.ktor:ktor-client-js:2.3.6")
        //     }
        // }
        // 
        // val iosMain by getting {
        //     dependencies {
        //         implementation("io.ktor:ktor-client-darwin:2.3.6")
        //     }
        // }
    }
}

// Add JVM-specific configurations
tasks.register<JavaExec>("runJvmApp") {
    group = "run"
    description = "Run the sample app on JVM"
    
    val jvmMain = kotlin.jvm().compilations.getByName("main")
    dependsOn(jvmMain.compileTaskProvider)
    
    classpath(jvmMain.output.allOutputs)
    classpath(configurations.getByName("jvmRuntimeClasspath"))
    mainClass.set("com.example.retrosheet.MainKt")
}
