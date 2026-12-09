package re.ekho.gaming.jungleblast.engine

data class BlockShapeDef(
    val id: String,
    val cells: List<Pair<Int, Int>>,
    val weight: Int = 10
) {
    val width: Int = (cells.maxOfOrNull { it.first } ?: 0) + 1
    val height: Int = (cells.maxOfOrNull { it.second } ?: 0) + 1
}

object BlockShapes {
    val catalog: List<BlockShapeDef> = listOf(
        // Singles & Lines
        BlockShapeDef("dot_1x1", listOf(0 to 0), weight = 8),
        BlockShapeDef("h_1x2", listOf(0 to 0, 1 to 0), weight = 12),
        BlockShapeDef("v_2x1", listOf(0 to 0, 0 to 1), weight = 12),
        BlockShapeDef("h_1x3", listOf(0 to 0, 1 to 0, 2 to 0), weight = 14),
        BlockShapeDef("v_3x1", listOf(0 to 0, 0 to 1, 0 to 2), weight = 14),
        BlockShapeDef("h_1x4", listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0), weight = 10),
        BlockShapeDef("v_4x1", listOf(0 to 0, 0 to 1, 0 to 2, 0 to 3), weight = 10),
        BlockShapeDef("h_1x5", listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0, 4 to 0), weight = 6),
        BlockShapeDef("v_5x1", listOf(0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4), weight = 6),

        // Squares & Rectangles
        BlockShapeDef("sq_2x2", listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1), weight = 15),
        BlockShapeDef("rect_3x2", listOf(0 to 0, 1 to 0, 2 to 0, 0 to 1, 1 to 1, 2 to 1), weight = 6),
        BlockShapeDef("rect_2x3", listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1, 0 to 2, 1 to 2), weight = 6),
        BlockShapeDef("sq_3x3", listOf(0 to 0, 1 to 0, 2 to 0, 0 to 1, 1 to 1, 2 to 1, 0 to 2, 1 to 2, 2 to 2), weight = 5),

        // Mini L corners (3 blocks)
        BlockShapeDef("l2_tl", listOf(0 to 0, 1 to 0, 0 to 1), weight = 10),
        BlockShapeDef("l2_tr", listOf(0 to 0, 1 to 0, 1 to 1), weight = 10),
        BlockShapeDef("l2_bl", listOf(0 to 0, 0 to 1, 1 to 1), weight = 10),
        BlockShapeDef("l2_br", listOf(1 to 0, 0 to 1, 1 to 1), weight = 10),

        // Big L shapes (5 blocks, 3x3 corner)
        BlockShapeDef("l3_tl", listOf(0 to 0, 1 to 0, 2 to 0, 0 to 1, 0 to 2), weight = 6),
        BlockShapeDef("l3_tr", listOf(0 to 0, 1 to 0, 2 to 0, 2 to 1, 2 to 2), weight = 6),
        BlockShapeDef("l3_bl", listOf(0 to 0, 0 to 1, 0 to 2, 1 to 2, 2 to 2), weight = 6),
        BlockShapeDef("l3_br", listOf(2 to 0, 2 to 1, 0 to 2, 1 to 2, 2 to 2), weight = 6),

        // Compact T / S / Z
        BlockShapeDef("t_up", listOf(1 to 0, 0 to 1, 1 to 1, 2 to 1), weight = 9),
        BlockShapeDef("t_down", listOf(0 to 0, 1 to 0, 2 to 0, 1 to 1), weight = 9),
        BlockShapeDef("s_h", listOf(1 to 0, 2 to 0, 0 to 1, 1 to 1), weight = 7),
        BlockShapeDef("z_h", listOf(0 to 0, 1 to 0, 1 to 1, 2 to 1), weight = 7)
    )

    private val byIdMap: Map<String, BlockShapeDef> = catalog.associateBy { it.id }

    fun byId(id: String): BlockShapeDef? = byIdMap[id]
}
