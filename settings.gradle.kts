rootProject.name = "alps-visit"
include(":alps-visit-common")
include(":alps-visit-paper")
include(":alps-visit-velocity")
project(":alps-visit-common").projectDir = file("common")
project(":alps-visit-paper").projectDir = file("paper")
project(":alps-visit-velocity").projectDir = file("velocity")
