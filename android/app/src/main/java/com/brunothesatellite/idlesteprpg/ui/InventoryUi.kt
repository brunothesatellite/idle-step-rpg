package com.brunothesatellite.idlesteprpg.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.brunothesatellite.idlesteprpg.InventorySection

/**
 * État d'interface partagé entre l'onglet Inventaire du Dashboard et
 * l'écran plein écran Inventaire : agrandir ou réduire conserve la même
 * section, le même tri, les mêmes filtres et le même état du coffre.
 *
 * La position de défilement reste locale à chaque surface.
 */
@Stable
class InventoryUiState(
    section: InventorySection = InventorySection.Equipment,
    sort: String = "score",
    slotFilter: String = "all",
    rarityFilter: String = "all",
    setFilter: String = "all",
    fusionOnly: Boolean = false,
    stashOpen: Boolean = false
) {
    var section by mutableStateOf(section)
    var sort by mutableStateOf(sort)
    var slotFilter by mutableStateOf(slotFilter)
    var rarityFilter by mutableStateOf(rarityFilter)
    var setFilter by mutableStateOf(setFilter)
    var fusionOnly by mutableStateOf(fusionOnly)
    var stashOpen by mutableStateOf(stashOpen)

    fun resetFilters() {
        slotFilter = "all"
        rarityFilter = "all"
        setFilter = "all"
        fusionOnly = false
    }

    companion object {
        val Saver: Saver<InventoryUiState, Any> = listSaver(
            save = {
                listOf(
                    it.section.name,
                    it.sort,
                    it.slotFilter,
                    it.rarityFilter,
                    it.setFilter,
                    it.fusionOnly,
                    it.stashOpen
                )
            },
            restore = { values ->
                InventoryUiState(
                    section = runCatching {
                        InventorySection.valueOf(values[0] as String)
                    }.getOrDefault(InventorySection.Equipment),
                    sort = values[1] as String,
                    slotFilter = values[2] as String,
                    rarityFilter = values[3] as String,
                    setFilter = values[4] as String,
                    fusionOnly = values[5] as Boolean,
                    stashOpen = values[6] as Boolean
                )
            }
        )
    }
}

@Composable
fun rememberInventoryUiState(): InventoryUiState =
    rememberSaveable(saver = InventoryUiState.Saver) { InventoryUiState() }
