package com.lilasoft.camelmusic.processor;

import com.illposed.osc.OSCMessage;
import com.illposed.osc.transport.OSCPortOut;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;

import java.time.Duration;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SuperColliderSequenceProcessor implements Processor {

    private static final int DEFAULT_VELOCITY = 80;
    private static final int DEFAULT_BPM = 120;      // Default BPM if none provided
    private static final int DEFAULT_OCTAVE = 4;       // Used when no octave is provided

    // The OSC sender that will connect to SuperCollider's scsynth on localhost
    private OSCPortOut oscPort;
    
    private String synthName;

    private static final AtomicInteger nextNodeId = new AtomicInteger(1000);
    
    /**
     * Entry point method used by Camel.
     * Reads Exchange properties:
     *   - "noteSequence": a string like "cis4 ges4 bes4 c5" (whitespaces optional)
     *   - "bpm": a string representing the BPM.
     * Then it calls processNoteSequence.
     */
    @Override
    public void process(Exchange exchange) throws Exception {
        String noteSequence = exchange.getProperty("noteSequence", String.class);
        String bpmStr = exchange.getProperty("bpm", String.class);
        synthName = exchange.getProperty("synthName", String.class);
        oscPort = exchange.getProperty("sc-"+synthName, OSCPortOut.class);
        if(oscPort==null){
            throw new Exception("No OSC port found in exchange!");
        }
        if (noteSequence == null || noteSequence.trim().isEmpty()) {
            System.out.println("No note sequence provided.");
            return;
        }
        if (bpmStr == null || bpmStr.trim().isEmpty()) {
            bpmStr = String.valueOf(DEFAULT_BPM);
        }
        
        processNoteSequence(noteSequence, bpmStr);
    }

    /**
     * Parses the note sequence string and sends OSC messages to SuperCollider.
     * The BPM value is used to calculate the duration of a quarter note.
     *
     * OSC Message:
     *   We send a "/s_new" message to the server with:
     *     - SynthDef name: "default" (this synth should be pre-loaded in SuperCollider)
     *     - A unique node ID (here, we use a simple id based on the current time)
     *     - An add action (1 for "add to head")
     *     - Target node id (0 for the root)
     *     - Control arguments ("freq", frequency, "amp", amplitude)
     *
     * For each note in the sequence, a frequency is computed (from the MIDI note)
     * and a default amplitude is used (based on DEFAULT_VELOCITY).
     *
     * @param noteSequence the note sequence string.
     * @param bpmStr BPM provided as a String.
     * @throws Exception if sending OSC messages fails.
     */
    public void processNoteSequence(String noteSequence, String bpmStr) throws Exception {
        int bpm;
        try {
            bpm = Integer.parseInt(bpmStr);
        } catch (NumberFormatException e) {
            System.out.println("Invalid BPM provided; using default BPM of " + DEFAULT_BPM);
            bpm = DEFAULT_BPM;
        }
        
        // Duration of a quarter note (in nanoseconds) computed from BPM.
        long quarterNoteDurationNanos = (60000L * 1_000_000L) / bpm;
        Duration duration = Duration.ofNanos(quarterNoteDurationNanos);

        // Remove all whitespace from the note sequence.
        noteSequence = noteSequence.replaceAll("\\s+", "");

        // Regex pattern: matches tokens such as "cis4", "ges4", "bes4", "c5"
        Pattern pattern = Pattern.compile("([cdefgabk](?:is|es)?\\d+)", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(noteSequence);

        boolean started = false;
        while (matcher.find()) {
            String token = matcher.group(1);
            int midiNote = parseMidiNote(token);
            System.out.println("Playing token: " + token + ", MIDI note: " + midiNote);

            // Convert MIDI note to frequency using the common formula.
            float freq = (float) (440.0 * Math.pow(2, (midiNote - 69) / 12.0));
            // Use default velocity to calculate amplitude.
            float amp = DEFAULT_VELOCITY / 127.0f;
            
            float decay = (float) 1.0;
            // Create a node ID based on current time (for uniqueness).
            int nodeId = nextNodeId.incrementAndGet();

            // Build the OSC message for "/s_new". The arguments are:
            // [ "default", nodeId, addAction, targetNode, "freq", freq, "amp", amp ]
            OSCMessage msg = new OSCMessage(
                    "/s_new",
                    Arrays.asList(
                            synthName, // the SynthDef name (must match one loaded on the server)
                            nodeId,    // node ID
                            1,         // add action (1 = add to head)
                            0,         // target node id (root)
                            "freq", freq,
                            "amp", amp
                    )
            );

            // Insert a pause between consecutive notes.
            if (started) {
                Thread.sleep(duration.toMillis());
            } else {
                started = true;
            }
            // Send the OSC message to the SuperCollider server.
            synchronized (oscPort) {
                if(!token.startsWith("k")){  
                    oscPort.send(msg);
                } 
            }
        }
        Thread.sleep(duration);
    }

    /**
     * Converts a note token (e.g. "cis4", "ges4", "bes4", "c5") to a MIDI note number.
     *
     * Note token format:
     *   - Base note: one letter (c, d, e, f, g, a, b)
     *   - Optional accidental: "is" for sharp, "es" for flat.
     *   - Octave: one or more digits.
     *
     * For a natural note at octave 4, the mapping is:
     *   C4 = 60, D4 = 62, E4 = 64, F4 = 65, G4 = 67, A4 = 69, B4 = 71.
     *
     * Sharps add one semitone; flats subtract one.
     *
     * @param token the note token string.
     * @return the corresponding MIDI note number.
     */
    private int parseMidiNote(String token) {
        int firstDigitIndex = -1;
        for (int i = 0; i < token.length(); i++) {
            if (Character.isDigit(token.charAt(i))) {
                firstDigitIndex = i;
                break;
            }
        }
        if (firstDigitIndex == -1) {
            return 60; // fallback to C4 if no octave is provided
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
        if (accidental.equals("is")) {
            baseMidi += 1;
        } else if (accidental.equals("es")) {
            baseMidi -= 1;
        }
        // Adjust for octave (each octave step is 12 semitones)
        return baseMidi + (octave - DEFAULT_OCTAVE) * 12;
    }
}

