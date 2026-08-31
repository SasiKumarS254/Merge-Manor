package com.mergemanor.util;

import javax.sound.midi.*;
import java.util.prefs.Preferences;

public final class SoundManager {
    private static SoundManager instance;

    private Synthesizer synth;
    private MidiChannel[] channels;
    private boolean midiAvailable = false;

    private volatile boolean musicEnabled = true;
    private volatile boolean soundEnabled = true;
    private volatile int musicVolume = 80;
    private volatile int soundVolume = 80;

    private Thread musicThread;
    private volatile boolean musicRunning = false;

    private SoundManager() {
        loadSettings();
        initMidi();
    }

    public static synchronized SoundManager getInstance() {
        if (instance == null) {
            instance = new SoundManager();
        }
        return instance;
    }

    private void loadSettings() {
        Preferences prefs = Preferences.userNodeForPackage(SoundManager.class);
        this.musicEnabled = prefs.getBoolean("musicEnabled", true);
        this.soundEnabled = prefs.getBoolean("soundEnabled", true);
        this.musicVolume = prefs.getInt("musicVolume", 80);
        this.soundVolume = prefs.getInt("soundVolume", 80);
    }

    private void saveSettings() {
        Preferences prefs = Preferences.userNodeForPackage(SoundManager.class);
        prefs.putBoolean("musicEnabled", musicEnabled);
        prefs.putBoolean("soundEnabled", soundEnabled);
        prefs.putInt("musicVolume", musicVolume);
        prefs.putInt("soundVolume", soundVolume);
    }

    private void initMidi() {
        try {
            synth = MidiSystem.getSynthesizer();
            synth.open();
            channels = synth.getChannels();
            midiAvailable = (channels != null && channels.length > 0);
        } catch (MidiUnavailableException e) {
            System.err.println("MIDI Synthesizer unavailable: " + e.getMessage());
            midiAvailable = false;
        }
    }

    public synchronized void startMusic() {
        if (musicRunning) return;
        musicRunning = true;
        musicThread = new Thread(this::playMusicLoop, "Manor-Music-Loop");
        musicThread.setDaemon(true);
        musicThread.start();
    }

    public synchronized void stopMusic() {
        musicRunning = false;
        if (musicThread != null) {
            musicThread.interrupt();
            musicThread = null;
        }
    }

    private void playMusicLoop() {
        if (!midiAvailable) return;

        try {
            channels[0].programChange(73); // Flute (Melody)
            channels[1].programChange(48); // String Ensemble 1 (Backing Pad)
            channels[2].programChange(24); // Acoustic Guitar (Nylon) (Arpeggios)
        } catch (Exception e) {
            // ignore instrument change errors
        }

        // 8-chord progression: Cmaj7 -> G/B -> Am7 -> Em7 -> Fmaj7 -> C/E -> Dm7 -> G7
        int[][] progression = {
            {48, 60, 64, 67}, // Cmaj7 (Bass, Root, 3rd, 5th)
            {47, 59, 62, 67}, // G/B
            {45, 57, 60, 64}, // Am7
            {40, 52, 55, 59}, // Em7
            {41, 53, 57, 60}, // Fmaj7
            {40, 52, 55, 60}, // C/E
            {38, 50, 53, 57}, // Dm7
            {43, 55, 59, 62}  // G7
        };

        // Melody notes (32 beats loop)
        int[] melody = {
            72, 74, 76, 79,  76, 0,  74, 72,
            74, 76, 79, 81,  79, 0,  76, 74,
            76, 79, 81, 84,  81, 79, 76, 74,
            72, 76, 79, 72,  72, 0,  0,  0
        };

        int beat = 0;

        while (musicRunning) {
            try {
                if (!musicEnabled || musicVolume <= 0) {
                    if (channels != null) {
                        try {
                            channels[0].allNotesOff();
                            channels[1].allNotesOff();
                            channels[2].allNotesOff();
                        } catch (Exception ex) {}
                    }
                    Thread.sleep(1000);
                    continue;
                }

                int midiVol = (int) (musicVolume * 1.27);
                channels[0].controlChange(7, (int)(midiVol * 0.65)); // Flute melody volume
                channels[1].controlChange(7, (int)(midiVol * 0.40)); // Strings pad volume
                channels[2].controlChange(7, (int)(midiVol * 0.55)); // Guitar volume

                int chordIdx = (beat / 4) % progression.length;
                int[] chord = progression[chordIdx];

                // 1. Play sustained string pad and bass on beat 0 of the chord
                if (beat % 4 == 0) {
                    // Turn off previous chord
                    int prevChordIdx = (chordIdx - 1 + progression.length) % progression.length;
                    int[] prevChord = progression[prevChordIdx];
                    channels[1].noteOff(prevChord[0]);
                    channels[1].noteOff(prevChord[1]);
                    channels[1].noteOff(prevChord[2]);
                    channels[1].noteOff(prevChord[3]);

                    // Turn on new chord
                    channels[1].noteOn(chord[0], 50); // Bass
                    channels[1].noteOn(chord[1], 45); // Root
                    channels[1].noteOn(chord[2], 45); // 3rd
                    channels[1].noteOn(chord[3], 45); // 5th
                }

                // 2. Play Nylon Guitar arpeggio notes on beat subdivisions
                int arpNote = chord[beat % 4];
                channels[2].noteOn(arpNote + 12, 55);

                // 3. Play Flute melody note
                int melNote = melody[beat % melody.length];
                if (melNote != 0) {
                    channels[0].noteOn(melNote, 60);
                }

                // Sleep for a relaxing tempo
                Thread.sleep(450);

                // Turn off arpeggio and melody notes to avoid bleeding
                channels[2].noteOff(arpNote + 12);
                if (melNote != 0) {
                    channels[0].noteOff(melNote);
                }

                beat++;
            } catch (InterruptedException e) {
                break;
            } catch (Exception e) {
                // ignore
            }
        }

        // Clean up all notes on exit
        if (channels != null) {
            try {
                channels[0].allNotesOff();
                channels[1].allNotesOff();
                channels[2].allNotesOff();
            } catch (Exception e) {}
        }
    }

    public void playSFX(int instrument, int[] notes, int delayMs, int durationMs) {
        if (!soundEnabled || soundVolume <= 0 || !midiAvailable) return;
        new Thread(() -> {
            try {
                channels[2].programChange(instrument);
                channels[2].controlChange(7, (int) (soundVolume * 1.27));

                for (int note : notes) {
                    channels[2].noteOn(note, 85);
                    if (delayMs > 0) {
                        Thread.sleep(delayMs);
                    }
                }
                Thread.sleep(durationMs);
                for (int note : notes) {
                    channels[2].noteOff(note);
                }
            } catch (Exception e) {
                // ignore
            }
        }, "SFX-Thread").start();
    }

    public void playClick() {
        playSFX(115, new int[]{76}, 0, 80);
    }

    public void playDrag() {
        playSFX(115, new int[]{70}, 0, 40);
    }

    public void playDrop() {
        playSFX(115, new int[]{64}, 0, 70);
    }

    public void playMerge() {
        playSFX(8, new int[]{72, 76, 79, 84}, 50, 200);
    }

    public void playInvalid() {
        playSFX(0, new int[]{40, 41}, 0, 250);
    }

    public void playHint() {
        playSFX(9, new int[]{84, 79, 76}, 70, 250);
    }

    public void playVictory() {
        playSFX(62, new int[]{72, 76, 79, 84}, 60, 250);
        try {
            Thread.sleep(300);
        } catch (InterruptedException e) {
            return;
        }
        playSFX(62, new int[]{72, 76, 79, 84, 88}, 0, 500);
    }

    public boolean isMusicEnabled() { return musicEnabled; }
    public void setMusicEnabled(boolean enabled) {
        this.musicEnabled = enabled;
        saveSettings();
        if (!enabled && channels != null) {
            try {
                channels[0].allNotesOff();
                channels[1].allNotesOff();
            } catch (Exception e) {}
        }
    }

    public boolean isSoundEnabled() { return soundEnabled; }
    public void setSoundEnabled(boolean enabled) {
        this.soundEnabled = enabled;
        saveSettings();
    }

    public int getMusicVolume() { return musicVolume; }
    public void setMusicVolume(int volume) {
        this.musicVolume = volume;
        saveSettings();
        if (volume <= 0 && channels != null) {
            try {
                channels[0].allNotesOff();
                channels[1].allNotesOff();
            } catch (Exception e) {}
        }
    }

    public int getSoundVolume() { return soundVolume; }
    public void setSoundVolume(int volume) {
        this.soundVolume = volume;
        saveSettings();
    }
}
