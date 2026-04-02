package com.lilasoft.camelmusic.processor;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;

import javax.sound.midi.*;
import java.util.Random;

public class RandomNoteGeneratorProcessor implements Processor {
    
    private static final int DEFAULT_VELOCITY = 100;
    private static final int DEFAULT_NOTE_COUNT = 10;
    private static final int DEFAULT_BPM = 120;
    // Define a range of MIDI notes (e.g. from C3 to C6)
    private static final int LOWER_NOTE = 48;   // Approximately C3
    private static final int UPPER_NOTE = 84;   // Approximately C6
    private int channel;
    @Override
    public void process(Exchange exchange) throws Exception {
        
        // Retrieve the "noteNumber" property: number of random notes to generate.
        int noteCount;
        try {
            Object noteNumberProp = exchange.getProperty("noteNumber");
            if (noteNumberProp == null) {
                noteCount = DEFAULT_NOTE_COUNT;
            } else {
                noteCount = Integer.parseInt(noteNumberProp.toString());
            }
        } catch (NumberFormatException e) {
            noteCount = DEFAULT_NOTE_COUNT;
        }
        
        // Retrieve the "bpm" property.
        int bpm;
        try {
            Object bpmProp = exchange.getProperty("bpm");
            if (bpmProp == null) {
                bpm = DEFAULT_BPM;
            } else {
                bpm = Integer.parseInt(bpmProp.toString());
            }
        } catch (NumberFormatException e) {
            bpm = DEFAULT_BPM;
        }
        
        // Calculate note duration (quarter note) in milliseconds.
        long noteDuration = 60000L / bpm;
        System.out.println("Using BPM: " + bpm + " which gives a note duration of " + noteDuration + " ms");
        
        // Open the MIDI synthesizer.
        Synthesizer synth = exchange.getProperty("synth", Synthesizer.class);
        if(synth==null){
            throw new Exception("Synth not found in exchange.");
        }
        if(!synth.isOpen()){
            synth.open();
        }
        // Load the default soundbank if available.
        Soundbank sb = synth.getDefaultSoundbank();
        if (sb != null) {
            synth.loadAllInstruments(sb);
        }
        MidiChannel[] channels = synth.getChannels();
        int channel = 0; // Use channel 0 (or change as needed)
        
        Random random = new Random();
        for (int i = 0; i < noteCount; i++) {
            // Generate a random MIDI note in the defined range.
            int midiNote = LOWER_NOTE + random.nextInt(UPPER_NOTE - LOWER_NOTE + 1);
            System.out.println("Randomly generated note: " + midiNote);
            
            // Play the note: note-on, then sleep for noteDuration, then note-off.
            channels[channel].noteOn(midiNote, DEFAULT_VELOCITY);
            Thread.sleep(noteDuration);
            channels[channel].noteOff(midiNote);
            // Optional small pause between notes.
            Thread.sleep(50);
        }
        
        synth.close();
    }
}
