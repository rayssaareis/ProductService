# ProductService

ProductService is a Spring Boot backend for product management, developed as a
professional Java backend portfolio project.

## Technology stack

- Java 25
- Spring Boot 4.2.0
- Maven Wrapper 3.10.2
- PostgreSQL
- Spring Data JPA / Hibernate
- Lombok

## Prerequisites

- JDK 25 (Temurin is recommended)
- PowerShell on Windows, or an equivalent shell
- PostgreSQL for running the application and integration tests

Java 25 is the minimum version required by the build. The Maven Enforcer rule
uses the range `[25,)`, so newer compatible JDK versions are also accepted.
Compiling the project only requires a compatible JDK; a running database is not
required for compilation.

## Run with Java 25 on Windows

No permanent Windows environment variable change is required. Configure
`JAVA_HOME` for the current PowerShell session only:

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-25.0.0.36-hotspot"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

Verify which JDK the Maven Wrapper uses:

```powershell
.\mvnw.cmd -version
```

The output must report Java 25. This setting affects only the current terminal
process and its child processes. Do not use `setx` or the Windows System
Properties dialog for project-specific configuration.

If the JDK is installed in a different location, list the available
installations:

```powershell
Get-ChildItem "C:\Program Files\Eclipse Adoptium" -Directory
where.exe java
```

## Build

```powershell
.\mvnw.cmd -B clean compile
```

The Maven Enforcer plugin validates that Maven is running on Java 25 or newer
and fails with an actionable message when it is not.

## Tests

```powershell
.\mvnw.cmd -B test
```

The current test suite includes a Spring context test that requires datasource
configuration. It fails until the persistence configuration is implemented.
Unit and web slice tests will be added incrementally.

## Configuration

No credentials are committed to this repository. Database configuration will
be provided through environment variables or local, gitignored files.
