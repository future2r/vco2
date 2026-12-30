# VCO₂

A virtual analog synthesizer with Java 27 and JavaFX 27: three oscillators, filter, envelopes and a front panel to patch
with cables, in the style of the semi-modular instruments of the 1970s, with a string machine, effects and a sequencer.
Four of these devices and a rhythm unit play together as a piece, which can be recorded. A library holds starting points
for the sounds of the albums "Oxygène" and "Equinoxe" by Jean-Michel Jarre and of other well-known tracks. VCO₂ is not
connected with any of the artists or manufacturers.

![VCO₂: the main window](docs/screenshot.png)

## Requirements

JDK 27 as `JAVA_HOME` (Maven runs on it) and as a toolchain in `~/.m2/toolchains.xml` (compiling, tests, running and
packaging use it).

## Build and run

| Command (`mvnw.cmd` on Windows) | Result |
|---|---|
| `./mvnw verify` | Compiles (warnings are errors), Checkstyle, tests, Javadoc check |
| `./mvnw compile exec:exec` | Starts the application |
| `./mvnw -Ppackage package` | Runtime image (`target/image`), application folder (`target/dist/VCO2`) and its ZIP |

## Releases

A release is a commit with the version without `-SNAPSHOT` and a tag `vX.Y.Z`. To release `1.0.0` from an up-to-date
`main` without local changes (`app.version` in `pom.xml` already `1.0.0`; the quotes are for PowerShell):

```
./mvnw versions:set "-DnewVersion=1.0.0" "-DgenerateBackupPoms=false"
./mvnw verify
git commit -am "Release 1.0.0"
git tag v1.0.0
./mvnw versions:set "-DnewVersion=1.0.1-SNAPSHOT" "-DgenerateBackupPoms=false"
./mvnw versions:set-property "-Dproperty=app.version" "-DnewVersion=1.0.1" "-DgenerateBackupPoms=false"
./mvnw verify
git commit -am "Start development of 1.0.1"
git push origin main v1.0.0
```

The tag starts `release.yml`, which builds, tests and publishes a GitHub release with ZIPs for Windows and Linux (x64).
If it fails because of the code, fix it and release the next version instead of moving the tag.

## License

[MIT License](LICENSE)
