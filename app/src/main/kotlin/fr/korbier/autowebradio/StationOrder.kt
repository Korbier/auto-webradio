package fr.korbier.autowebradio

/** Déplace l'élément d'index [from] à l'index [to] (glisser-déposer, ST-07) sans modifier la liste d'origine. */
fun <T> moveItem(items: List<T>, from: Int, to: Int): List<T> {
    if (from !in items.indices || to !in items.indices || from == to) return items
    return items.toMutableList().apply { add(to, removeAt(from)) }
}
