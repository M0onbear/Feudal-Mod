# Feudal Realms (Fabric, Minecraft 1.20.1)

Milestone 1: procedural feudal territory system.

- `territory/` is plain Java (no Minecraft imports): nested Voronoi hierarchy
  Barony (~600) < County (~2000) < Duchy (~6000) < Kingdom (~20000), derived purely
  from the world seed, so worldgen can query it from any chunk.
- `/realm here` and `/realm at <x> <z>` print the chain of lords.
- Players get an action bar message on entering a new barony, and a chat summary
  when the county changes.

## Build
Run `gradle wrapper` once (or copy a wrapper from the Fabric example mod), then:

    ./gradlew build        # jar in build/libs
    ./gradlew runClient    # test in a dev client

Next milestones: disable vanilla villages, settlement placement from barony seats,
village/town/castle/castle town generators, biome palettes.
