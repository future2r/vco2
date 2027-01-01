# VCO₂

A virtual analog synthesizer with a patchable front panel, with Java 27 and JavaFX 27. When a design question is open,
ask instead of guessing.

## Build

- Maven Wrapper on JDK 27 (`JAVA_HOME`); compiling, tests, `exec:exec`, jlink and jpackage use the JDK 27 toolchain from
  `~/.m2/toolchains.xml`.
- `mvnw verify`: compiles with `-Xlint:all -Werror`, runs Checkstyle (also on tests), all tests, and javadoc with
  doclint (every public and protected element needs a complete doc comment).
- `mvnw compile exec:exec` starts the application; `mvnw -Ppackage package` builds `target/image`, `target/dist` and a
  ZIP.
- Project-specific values go into the POM's "Project" properties; all versions are pinned as properties (updates:
  `mvnw versions:display-plugin-updates versions:display-property-updates`).

## Rules

- Never start the application without asking first: it opens a window and plays sound on the user's PC.
- Run `mvnw verify` before every commit and commit only if it passes; then check the diff for leftovers (debug output,
  commented-out code, missing tests).
- Everything is in English: code, identifiers, Javadoc, documentation.
- Documentation describes the current state briefly: no history, no user manual, nothing the code already says.
- Doc comments are Markdown only (`///`, JEP 467), never `/** */`.
- `var` wherever the type stays exactly the same (not with `null`, lambdas, array initializers, widening or boxing).
- `final` on every local variable, pattern variable, parameter and catch parameter that is not reassigned; instance fields always
  with `this.` (Checkstyle enforces both).
- `Main` in the root package only launches `Vco2App`, the JavaFX application class.
- Settings use `java.util.prefs` under `name/ulbricht/vco2`; tests use the in-memory preferences factory.
- Text files follow `.editorconfig`.

## Project specifics

- Only `view` and the root package may use JavaFX.
- The UI is built in FXML where possible, in Java only what is drawn or computed. Colors are defined only in
  `MainView.css`; the instrument is always dark.
- Every text exists in `messages.properties` (English) and `messages_de.properties` (German); `MessagesTest` checks
  the keys. Only the print of the front panel and the names of its controls and jacks (`Control`, `Jack`) are always
  English.
- Tests need neither a display nor an audio device: JavaFX runs headless (`test.jvm.options`).
- UI without a window: `mvnw test -Dtest=MainViewTest -Dscreenshot=docs/screenshot.png` renders the picture of the
  README; render it again after a visible change.
- The 3D landscape cannot be drawn headless in software. `LandscapePaneTest` draws pictures of it without a window if
  `-Dlandscape=target` is set and `test.jvm.options` is given with `-Dprism.order=d3d` instead of `sw`.
- Sounds without a loudspeaker: tests measure what the engine renders (`Player`, `Signal`).
  `mvnw test -Dtest=SamplesTest -Dsamples=target/samples` records every sound of the library as WAV, with a picture of
  its spectrum; look at them after a change to the sound.
- The render thread (`Engine.render` and everything below it) must not allocate memory, lock or wait.
- Icons (PNG/ICO/ICNS) are never edited by hand: change `tools/IconGenerator.java`, run
  `java tools/IconGenerator.java` and commit its output.
