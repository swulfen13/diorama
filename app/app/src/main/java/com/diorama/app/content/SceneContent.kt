package com.diorama.app.content

/** One object shown in the scene, together with where it comes from. */
data class SceneSource(
    val title: String,
    val origin: String,
    val assetPath: String,
)

/** Window container IDs. "Main" must match pico.spatial.windowcontainer.id in the manifest. */
object WindowIds {
    const val MAIN = "Main"
    const val SOURCES = "Sources"
    const val DIORAMA = "Diorama"
}

/** What the current scene contains: a base plate generated in code and the template model. */
object SceneContent {
    val model = SceneSource(
        title = "Sample model",
        origin = "PICO Spatial SDK planar template asset",
        assetPath = "box.usdz",
    )

    val base = SceneSource(
        title = "Diorama base",
        origin = "Generated in code (box mesh, 30 x 30 cm before fitting)",
        assetPath = "procedural",
    )

    val sources: List<SceneSource> = listOf(base, model)
}
