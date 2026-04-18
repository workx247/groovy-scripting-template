# groovy-uberjar

A Groovy script compiled by Maven into a self-contained executable uberjar.

## Project layout

```
groovy-uberjar/
├── pom.xml
└── src/
    └── main/
        └── groovy/
            └── com/example/script
                └── Ls.groovy   <- your Groovy script
```

## Build

```bash
mvn clean package
```

## Run

```bash
java -jar -Dgroovy.grape.enable=false target/groovy-uberjar-1.0-SNAPSHOT-all.jar
```

## How it works

- **`gmavenplus-plugin`** compiles `script.groovy` into a `.class` file.  
  Groovy names the class after the file, so `script.groovy` in package
  `com.example` becomes the class `com.example.script`, which is used as
  `<mainClass>` in the Shade manifest.
- **`maven-shade-plugin`** merges all dependencies (Groovy runtime +
  commons-lang3) into a single jar.  Groovy's extension-module descriptors
  are appended so GDK methods work correctly after shading.
- **`@Grab`** is kept as documentation/intent.  Grape won't resolve JARs
  inside a shaded uberjar, but Groovy silently skips `@Grab` when the class
  is already on the classpath — which it is, because picocli is a
  Maven dependency.

## Adding more libraries

1. Add a `<dependency>` in `pom.xml` with the same coordinates you'd put in `@Grab`.
2. Rebuild with `mvn clean package`.
