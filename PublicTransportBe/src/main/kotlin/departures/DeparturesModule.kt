package departures

import dagger.Binds
import dagger.Module

@Module
abstract class DeparturesModule {

    @Binds
    abstract fun bind(loader: DepartureDataLoaderImpl): DepartureDataLoader?
}