buildscript {
  dependencies {
    constraints {
      // Patch vulnerable transitive buildscript dependencies pulled in by AGP 9.5.3.
      // These are build-time only (not packaged into the APK).
      classpath("com.google.guava:guava:33.7.2-jre") {
        because("Fixes GHSA-xxph-c9ww-hj94 (high)")
      }
      classpath("org.apache.commons:commons-lang3:3.18.0") {
        because("Fixes GHSA-j288-q9x7-2f5v (moderate)")
      }
      classpath("org.apache.httpcomponents:httpclient:4.5.14") {
        because("Fixes GHSA-7r82-7xv7-xcpj (moderate)")
      }
      classpath("org.apache.httpcomponents:httpmime:4.5.14") {
        because("Aligns with httpclient 4.5.14 so 4.5.6 is not pulled transitively")
      }
      classpath("org.bitbucket.b_c:jose4j:0.9.6") {
        because("Fixes GHSA-3677-xxcr-wjqv (high)")
      }
      classpath("org.bouncycastle:bcprov-jdk18on:1.85") {
        because("Fixes GHSA-9pwp-9qqc-pr26 (critical), GHSA-cggx-vw4r-j93f (high), GHSA-qp49-qgx5-5m26 (high)")
      }
      classpath("org.bouncycastle:bcpkix-jdk18on:1.85") {
        because("Fixes GHSA-wg6q-6289-32hp (moderate) and stays aligned with bcprov-jdk18on")
      }
      classpath("org.bouncycastle:bcutil-jdk18on:1.85") {
        because("Stays aligned with bcprov-jdk18on / bcpkix-jdk18on 1.85")
      }
      classpath("org.jdom:jdom2:2.0.6.1") {
        because("Fixes GHSA-2363-cqg2-863c (high)")
      }
    }
  }
}

plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.compose.compiler) apply false
}
