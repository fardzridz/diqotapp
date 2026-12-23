package id.far.diqot.feature.tasbih

/** Aksi tulis Tasbih Digital yang disediakan lapisan app (repository DataStore). */
class TasbihActions(
    val increment: () -> Unit,
    val undo: () -> Unit,
    val reset: () -> Unit,
    val finish: () -> Unit,
    val setDzikir: (String) -> Unit,
    val setTarget: (Int) -> Unit,
    val deleteHistory: (String) -> Unit,
    val clearHistory: () -> Unit,
)
