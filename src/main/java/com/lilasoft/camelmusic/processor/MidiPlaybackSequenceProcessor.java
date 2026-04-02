/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.lilasoft.camelmusic.processor;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.apache.camel.Exchange;

import javax.sound.midi.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.camel.Processor;

public class MidiPlaybackSequenceProcessor implements Processor{

    private static final int DEFAULT_VELOCITY = 100;
    private static final int DEFAULT_BPM = 120;      // Default BPM if none provided
    private static final int DEFAULT_OCTAVE = 4;       // Used when no octave is provided

    /**
     * Entry point method used by Camel. It reads two Exchange properties:
     *   - "noteSequence": a string in a format like "cis4 ges4 bes4 c5" or "cis4ges4b4c5" (whitespaces optional)
     *   - "bpm": a string representing the Beats Per Minute value.
     * This method then delegates to processNoteSequence.
     */
    @Override
    public void process(Exchange exchange) throws Exception {
        String noteSequence = exchange.getProperty("noteSequence", String.class);
        String bpmStr = exchange.getProperty("bpm", String.class);

        if (noteSequence == null || noteSequence.trim().isEmpty()) {
            System.out.println("No note sequence provided.");
            return;
        }
        if (bpmStr == null || bpmStr.trim().isEmpty()) {
            bpmStr = String.valueOf(DEFAULT_BPM);
        }
        Synthesizer synthesizer = exchange.getProperty("synth", Synthesizer.class);
        if(synthesizer==null){
            throw new Exception("Synthesizer not found in exchange.");
        }
        processNoteSequence(synthesizer, noteSequence, bpmStr);
    }

    /**
     * Parses the note sequence string and plays the corresponding MIDI notes.
     * Each note's duration is computed from the supplied BPM value, assuming a quarter note.
     *
     * Accepted note formats include tokens like: "cis4", "ges4", "bes4", "c5", "cis4ges4b4c5" (whitespaces optional).
     *
     * Note conventions:
     *   - "cis" means C sharp (C + 1 semitone).
     *   - "ges" means G flat (or G - 1 semitone).
     *   - "bes" means B flat.
     *   - A plain letter (c, d, e, f, g, a, b) means a natural note.
     *   - The following digit(s) indicate the octave.
     *
     * The BPM (beats per minute) is used to calculate the duration of a quarter note,
     * which is 60000 divided by BPM.
     *
     * @param noteSequence the note sequence string.
     * @param bpmStr BPM provided as a String.
     * @throws Exception if MIDI playback fails.
     */
    public void processNoteSequence(Synthesizer synthesizer, String noteSequence, String bpmStr) throws Exception {
        int bpm;
        try {
            bpm = Integer.parseInt(bpmStr);
        } catch (NumberFormatException e) {
            System.out.println("Invalid BPM provided; using default BPM of " + DEFAULT_BPM);
            bpm = DEFAULT_BPM;
        }
        
        long quarterNoteDurationNanos = (60000L * 1_000_000L) / bpm;
        
        Duration duration = Duration.ofNanos(quarterNoteDurationNanos);
        
        // Remove all whitespace from the note sequence for easier token processing.
        noteSequence = noteSequence.replaceAll("\\s+", "");

        // Regex pattern to match individual note tokens:
        // Each token starts with one letter (c, d, e, f, g, a, b; case-insensitive),
        // followed optionally by "is" (sharp) or "es" (flat), then one or more digits (the octave).
        Pattern pattern = Pattern.compile("([cdefgabk](?:is|es)?\\d+)", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(noteSequence);

        MidiChannel[] channels = synthesizer.getChannels();
        
        int channel = 0;
        boolean started = false;
        while (matcher.find()) {
            String token = matcher.group(1);
            int midiNote = parseMidiNote(token);
            System.out.println("Playing token: " + token + ", MIDI note: " + midiNote);
            if(started){
                Thread.sleep(duration);
            } else {
                started = true;
            }
            channels[channel].programChange(2);
            if(token.startsWith("k")){
                channels[channel].noteOn(midiNote, 0);
            } else {
                channels[channel].noteOn(midiNote, DEFAULT_VELOCITY);
            }
            
//            channels[channel].noteOff(midiNote);
//            // A brief pause between notes (optional).
//            Thread.sleep(50);
        }
//        synth.close();
        Thread.sleep(duration);
    }

    /**
     * Converts a note token (e.g. "cis4", "ges4", "bes4", "c5") to a MIDI note number.
     * <p>
     * Token format:
     *   - Base note: one letter (c, d, e, f, g, a, b)
     *   - Optional accidental: "is" for sharp, "es" for flat.
     *   - Octave: one or more digits.
     * <p>
     * For natural notes in octave 4, we use the mapping:
     *   C4 = 60, D4 = 62, E4 = 64, F4 = 65, G4 = 67, A4 = 69, B4 = 71.
     * Sharps add 1 semitone, flats subtract 1 semitone.
     *
     * @param token the note token string.
     * @return the corresponding MIDI note number.
     */
    private int parseMidiNote(String token) {
        // Find the first digit to separate the note (and accidental) from the octave.
        int firstDigitIndex = -1;
        for (int i = 0; i < token.length(); i++) {
            if (Character.isDigit(token.charAt(i))) {
                firstDigitIndex = i;
                break;
            }
        }
        if (firstDigitIndex == -1) {
            return 60; // fallback to C4 if no octave is present.
        }
        String notePart = token.substring(0, firstDigitIndex).toLowerCase();
        String octavePart = token.substring(firstDigitIndex);
        int octave;
        try {
            octave = Integer.parseInt(octavePart);
        } catch (NumberFormatException e) {
            octave = DEFAULT_OCTAVE;
        }
        char baseNote = notePart.charAt(0);
        String accidental = "";
        if (notePart.length() > 1) {
            accidental = notePart.substring(1);
        }

        int baseMidi;
        switch (baseNote) {
            case 'c': baseMidi = 60; break;
            case 'd': baseMidi = 62; break;
            case 'e': baseMidi = 64; break;
            case 'f': baseMidi = 65; break;
            case 'g': baseMidi = 67; break;
            case 'a': baseMidi = 69; break;
            case 'b': baseMidi = 71; break;
            default: baseMidi = 60;
        }
        // Apply accidentals.
        if (accidental.equals("is")) {
            baseMidi += 1;
        } else if (accidental.equals("es")) {
            baseMidi -= 1;
        }
        // Adjust for the specified octave (each octave represents a shift of 12 semitones relative to octave 4).
        return baseMidi + (octave - DEFAULT_OCTAVE) * 12;
    }
}
