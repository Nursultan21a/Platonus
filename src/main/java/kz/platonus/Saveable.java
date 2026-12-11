package kz.platonus;

import java.io.IOException;

public interface Saveable {
    void save(Transcript transcript) throws IOException;
}
