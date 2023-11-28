package departures

import se.locutus.proto.Ng
import java.util.function.Predicate

class FilterPredicate(filter : Ng.StopDataRequest) : Predicate<SingleDepartureData> {

    private val allowedSet : Set<String>
    private val lineIdDirection : Map<Int, Set<Int>>

    init {
        val setBuilder = mutableSetOf<String>()
        for (dep in filter.departuresFilter.departuresList) {
            setBuilder.add(dep)
        }
        allowedSet = setBuilder

        val mapBuilder = mutableMapOf<Int, MutableSet<Int>>()
        for (lineFilter in filter.lineFilterList) {
            val legacyMetros = extraSlGroupOfLineSelectors[lineFilter.groupOfLineId]
            if (legacyMetros != null) {
                for (legacyLine in legacyMetros) {
                    val lineId = legacyLine.hashCode()
                    if (!mapBuilder.containsKey(lineId)) {
                        mapBuilder[lineId] = mutableSetOf()
                    }
                    mapBuilder[lineId]!!.add(lineFilter.directionId)
                }
            }
            if (!mapBuilder.containsKey(lineFilter.groupOfLineId)) {
                mapBuilder[lineFilter.groupOfLineId] = mutableSetOf()
            }
            mapBuilder[lineFilter.groupOfLineId]!!.add(lineFilter.directionId)
        }
        lineIdDirection = mapBuilder
    }

    override fun test(t: SingleDepartureData): Boolean {
        if (allowedSet.contains(t.getCanonicalName())) {
            return true
        }

        if (lineIdDirection[t.getLineId()]?.contains(t.getDirectionId()) == true) {
            return true
        }
        return false
    }

    fun isInitialized() : Boolean {
        return allowedSet.isNotEmpty() || lineIdDirection.isNotEmpty()
    }
}