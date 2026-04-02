/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.lilasoft.camelmusic.processor;

import javax.sound.midi.MidiSystem;
import javax.sound.midi.Soundbank;
import javax.sound.midi.Synthesizer;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;

/**
 *
 * @author lila
 */
public class OpenSynthProcessor implements Processor {

    @Override
    public void process(Exchange exchange) throws Exception {
        // Open the synthesizer and load its default soundbank.
        Synthesizer synth = MidiSystem.getSynthesizer();
        synth.open();
        Soundbank defaultSoundbank = synth.getDefaultSoundbank();
        if (defaultSoundbank != null) {
            synth.loadAllInstruments(defaultSoundbank);
        }
        exchange.setProperty("synth", synth);
        
    }
    
}
