package name.ulbricht.vco2.patch;

/// A file that does not contain a sound.
public final class PatchFormatException extends Exception {

    private static final long serialVersionUID = 1L;

    /// What is wrong.
    public enum Problem {

        /// The file is something else, or was written by a newer version.
        UNKNOWN_FORMAT,

        /// An entry names neither a control nor an input.
        UNKNOWN_ENTRY,

        /// The value of an entry is impossible.
        INVALID_VALUE
    }

    /// The problem.
    private final Problem problem;

    /// The key of the entry, empty if the problem concerns the whole file.
    private final String entry;

    /// Creates an exception.
    ///
    /// @param problem what is wrong
    /// @param entry   the key of the entry, empty if it concerns the whole file
    PatchFormatException(final Problem problem, final String entry) {
        super(problem + " " + entry);
        this.problem = problem;
        this.entry = entry;
    }

    /// {@return what is wrong}
    public Problem problem() {
        return this.problem;
    }

    /// {@return the key of the entry, empty if the problem concerns the whole file}
    public String entry() {
        return this.entry;
    }
}
