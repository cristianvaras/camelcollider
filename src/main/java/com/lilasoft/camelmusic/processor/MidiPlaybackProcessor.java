/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.lilasoft.camelmusic.processor;

import com.lilasoft.camelmusic.processor.event.MusicEvent;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;

import javax.sound.midi.*;
import java.io.File;
import java.io.InputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MidiPlaybackProcessor implements Processor {

    private static Logger logger = LoggerFactory.getLogger(MidiPlaybackProcessor.class);
    
    @Override
    public void process(Exchange exchange) throws Exception {
        Object body = exchange.getIn().getBody();

        if (body instanceof MusicEvent) {
            // Play a single MIDI note from a custom object
            playSingleNote((MusicEvent) body);
        } else if (body instanceof File) {
            // Load and play a MIDI file from a File object
            playMidiFile((File) body);
        } else if (body instanceof InputStream) {
            // Load and play a MIDI file from a stream
            playMidiStream((InputStream) body);
        } else {
            throw new IllegalArgumentException("Unsupported body type: " + body.getClass());
        }
    }

    private void playSingleNote(MusicEvent event) throws Exception {
        Synthesizer synth = MidiSystem.getSynthesizer();
        synth.open();

        Soundbank defaultSoundbank = synth.getDefaultSoundbank();
        if (defaultSoundbank != null) {
            synth.loadAllInstruments(defaultSoundbank);
        } else {
            System.out.println("No default soundbank available.");
        }
    
        MidiChannel[] channels = synth.getChannels();
        int velocity = event.velocity > 0 ? event.velocity : 80;
        int channel = 10;

        channels[channel].noteOn(event.note, velocity);
        Thread.sleep(event.duration);
        channels[channel].noteOff(event.note);

        synth.close();
    }

    private void playMidiFile(File file) throws Exception {
        Sequence sequence = MidiSystem.getSequence(file);
        playSequence(sequence);
    }

    private void playMidiStream(InputStream stream) throws Exception {
        Sequence sequence = MidiSystem.getSequence(stream);
        playSequence(sequence);
    }

    private void playSequence(Sequence sequence) throws Exception {
        Sequencer sequencer = MidiSystem.getSequencer();
        sequencer.open();
        sequencer.setSequence(sequence);
        sequencer.start();

        // Wait until it's done playing
        while (sequencer.isRunning()) {
            Thread.sleep(100);
        }

        sequencer.stop();
        sequencer.close();
    }
}
