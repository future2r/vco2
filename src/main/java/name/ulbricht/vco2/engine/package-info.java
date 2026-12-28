/// The instrument itself: it wires the building blocks as the patch says and plays them on the audio output.
///
/// The render thread allocates no memory, takes no lock and never waits, except for the audio output: a stalled render
/// thread is immediately heard as a dropout. Other threads reach it only through volatile values and [EventQueue].
package name.ulbricht.vco2.engine;
