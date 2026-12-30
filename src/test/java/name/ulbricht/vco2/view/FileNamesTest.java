package name.ulbricht.vco2.view;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FileNamesTest {

    @TempDir
    private Path folder;

    @Test
    void theExtensionIsAddedOnce() throws Exception {
        assertEquals("song.wav", extended("song"));
        assertEquals("song.wav", extended("song.wav"));
        assertEquals("Song.WAV", extended("Song.WAV"));
        assertEquals("song.mp3.wav", extended("song.mp3"));

        // nobody has asked whether to replace this file
        Files.createFile(this.folder.resolve("other.wav"));
        assertEquals("other", extended("other"));
    }

    @Test
    void theNameHasNoExtension() {
        assertEquals("Song", FileNames.plain(this.folder.resolve("Song.VCO2"), ".vco2"));
        assertEquals("Song.wav", FileNames.plain(this.folder.resolve("Song.wav"), ".vco2"));
        assertEquals("x", FileNames.plain(this.folder.resolve("x"), ".vco2"));
    }

    @Test
    void aSuggestionIsAPossibleName() {
        assertEquals("a_b_ c_.wav", FileNames.suggest("a/b: c?", ".wav"));
    }

    private String extended(final String name) {
        return FileNames.extend(this.folder.resolve(name), ".wav").getFileName().toString();
    }
}
