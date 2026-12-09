package za.co.hbit.speeddeck.location

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow

/** A scripted drive for tests. */
class FakeLocationSource(private val script: List<Fix>) : LocationSource {
    override fun fixes(): Flow<Fix> = script.asFlow()
}
