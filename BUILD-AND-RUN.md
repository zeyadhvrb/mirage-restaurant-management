# Build and run

Requires JDK 17 or newer. Maven 3.9 or newer is optional.

## With Maven

```
mvn package
java -jar target/RestaurantManagementSystem.jar
```

`mvn package` also runs the shade plugin, which produces the single runnable jar
`target/RestaurantManagementSystem.jar`.

To compile and start in one step during development:

```
mvn compile exec:java
```

## Without Maven

1. Download the two jars the driver needs (versions as declared by `pom.xml`):
   - SQLite JDBC: https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.46.1.0/sqlite-jdbc-3.46.1.0.jar
   - SLF4J API: https://repo1.maven.org/maven2/org/slf4j/slf4j-api/1.7.36/slf4j-api-1.7.36.jar
2. Compile:

```
javac -encoding UTF-8 -d out -cp sqlite-jdbc-3.46.1.0.jar src/main/java/com/restaurant/*.java
```

3. Copy the resources next to the classes (the fonts, logo, sounds and
   `schema.sql` are loaded from the classpath):

```
cp -r src/main/resources/* out/
```

4. Run:

```
java -cp out:sqlite-jdbc-3.46.1.0.jar:slf4j-api-1.7.36.jar com.restaurant.RestaurantApp
```

On Windows use `;` instead of `:` as the classpath separator. The
`SLF4J: Failed to load class "org.slf4j.impl.StaticLoggerBinder"` line that the
driver prints on start is a harmless notice from SLF4J; the application runs
normally.

## First run

The first launch asks for the first administrator: full name, username, and a
password of at least 10 characters. The SQLite database
`restaurant_management.db` is created on first run in the working directory and
keeps all data. The menu items and categories are created by an administrator
from the Menu page.

Optional environment variables:

- `RMS_DB_URL` — a SQLite JDBC URL, for example `jdbc:sqlite:D:/data/rms.db`
- `RMS_TAX_RATE` — a decimal fraction from 0 to 1, for example `0.14` for 14%
